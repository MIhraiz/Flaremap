package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals

class ExceptionRulesTest {
    @Test
    fun `KT-08 no catch-all outside the last-resort boundaries`() {
        val code = Sources.code.filterKeys { path -> ALLOWED_CATCH_ALL.none { it.file.path == path } }

        assertNone(code.flatMap { (path, text) -> catchAlls(path, text) }.map { "KT-08: $it" })
    }

    @Test
    fun `KT-08 each boundary has exactly its recorded number of catch-alls`() {
        val wrong = ALLOWED_CATCH_ALL.mapNotNull { allowed ->
            val found = Sources.code[allowed.file.path]?.let { catchAlls(allowed.file.path, it).size } ?: 0
            "${allowed.file.path} has $found, recorded ${allowed.count}".takeIf { found != allowed.count }
        }

        assertNone(wrong.map { "KT-08: $it" })
    }

    @Test
    fun `KT-08 detekt's TooGenericExceptionCaught names the same types`() {
        val settings = Sources.text("$BUILD_LOGIC/detekt.yml").lines()
        val names = settings
            .dropWhile { it.trim() != "TooGenericExceptionCaught:" }
            .drop(1)
            .takeWhile { it.startsWith("    ") || it.isBlank() }
            .dropWhile { it.trim() != "exceptionNames:" }
            .drop(1)
            .takeWhile { it.trimStart().startsWith("- ") }
            .map { it.trim().removePrefix("- ").trim('\'') }

        assertEquals(GENERIC_EXCEPTIONS.sorted(), names.sorted(), "KT-08: TooGenericExceptionCaught exceptionNames")
    }

    @Test
    fun `KT-08 the check finds catch clauses, typealiases, Result builders and aliases of them`() {
        assertFlagged(
            flagged = listOf(
                "try { } catch (e: Exception) { }",
                "try { } catch (_: kotlin.Throwable) { }",
                "try { } catch (_: NullPointerException) { }",
                "val r = runCatching { read() }",
                "val r = result.recoverCatching { 0 }",
                "typealias Anything = Throwable",
                "typealias Anything = java.lang.RuntimeException",
                "import java.lang.Exception as Oops\nfun f() { try { } catch (e: Oops) { } }",
                "import kotlin.runCatching as attempt\nval r = attempt { read() }",
            ),
            passed = listOf(
                "try { } catch (_: IOException) { }",
                "typealias Failure = IOException",
                "import java.lang.Exception\nval x = 1",
            ),
        )
    }

    @Test
    fun `KT-08 the check lets only a Flow catch that filters specific types through`() {
        assertFlagged(
            flagged = listOf(
                "flow.catch { failure -> log(failure) }",
                "flow.catch { failure -> if (failure !is Exception) throw failure }",
                "flow.catch { f -> when (f) { is IOException -> log(f)\n else -> log(f) } }",
                "flow.catch { f -> when (f) { is IOException, is Exception -> log(f)\n else -> throw f } }",
                "flow.catch { f -> when (f) { is IOException -> log(f)\n else -> throw f }\n log(f) }",
                // `!is` and any condition that is not a positive `is`.
                "flow.catch { f -> when (f) { !is IOException -> log(f)\n else -> throw f } }",
                "flow.catch { f -> when (f) { is IOException, !is Error -> log(f)\n else -> throw f } }",
                "flow.catch { f -> when (f) { f.message == null -> log(f)\n else -> throw f } }",
                "flow.catch { f -> when (f) { is IOException -> log(f)\n is Exception -> log(f)\n else -> throw f } }",
                // A handler that is not a trailing lambda.
                "flow.catch(::handler)",
                "flow.catch(handler)",
                "flow.catch(action = { log(it) })",
                "import kotlinx.coroutines.flow.catch as recover\nval f = flow.recover { log(it) }",
            ),
            passed = listOf(
                "flow.catch { failure -> if (failure !is IOException) throw failure\n emit(0) }",
                "flow.catch { f -> when (f) { is IOException, is SecurityException -> log(f)\n else -> throw f } }",
                "flow.catch { f ->\n when (f) {\n is CancellationException -> throw f\n\n" +
                    "is IOException,\n is IllegalStateException,\n -> {\n log(f)\n }\n\n else -> throw f\n }\n }",
            ),
        )
    }

    @Test
    fun `KT-08 the check finds coroutine exception handlers and retries that do not test specific types`() {
        assertFlagged(
            flagged = listOf(
                "val h = CoroutineExceptionHandler { _, e -> log(e) }",
                "val h = object : CoroutineExceptionHandler, AbstractCoroutineContextElement(Key) { }",
                "import kotlinx.coroutines.CoroutineExceptionHandler as Handler\nval h = Handler { _, e -> log(e) }",
                "flow.retry(3)",
                "flow.retry { true }",
                "flow.retry(3) { cause -> cause is Exception }",
                "flow.retry { cause -> cause !is IOException }",
                "flow.retryWhen { cause, attempt -> cause is IOException || attempt < 3 }",
                "flow.retry(predicate = { cause -> cause is IOException })",
            ),
            passed = listOf(
                "flow.retry(3) { cause -> cause is IOException }",
                "flow.retry { cause -> cause is IOException || cause is SecurityException }",
                "flow.retryWhen { cause, attempt -> cause is IOException && attempt < 3 }",
                "import kotlinx.coroutines.CoroutineExceptionHandler\nval retry = onNodeWithText(t.retry)",
            ),
        )
    }

    /** Each of [flagged] is found once, and none of [passed]. */
    private fun assertFlagged(flagged: List<String>, passed: List<String>) {
        val missed = flagged.filter { catchAlls("t.kt", codeOf(it)).size != 1 }.map { "not found once: $it" }
        val wrong = passed.filter { catchAlls("t.kt", codeOf(it)).isNotEmpty() }.map { "found: $it" }

        assertNone(missed + wrong)
    }
}
