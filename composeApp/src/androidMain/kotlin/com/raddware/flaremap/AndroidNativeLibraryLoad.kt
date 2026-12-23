package com.raddware.flaremap

import com.raddware.flaremap.core.data.opening.FailureDetail
import com.raddware.flaremap.core.data.opening.NativeLibraryLoad
import org.koin.core.annotation.Single

/**
 * Found by the common scan. A library is loaded when the class that needs it is first used, so the first failure is an
 * `UnsatisfiedLinkError`, or an `ExceptionInInitializerError` around what the loader threw, and every later one a
 * `NoClassDefFoundError`. All three are a [LinkageError].
 */
@Single
internal class AndroidNativeLibraryLoad : NativeLibraryLoad {
    override suspend fun failureOf(use: () -> Unit): FailureDetail? = try {
        use()
        null
    } catch (failure: LinkageError) {
        val said = failure.cause ?: failure
        FailureDetail(said::class.java.name, said.message)
    }
}
