package com.raddware.flaremap

import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The illness editor's route in saved state, with its opening number (ADR 0004, amendment of 2026-12-20). Here and not
 * in `IllnessesRoutesTest`: the API module's tests have no format to write a payload with.
 */
class IllnessEditorRouteSavedTest {
    /** The route as saved before it had a number, under the same serial name. */
    @Serializable
    @SerialName("com.raddware.flaremap.feature.illnesses.api.IllnessEditorRoute")
    private data class UnnumberedRoute(val illnessId: String? = null, val templateKey: String? = null)

    @Test
    fun aRouteSavedWithoutANumberComesBackAsTheFirstOpening() {
        val saved = encodeToSavedState(UnnumberedRoute.serializer(), UnnumberedRoute(illnessId = "i1"))

        val restored = decodeFromSavedState(IllnessEditorRoute.serializer(), saved)

        assertEquals(IllnessEditorRoute(illnessId = "i1", opening = 0), restored)
    }

    @Test
    fun aNumberedRouteComesBackWithItsNumber() {
        val route = IllnessEditorRoute(templateKey = "eczema", opening = 7)

        val saved = encodeToSavedState(IllnessEditorRoute.serializer(), route)

        assertEquals(route, decodeFromSavedState(IllnessEditorRoute.serializer(), saved))
    }
}
