package com.raddware.flaremap.core.common

public sealed interface AppError {
    public data object NotFound : AppError

    public data object Invalid : AppError

    public data object Storage : AppError

    /** The platform does not have the capability (ARCH-02). */
    public data object NotAvailable : AppError

    public data object Unexpected : AppError
}
