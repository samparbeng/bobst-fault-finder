package com.kojo.bobstfaults.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kojo.bobstfaults.Fault
import com.kojo.bobstfaults.MainViewModel
import com.kojo.bobstfaults.Screen
import com.kojo.bobstfaults.Section
import java.io.File

@Composable
fun App(vm: MainViewModel) {
    BobstTheme {
        BackHandler(enabled = vm.screen != Screen.Home) { vm.back() }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val s = vm.screen) {
                Screen.Home -> HomeScreen(vm)
                Screen.Scan -> ScanScreen(vm)
                is Screen.Detail -> DetailScreen(vm, s.key)
            }
        }
    }
}

// ---------------------------------------------------------------- shared pieces

private val iconCache = HashMap<String, ImageBitmap?>()

/** HMI icon cut from the BOBST manual, loaded from assets. */
@Composable
fun ManualIcon(path: String?, modifier: Modifier = Modifier) {
    if (path == null) return
    val ctx = LocalContext.current
    val bmp = remember(path) {
        iconCache.getOrPut(path) {
            try {
                ctx.assets.open(path).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    } ?: return
    Image(
        bitmap = bmp,
        contentDescription = "HMI icon",
        contentScale = ContentScale.Fit,
        filterQuality = FilterQuality.Medium,
        modifier = modifier.background(Color.White),
    )
}

@Composable
private fun Header(
    title: String,
    subtitle: String? = null,
    color: Color = Navy,
    onBack: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(color)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack) { Text("‹ Back", color = Color.White, fontSize = 16.sp) }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.padding(start = 4.dp)) {
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Navy.copy(alpha = 0.7f),
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
fun FaultCard(fault: Fault, onClick: () -> Unit, dimmed: Boolean = false) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = if (dimmed) 0.dp else 2.dp),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(kindColor(fault.kind).copy(alpha = if (dimmed) 0.4f else 1f))
            )
            Column(Modifier.padding(12.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fault.code, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        fault.machine,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier
                            .background(Navy.copy(alpha = if (dimmed) 0.45f else 1f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
                Text(fault.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(kindLabel(fault.kind), fontSize = 12.sp, color = kindColor(fault.kind))
                Text(
                    fault.causes.joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ManualIcon(
                fault.icon,
                Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = 10.dp)
                    .width(78.dp)
                    .height(46.dp),
            )
        }
    }
}

@Composable
private fun MachineChips(vm: MainViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = vm.machineFilter == null, onClick = { vm.setMachine(null) }, label = { Text("All machines") })
        vm.db.machines.forEach { m ->
            FilterChip(selected = vm.machineFilter == m, onClick = { vm.setMachine(m) }, label = { Text(m) })
        }
    }
}

