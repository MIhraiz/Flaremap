package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DataLocation
import com.raddware.flaremap.core.platform.DataPlace
import org.koin.core.annotation.Single

/**
 * Found by the common scan. The data is in an iCloud or a computer backup, if the user makes one (owner, 2026-11-29).
 */
@Single
internal class IosDataLocation : DataLocation {
    override val place: DataPlace = DataPlace.PhoneAndItsBackups
}
