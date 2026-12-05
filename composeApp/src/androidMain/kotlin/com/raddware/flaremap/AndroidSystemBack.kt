package com.raddware.flaremap

import org.koin.core.annotation.Single

/** Found by the common scan (ADR 0005). */
@Single
internal class AndroidSystemBack : SystemBack {
    override val leavesAppAtRoot: Boolean = true
}