private fun newCaptureUri(ctx: Context): Uri {
    val dir = File(ctx.cacheDir, "captures").apply { mkdirs() }
    dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
    val file = File(dir, "hmi_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
}

// ---------------------------------------------------------------- home

@Composable
private fun HomeScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var pendingUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = pendingUri
        if (ok && u != null) vm.analyze(u)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.analyze(uri)
    }
    val query = vm.query
    val machine = vm.machineFilter
    val results = remember(query, machine) { vm.db.search(query, machine) }
    val browse = remember(machine) {
        vm.db.faults.filter { machine == null || it.machine == machine }.groupBy { it.category }
    }
    val recent = vm.recent.mapNotNull { vm.db.byKey[it] }

    Column(Modifier.fillMaxSize()) {
        Header("BOBST Fault Finder", "Photo of the HMI error → manual specs")
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val u = newCaptureUri(ctx)
                            pendingUri = u
                            takePicture.launch(u)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("📷  Photo of HMI") }
                    OutlinedButton(
                        onClick = {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text("🖼  Screenshot") }
                }
            }
            item {
                Text(
                    "Get the malfunction icon and its DEF number in the frame. You can also Share a screenshot from your gallery straight to this app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                )
            }
            item { MachineChips(vm) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.query = it },
                    label = { Text("DEF code or words (e.g. 302008, guard)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotBlank()) {
                item { SectionLabel("${results.size} result(s)") }
                items(results, key = { "q" + it.key }) { f ->
                    FaultCard(f, onClick = { vm.navigate(Screen.Detail(f.key)) })
                }
            } else {
                if (recent.isNotEmpty()) {
                    item { SectionLabel("Recently opened") }
                    items(recent.take(5), key = { "r" + it.key }) { f ->
                        FaultCard(f, onClick = { vm.navigate(Screen.Detail(f.key)) })
                    }
                }
                browse.forEach { (category, list) ->
                    item(key = "h$category") { SectionLabel("$category (${list.size})") }
                    items(list, key = { "b" + it.key }) { f ->
                        FaultCard(f, onClick = { vm.navigate(Screen.Detail(f.key)) })
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- scan result

@Composable
private fun ScanScreen(vm: MainViewModel) {
    val scan = vm.scan
    var showText by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Header("Scan result", onBack = { vm.back() })
        if (scan == null) return@Column
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            scan.preview?.let { bmp ->
                item {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "HMI photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(220.dp).background(Color.Black, RoundedCornerShape(8.dp)),
                    )
                }
            }
            if (scan.loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Reading the screen…")
                    }
                }
            }
            scan.error?.let { err ->
                item { Text("Could not read the image: $err", color = StopRed) }
            }
            val r = scan.result
            if (r != null) {
                if (r.fields.isNotEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8ECF2))) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Fields read under the icon", fontWeight = FontWeight.Bold)
                                Text(
                                    r.fields.entries.joinToString("   ") { "${it.key} ${it.value}" },
                                    fontFamily = FontFamily.Monospace,
                                )
                                Text(
                                    "RID / FIL / FUN point to the wiring diagram, GEO to the location on the machine – give them to maintenance for electrical faults.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                r.codes.forEach { code ->
                    val list = vm.faultsFor(code)
                    item(key = "c$code") { SectionLabel("DEF $code") }
                    items(list, key = { "s" + it.key }) { f ->
                        val dim = vm.machineFilter != null && f.machine != vm.machineFilter
                        FaultCard(f, onClick = { vm.navigate(Screen.Detail(f.key)) }, dimmed = dim)
                    }
                }
                r.near.forEach { n ->
                    item(key = "n${n.code}") { SectionLabel("Possible match – read as ${n.read}") }
                    items(vm.faultsFor(n.code), key = { "nn" + it.key }) { f ->
                        FaultCard(f, onClick = { vm.navigate(Screen.Detail(f.key)) })
                    }
                }
                if (r.titleHits.isNotEmpty()) {
                    item { SectionLabel("Matched by the text on screen") }
                    items(r.titleHits, key = { "t" + it.key }) { f ->
                        FaultCard(f, onClick = { vm.navigate(Screen.Detail(f.key)) })
                    }
                }
                if (r.isEmpty) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                            Column(Modifier.padding(12.dp)) {
                                Text("No DEF code found in this image", fontWeight = FontWeight.Bold)
                                Text(
                                    "Retake the photo straight-on, closer to the malfunction icon, so the DEF number is sharp. Or go back and type the code.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                item {
                    TextButton(onClick = { showText = !showText }) {
                        Text(if (showText) "Hide text read from image" else "Show text read from image")
                    }
                }
                if (showText) {
                    item {
                        SelectionContainer {
                            Text(
                                scan.ocrText.ifBlank { "(no text)" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- detail

@Composable
private fun DetailScreen(vm: MainViewModel, key: String) {
    val f = vm.db.byKey[key]
    if (f == null) {
        LaunchedEffect(key) { vm.goHome() }
        return
    }
    val sections = f.sectionIds.mapNotNull { vm.db.sections[it] }
    val procedures = sections.filter { !it.id.startsWith("s27_fields") && !it.id.startsWith("s27_colors") && it.id != "s01_inside" }
    val safety = sections.firstOrNull { it.id == "s01_inside" }
    val hmiHelp = sections.filter { it.id.startsWith("s27_fields") || it.id.startsWith("s27_colors") }
    val others = vm.db.byCode[f.code].orEmpty().filter { it.key != f.key }

    Column(Modifier.fillMaxSize()) {
        Header(f.code, f.title, color = kindColor(f.kind), onBack = { vm.back() })
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (f.icon != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            ManualIcon(f.icon, Modifier.width(180.dp).height(106.dp))
                            Text(
                                "Icon as shown on the HMI – compare with your screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(f.machine, fontWeight = FontWeight.Bold)
                        Text("${f.category} (${kindLabel(f.kind)})", color = kindColor(f.kind))
                        Text(
                            "Source: ${f.sourceManual}, page ${f.sourcePage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                        )
                    }
                }
            }
            item { SectionLabel("Cause shown by the manual") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(12.dp)) {
                        f.causes.forEachIndexed { i, cause ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                val ic = f.causeIcons.getOrNull(i)
                                if (ic != null) {
                                    ManualIcon(ic, Modifier.size(40.dp))
                                    Spacer(Modifier.width(12.dp))
                                } else {
                                    Text("•  ")
                                }
                                Text(cause, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
            if (f.tips.isNotEmpty()) {
                item { SectionLabel("What to check") }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2FB))) {
                        Column(Modifier.padding(12.dp)) {
                            f.tips.forEach { Text("→ $it", modifier = Modifier.padding(vertical = 2.dp)) }
                        }
                    }
                }
            }
            if (safety != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))) {
                        Text(
                            "⚠ Before reaching inside the machine, follow the safety conditions below (machine stopped and secured). Electrical faults are for maintenance personnel.",
                            modifier = Modifier.padding(12.dp),
                            color = StopRed,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (procedures.isNotEmpty()) {
                item { SectionLabel("Procedures from the manual") }
                procedures.forEachIndexed { i, s ->
                    item(key = "p" + s.id) { SectionCard(s, root = vm.db.rootFolder, startOpen = i == 0) }
                }
            }
            if (safety != null) {
                item(key = "safety") { SectionCard(safety, root = vm.db.rootFolder, startOpen = false) }
            }
            if (others.isNotEmpty()) {
                item { SectionLabel("Same code elsewhere") }
                items(others, key = { "o" + it.key }) { o ->
                    FaultCard(o, onClick = { vm.navigate(Screen.Detail(o.key)) }, dimmed = true)
                }
            }
            if (hmiHelp.isNotEmpty()) {
                item { SectionLabel("Reading the HMI screen") }
                hmiHelp.forEach { s -> item(key = "h" + s.id) { SectionCard(s, root = vm.db.rootFolder, startOpen = false) } }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionCard(s: Section, root: String, startOpen: Boolean) {
    var open by rememberSaveable(s.id) { mutableStateOf(startOpen) }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.title, fontWeight = FontWeight.SemiBold)
                    Text("${s.manual} · p. ${s.pages}", fontSize = 12.sp, color = Color.Gray)
                }
                Text(if (open) "▲" else "▼", color = Navy)
            }
            if (open) {
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    Text(s.text, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Figures are in the PDF: $root\\${s.file.replace('/', '\\')}",
                    fontSize = 11.sp,
                    color = Color.Gray,
                )
            }
        }
    }
}
