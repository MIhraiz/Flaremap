package com.raddware.flaremap.architecturetests

import kotlin.test.Test
import kotlin.test.assertEquals

/** The MVI-12 `StoreLogic` rule is only as good as the reading of the call and its arguments. */
class CallArgumentsTest {
    @Test
    fun `a call is found with no, simple and nested type arguments, and a word that is no call is not`() {
        val code = "StoreLogic(a, b, ::c)\nStoreLogic<S, I, P, E>(a)\nStoreLogic<ListState<Item>, I, P, E> (a)\n" +
            "val x: StoreLogic<S, I, P, E> = y"

        val calls = storeLogicCalls(code)

        assertEquals(listOf(10, 44, 85), calls)
        assertEquals("(", calls.map { code[it] }.distinct().single().toString())
    }

    @Test
    fun `commas inside brackets and type arguments do not split, the arrow of a lambda does not close one`() {
        val code = "f(Map<String, Int>(), { a, b -> a }, Reducer<List<Int>, Int> { s, v -> s + v }, ::policy)"

        assertEquals(
            listOf("Map<String, Int>()", "{ a, b -> a }", "Reducer<List<Int>, Int> { s, v -> s + v }", "::policy"),
            callArguments(code, 1),
        )
    }

    @Test
    fun `a comparison is not a type argument`() {
        assertEquals(listOf("a < b", "c > d", "::p"), callArguments("f(a < b, c > d, ::p)", 1))
    }

    @Test
    fun `a function type with an arrow inside type arguments is one argument`() {
        assertEquals(
            listOf("Map<(Int) -> Unit, String>()", "policy = ::p"),
            callArguments("f(Map<(Int) -> Unit, String>(), policy = ::p)", 1),
        )
    }
}
