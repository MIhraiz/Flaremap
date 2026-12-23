package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.FailureDetail
import com.raddware.flaremap.core.data.opening.NativeLibraryLoad
import org.koin.core.annotation.Single

/** Found by the common scan. On iOS the libraries are linked into the app, so they are there when it runs. */
@Single
internal class IosNativeLibraryLoad : NativeLibraryLoad {
    override suspend fun failureOf(use: () -> Unit): FailureDetail? {
        use()
        return null
    }
}
