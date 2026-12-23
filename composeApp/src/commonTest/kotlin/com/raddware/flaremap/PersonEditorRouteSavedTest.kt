package com.raddware.flaremap

import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.raddware.flaremap.feature.people.api.PersonEditorRoute
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

/** The person editor's route in saved state, with its opening number (S1045), as `IllnessEditorRouteSavedTest` does. */
class PersonEditorRouteSavedTest {
    /** The route as saved before it had a number, under the same serial name. */
    @Serializable
    @SerialName("com.raddware.flaremap.feature.people.api.PersonEditorRoute")
    private data class UnnumberedRoute(val personId: String? = null)

    @Test
    fun aRouteSavedWithoutANumberComesBackAsTheFirstOpening() {
        val saved = encodeToSavedState(UnnumberedRoute.serializer(), UnnumberedRoute(personId = "p1"))

        val restored = decodeFromSavedState(PersonEditorRoute.serializer(), saved)

        assertEquals(PersonEditorRoute(personId = "p1", opening = 0), restored)
    }

    @Test
    fun aNumberedRouteComesBackWithItsNumber() {
        val route = PersonEditorRoute(opening = 7)

        val saved = encodeToSavedState(PersonEditorRoute.serializer(), route)

        assertEquals(route, decodeFromSavedState(PersonEditorRoute.serializer(), saved))
    }
}
