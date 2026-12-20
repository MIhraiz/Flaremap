package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DataLocation
import com.raddware.flaremap.core.platform.DataPlace
import org.koin.core.annotation.Single

/** Found by the common scan. The manifest's backup rules leave everything out of a cloud backup (C25). */
@Single
internal class AndroidDataLocation : DataLocation {
    override val place: DataPlace = DataPlace.PhoneOnly
}
