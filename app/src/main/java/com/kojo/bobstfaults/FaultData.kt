package com.kojo.bobstfaults

import org.json.JSONObject

/** One HMI malfunction entry, as listed in Chapter 27 of the BOBST manual for one machine. */
data class Fault(
    val code: String,          // DEF icon number, e.g. B0302008
    val title: String,
    val machine: String,       // "MasterCut 1.7", "Loader AF", "Breaker (Flat Track)"
    val category: String,      // Production stops / Mechanical elements not in position / Technical troubles
    val kind: String,          // stop / mechanical / technical
    val causes: List<String>,  // verbatim from the manual
    val tips: List<String>,    // operator hints derived from the causes
    val sectionIds: List<String>,
    val sourceManual: String,
    val sourceFile: String,
    val sourcePage: Int,
    val icon: String? = null,            // asset path of the HMI icon (from the manual)
    val causeIcons: List<String?> = emptyList(), // small icon next to each cause
) {
    val key: String get() = "$machine|$category|$code"
}

/** A procedure / reference section of a manual, with its extracted text. */
data class Section(
    val id: String,
    val title: String,
    val manual: String,
    val file: String,
    val pages: String,
    val text: String,
)

class FaultDb(
    val faults: List<Fault>,
    val sections: Map<String, Section>,
    val rootFolder: String,
) {
    val byCode: Map<String, List<Fault>> = faults.groupBy { it.code }
    val byKey: Map<String, Fault> = faults.associateBy { it.key }
    val machines: List<String> = faults.map { it.machine }.distinct()
    val codes: Set<String> = byCode.keys

    /** Free-text / code search used by the search box. */
    fun search(query: String, machine: String?): List<Fault> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val pool = if (machine == null) faults else faults.filter { it.machine == machine }
        val digits = q.filter { it.isDigit() }
        if (digits.length >= 3 && digits.length >= q.count { it.isLetter() }) {
            return pool.filter { it.code.contains(digits) }
        }
        val words = q.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        return pool.filter { f ->
            val hay = (f.code + " " + f.title + " " + f.causes.joinToString(" ")).lowercase()
            words.all { hay.contains(it) }
        }
    }

    companion object {
        fun parse(json: String): FaultDb {
            val root = JSONObject(json)
            val sections = mutableMapOf<String, Section>()
            val sj = root.getJSONObject("sections")
            for (id in sj.keys()) {
                val s = sj.getJSONObject(id)
                sections[id] = Section(
                    id = id,
                    title = s.getString("title"),
                    manual = s.getString("manual"),
                    file = s.getString("file"),
                    pages = s.getString("pages"),
                    text = s.getString("text"),
                )
            }
            val fa = root.getJSONArray("faults")
            val faults = ArrayList<Fault>(fa.length())
            for (i in 0 until fa.length()) {
                val f = fa.getJSONObject(i)
                val src = f.getJSONObject("source")
                faults += Fault(
                    code = f.getString("code"),
                    title = f.getString("title"),
                    machine = f.getString("machine"),
                    category = f.getString("category"),
                    kind = f.getString("kind"),
                    causes = f.getJSONArray("causes").toStringList(),
                    tips = f.getJSONArray("tips").toStringList(),
                    sectionIds = f.getJSONArray("sections").toStringList(),
                    sourceManual = src.getString("manual"),
                    sourceFile = src.getString("file"),
                    sourcePage = src.getInt("page"),
                    icon = if (f.isNull("icon")) null else f.optString("icon").ifEmpty { null },
                    causeIcons = f.optJSONArray("causeIcons")?.let { a ->
                        (0 until a.length()).map { if (a.isNull(it)) null else a.getString(it) }
                    } ?: emptyList(),
                )
            }
            return FaultDb(faults, sections, root.optString("root"))
        }

        private fun org.json.JSONArray.toStringList(): List<String> =
            (0 until length()).map { getString(it) }
    }
}
