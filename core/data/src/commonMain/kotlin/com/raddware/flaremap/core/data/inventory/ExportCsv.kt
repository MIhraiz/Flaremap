package com.raddware.flaremap.core.data.inventory

/** What a spreadsheet takes for the start of a formula. */
private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')

/**
 * The same after a mark that can end a cell in a spreadsheet that splits on `;` or a tab instead of the comma, also
 * with spaces or quotes between the two: such a spreadsheet takes the quotes away.
 */
private val FORMULA_INSIDE = Regex("([;\t\r\n][ \"]*)(?=[=+\\-@])")

/** What a cell is quoted for, the `;` and the tab included for such a spreadsheet. */
private val QUOTED = setOf(',', ';', '"', '\t', '\n', '\r')

/** Makes a spreadsheet read the file as UTF-8, without which Arabic text is garbled in some. */
private const val BYTE_ORDER_MARK = "\uFEFF"

/**
 * [rows] as a CSV text (RFC 4180), each cell quoted when it needs to be, `null` as an empty one. A cell that a
 * spreadsheet would run as a formula gets an apostrophe before it, also after a `;`, tab or line break inside the cell,
 * because a spreadsheet that splits there does not honour a quote further along the line. The JSON file keeps the text
 * exactly (S895).
 */
internal fun csvText(rows: List<List<String?>>): String = rows.joinToString("", prefix = BYTE_ORDER_MARK) { row ->
    row.joinToString(",", postfix = "\r\n") { cell(it.orEmpty()) }
}

private fun cell(text: String): String {
    val inside = text.replace(FORMULA_INSIDE, "$1'")
    val safe = if (text.firstOrNull() in FORMULA_STARTS) "'$inside" else inside
    val quoted = safe.any { it in QUOTED } || safe != safe.trim()
    return if (quoted) "\"${safe.replace("\"", "\"\"")}\"" else safe
}
