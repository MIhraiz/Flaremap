package com.raddware.flaremap.feature.illnessdetail.impl

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.raddware.flaremap.core.designsystem.AppPaneRole
import com.raddware.flaremap.feature.illnessdetail.api.IllnessDetailRoute
import com.raddware.flaremap.feature.illnessdetail.api.PhotoRoute
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Which pane each entry of this feature takes in the list-detail scene (ADR 0004). */
class IllnessDetailEntriesTest {
    private val provider = entryProvider<NavKey> { illnessDetailEntries() }

    @Test
    fun anIllnessDetailIsTheDetailPaneBesideTheList() {
        assertTrue(AppPaneRole.isDetail(provider(IllnessDetailRoute(illnessId = "i1")).metadata))
    }

    @Test
    fun aPhotoIsNotADetailPane() {
        assertFalse(AppPaneRole.isDetail(provider(PhotoRoute(photoId = "p1")).metadata))
    }
}
