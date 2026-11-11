package com.kojo.bobstfaults

/**
 * Turns raw OCR text from a photo/screenshot of the BOBST CUBE (HMI) screen into fault codes.
 *
 * The DEF field under each malfunction icon holds the icon number, e.g. "B0302008".
 * OCR on a photographed screen often confuses letters and digits (O/0, B/8, I/1, S/5 ...),
 * so every candidate is normalised and only accepted if it matches a code in the manual.
 */
object CodeMatcher {

    data class NearMatch(val read: String, val code: String)

    data class Result(
        val codes: List<String>,                  // exact codes, in reading order
        val near: List<NearMatch>,                // one digit off from a real code (OCR slip)
        val titleHits: List<Fault>,               // fault titles found in the text (no code read)
        val fields: Map<String, String>,          // RID / FIL / GEO / FUN / DEF values if readable
    ) {
        val isEmpty get() = codes.isEmpty() && near.isEmpty() && titleHits.isEmpty()
    }

    private val digitLike: Map<Char, Char> = mapOf(
        'O' to '0', 'Q' to '0', 'D' to '0', 'U' to '0', 'C' to '0',
        'I' to '1', 'L' to '1', '|' to '1', '!' to '1', 'J' to '1',
        'Z' to '2', 'A' to '4', 'S' to '5', 'G' to '6', 'T' to '7', 'B' to '8',
    )

    private fun toDigit(c: Char): Char? = if (c in '0'..'9') c else digitLike[c]

    private val fieldRegex =
        Regex("""\b(RID|FIL|GEO|FUN|DEF)\b\s*[:=.]?\s*([A-Z0-9][A-Z0-9.\-/+]{0,15})""")

    fun match(rawText: String, db: FaultDb): Result {
        val known = db.codes
        val text = rawText.uppercase()
        val lines = text.lines()

        val exact = LinkedHashSet<String>()
        val near = LinkedHashMap<String, NearMatch>()

        // 1) "B0xxxxxx" style codes (with OCR confusions, with and without spaces)
        for (line in lines) {
            for (variant in listOf(line, line.replace(" ", ""))) {
                for (i in variant.indices) {
                    val c = variant[i]
                    if (c != 'B' && c != '8') continue
                    if (i + 8 > variant.length) continue
                    val raw = variant.substring(i + 1, i + 8)
                    val mapped = raw.map { toDigit(it) }
                    if (mapped.any { it == null }) continue
                    val digits = mapped.joinToString("")
                    if (digits[0] != '0') continue
                    val realDigits = raw.count { it.isDigit() }
                    val code = "B$digits"
                    if (code in known) {
                        if (realDigits >= 2) exact += code
                    } else if (realDigits >= 5) {
                        nearestOneOff(code, known).forEach { near.putIfAbsent(it, NearMatch(code, it)) }
                    }
                }
            }
        }

        // 2) Bare numbers: "0302008" anywhere, or "302008" when a DEF label is on screen
        val hasDef = text.contains("DEF")
        Regex("""(?<![0-9])(0?[1-4]0[0-9]{3}8)(?![0-9])""").findAll(text).forEach { m ->
            val n = m.groupValues[1]
            val code = if (n.length == 7) "B$n" else "B0$n"
            if (code in known && (n.length == 7 || hasDef)) exact += code
        }

        near.keys.removeAll(exact)

        // 3) Field values under the icon
        val fields = LinkedHashMap<String, String>()
        fieldRegex.findAll(text).forEach { m ->
            fields.putIfAbsent(m.groupValues[1], m.groupValues[2])
        }

        // 4) Titles (e.g. "Movable guard") when no code could be read
        val flat = normaliseWords(rawText)
        val titleHits = if (exact.isEmpty()) {
            db.faults
                .filter { it.code !in near.keys }
                .filter { normaliseWords(it.title).let { t -> t.length >= 8 && flat.contains(t) } }
                .distinctBy { it.code + it.machine }
        } else emptyList()

        return Result(exact.toList(), near.values.toList(), titleHits, fields)
    }

    /** Known codes that differ from [code] in exactly one digit. */
    fun nearestOneOff(code: String, known: Set<String>): List<String> =
        known.filter { k ->
            k.length == code.length && k.indices.count { k[it] != code[it] } == 1
        }

    private fun normaliseWords(s: String): String =
        " " + s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim() + " "
}
