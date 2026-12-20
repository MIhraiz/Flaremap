package com.raddware.flaremap

import com.raddware.flaremap.core.platform.DataLocation
import com.raddware.flaremap.core.platform.DataPlace
import org.koin.core.annotation.Single

/** Found by the common scan. The app makes no copy of the data, but the user's backup of the computer may. */
@Single
internal class DesktopDataLocation : DataLocation {
    override val place: DataPlace = DataPlace.ComputerAndItsBackups
}
