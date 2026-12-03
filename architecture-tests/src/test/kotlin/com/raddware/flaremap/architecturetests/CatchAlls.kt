package com.raddware.flaremap.architecturetests

/**
 * The types KT-08 calls generic: detekt's default `TooGenericExceptionCaught` names, all eight, so the rule is stricter
 * than the owner's four (`Throwable`, `Exception`, `RuntimeException`, `Error`), not looser.
 */
internal val GENERIC_EXCEPTIONS = listOf(
    "ArrayIndexOutOfBoundsException",
    "Error",
    "Exception",
    "IllegalMonitorStateException",
    "IndexOutOfBoundsException",
    "NullPointerException",
    "RuntimeException",
    "Throwable",
)

private const val QUALIFIER = """(?:kotlin\s*\.\s*|java\s*\.\s*lang\s*\.\s*)?"""
private val IMPORT_LINE = Regex("""(?m)^[ \t]*import\s.*$""")
private val IS_LIST = Regex("""^is\s+([\w.]+)(?:\s*,\s*is\s+([\w.]+))*\s*,?$""")
private val IS_TYPE = Regex("""\bis\s+([\w.]+)""")

/** The single-type filter: `catch { failure -> if (failure !is IOException) throw failure`. */
private val FILTERED_IF = Regex("""^\{\s*(\w+)\s*->\s*if\s*\(\s*\1\s*!is\s+([\w.]+)\s*\)\s*throw\s+\1\b""")
private val FILTERED_WHEN = Regex("""^\{\s*(\w+)\s*->\s*when\s*\(\s*\1\s*\)\s*\{""")

/**
 * A `retry` or `retryWhen` predicate that tests specific types only: `{ cause -> cause is A || cause is B }`,
 * optionally followed by an `&&` condition without `||` (such as `&& attempt < 3`), which can only narrow it.
 */
private val SPECIFIC_PREDICATE =
    Regex("""^\{\s*(\w+)(?:\s*,\s*\w+)?\s*->\s*\1\s+is\s+[\w.]+(?:\s*\|\|\s*\1\s+is\s+[\w.]+)*\s*(?:&&[^|]*)?}$""")

/**
 * Every catch-all in one file's [code] (KT-08), as `path:line: text`: a `catch` clause or a typealias of a generic
 * type, a `Result` builder that catches, a Flow `catch` that does not filter specific types (or whose handler is not a
 * trailing lambda), a `CoroutineExceptionHandler`, and a `retry` or `retryWhen` whose predicate does not test specific
 * types. Import aliases are resolved; import lines themselves are not counted.
 */
internal fun catchAlls(path: String, code: String): List<String> {
    val body = IMPORT_LINE.replace(code) { " ".repeat(it.value.length) }
    val names = { simple: String -> namesIn(code, simple) }
    val generic = GENERIC_EXCEPTIONS.flatMap(names).toSet()
    val genericAlternatives = generic.joinToString("|")
    val found = mutableListOf<Pair<Int, String>>()
    fun flag(pattern: Regex, keep: (MatchResult) -> Boolean = { true }) {
        pattern.findAll(body).filter(keep).forEach { found += it.range.first to it.value.trim() }
    }

    flag(Regex("""\bcatch\s*\(\s*\w+\s*:\s*$QUALIFIER(?:$genericAlternatives)\s*\)"""))
    flag(Regex("""\btypealias\s+\w+\s*=\s*$QUALIFIER(?:$genericAlternatives)\b"""))
    flag(alternativesOf(listOf("runCatching", "recoverCatching", "mapCatching").flatMap(names), suffix = """\b"""))
    val flowCatch = names("catch")
    flag(alternativesOf(flowCatch, suffix = """\s*\{""")) { !isFiltered(body.substring(it.range.last), generic) }
    flag(alternativesOf(flowCatch, suffix = """\s*\((?!\s*\w+\s*:)"""))
    val handler = names("CoroutineExceptionHandler").joinToString("|")
    flag(Regex("""\b(?:$handler)\s*[{(]|\bobject\s*:\s*(?:[\w.<>]+\s*,\s*)*(?:$handler)\b"""))
    val retry = (names("retry") + names("retryWhen")).joinToString("|")
    flag(Regex("""\.(?:$retry)\b(?=\s*[({])""")) { !isSpecificPredicate(body, it.range.last + 1, generic) }

    return found.sortedBy { it.first }.map { (at, text) -> "$path:${body.take(at).count { it == '\n' } + 1}: $text" }
}

