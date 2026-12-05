package com.raddware.flaremap

import org.koin.core.annotation.Single

/** Found by the common scan (ADR 0005). */
@Single
internal class DesktopSystemBack : SystemBack {
    override val leavesAppAtRoot: Boolean = false
}
