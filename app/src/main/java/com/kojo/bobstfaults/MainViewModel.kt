package com.kojo.bobstfaults

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data object Scan : Screen
    data class Detail(val key: String) : Screen
}

data class ScanState(
    val uri: Uri,
    val preview: Bitmap? = null,
    val loading: Boolean = true,
    val ocrText: String = "",
    val result: CodeMatcher.Result? = null,
    val error: String? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    val db: FaultDb = FaultDb.parse(
        app.assets.open("faults.json").bufferedReader().use { it.readText() }
    )

    private val prefs = app.getSharedPreferences("bobst_faults", Context.MODE_PRIVATE)

    var screen by mutableStateOf<Screen>(Screen.Home)
        private set
    private val backStack = ArrayDeque<Screen>()

    var machineFilter by mutableStateOf(prefs.getString("machine", null))
        private set
    var query by mutableStateOf("")
    var scan by mutableStateOf<ScanState?>(null)
        private set

    /** Recently opened faults (keys), newest first. */
    val recent = mutableStateListOf<String>().apply {
        addAll(prefs.getString("recent", "")!!.split("\n").filter { it in db.byKey })
    }

    fun setMachine(m: String?) {
        machineFilter = m
        prefs.edit().putString("machine", m).apply()
    }

    fun navigate(to: Screen) {
        backStack.addLast(screen)
        screen = to
        if (to is Screen.Detail) addRecent(to.key)
    }

    /** @return false when already on the home screen (let the system close the app). */
    fun back(): Boolean {
        val prev = backStack.removeLastOrNull() ?: return false
        screen = prev
        return true
    }

    fun goHome() {
        backStack.clear()
        screen = Screen.Home
    }

    private fun addRecent(key: String) {
        recent.remove(key)
        recent.add(0, key)
        while (recent.size > 15) recent.removeAt(recent.lastIndex)
        prefs.edit().putString("recent", recent.joinToString("\n")).apply()
    }

    fun analyze(uri: Uri) {
        scan = ScanState(uri)
        backStack.clear()
        backStack.addLast(Screen.Home)
        screen = Screen.Scan
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            try {
                val preview = withContext(Dispatchers.IO) { loadPreview(ctx, uri) }
                scan = scan?.copy(preview = preview)
                val text = Ocr.read(ctx, uri)
                val result = withContext(Dispatchers.Default) { CodeMatcher.match(text, db) }
                scan = scan?.copy(loading = false, ocrText = text, result = result)
            } catch (e: Exception) {
                scan = scan?.copy(loading = false, error = e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Faults for a code, the selected machine first. */
    fun faultsFor(code: String): List<Fault> {
        val all = db.byCode[code].orEmpty()
        val m = machineFilter ?: return all
        return all.sortedBy { if (it.machine == m) 0 else 1 }
    }

    private fun loadPreview(ctx: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1400 || bounds.outHeight / sample > 1400) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}