private fun alternativesOf(names: Collection<String>, suffix: String): Regex =
    Regex("""\b(?:${names.joinToString("|")})$suffix""")

/** [rest] starts at the `{` of a Flow `catch`. */
private fun isFiltered(rest: String, generic: Set<String>): Boolean = FILTERED_IF.find(rest)
    ?.let { it.groupValues[2].substringAfterLast('.') !in generic }
    ?: isFilteredWhen(rest, generic)

/**
 * The whole lambda is one `when (failure)` whose conditions are positive `is` tests of specific types, and whose last
 * branch is `else -> throw failure`.
 */
private fun isFilteredWhen(rest: String, generic: Set<String>): Boolean {
    val start = FILTERED_WHEN.find(rest) ?: return false
    val name = start.groupValues[1]
    val whenBlock = block(rest, start.range.last)
    val isWholeLambda = block(rest, 0).drop(start.range.last + whenBlock.length).trim() == "}"
    val branches = branchesOf(whenBlock.substring(1, whenBlock.length - 1))
    val (elseCondition, elseBody) = branches.lastOrNull() ?: ("" to "")
    val tested = branches.dropLast(1)
    return isWholeLambda &&
        elseCondition == "else" &&
        Regex("""^throw\s+$name$""").matches(elseBody) &&
        tested.isNotEmpty() &&
        tested.all { (condition, _) -> isPositiveSpecific(condition, generic) }
}

private fun isPositiveSpecific(condition: String, generic: Set<String>): Boolean =
    IS_LIST.matches(condition) && isSpecific(IS_TYPE.findAll(condition), generic)

private fun isSpecific(types: Sequence<MatchResult>, generic: Set<String>): Boolean =
    types.all { it.groupValues[1].substringAfterLast('.') !in generic }

/** Each branch of a `when` body as its condition and its body, both trimmed. */
private fun branchesOf(inner: String): List<Pair<String, String>> {
    val branches = mutableListOf<Pair<String, String>>()
    var from = 0
    while (true) {
        val arrow = arrowFrom(inner, from) ?: break
        val end = bodyEnd(inner, arrow + 2)
        branches += inner.substring(from, arrow).trim() to inner.substring(arrow + 2, end).trim()
        from = end
    }
    return branches
}

/** The next `->` outside brackets, from [from]. */
private fun arrowFrom(text: String, from: Int): Int? {
    var depth = 0
    for (index in from until text.length - 1) {
        when (text[index]) {
            '(', '[', '{' -> depth++
            ')', ']', '}' -> depth--
            '-' -> if (depth == 0 && text[index + 1] == '>') return index
        }
    }
    return null
}

/** Where a branch body that starts at [from] ends: after its block, or at the end of its line outside brackets. */
private fun bodyEnd(text: String, from: Int): Int {
    val start = (from until text.length).firstOrNull { !text[it].isWhitespace() } ?: text.length
    if (start < text.length && text[start] == '{') return start + block(text, start).length
    var depth = 0
    return (start until text.length).firstOrNull { index ->
        when (text[index]) {
            '(', '[', '{' -> depth++
            ')', ']', '}' -> depth--
        }
        text[index] == '\n' && depth == 0
    } ?: text.length
}

/** A `retry` call at [from] (its `(` or `{`) has a trailing predicate lambda that tests specific types only. */
private fun isSpecificPredicate(code: String, from: Int, generic: Set<String>): Boolean {
    var index = from
    while (index < code.length && code[index].isWhitespace()) index++
    if (index < code.length && code[index] == '(') index += parenthesised(code, index).length
    while (index < code.length && code[index].isWhitespace()) index++
    if (index >= code.length || code[index] != '{') return false
    val lambda = block(code, index).replace(Regex("""\s+"""), " ")
    return SPECIFIC_PREDICATE.matches(lambda) && isSpecific(IS_TYPE.findAll(lambda), generic)
}

private fun parenthesised(text: String, open: Int): String {
    var depth = 0
    for (index in open until text.length) {
        when (text[index]) {
            '(' -> depth++
            ')' -> if (--depth == 0) return text.substring(open, index + 1)
        }
    }
    return text.substring(open)
}

/** The text from the `{` at [open] up to and including its matching `}`, or to the end when it has none. */
internal fun block(text: String, open: Int): String {
    var depth = 0
    for (index in open until text.length) {
        when (text[index]) {
            '{' -> depth++
            '}' -> if (--depth == 0) return text.substring(open, index + 1)
        }
    }
    return text.substring(open)
}
