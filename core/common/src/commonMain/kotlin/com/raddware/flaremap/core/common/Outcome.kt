package com.raddware.flaremap.core.common

public sealed interface Outcome<out T> {
    public data class Success<out T>(public val value: T) : Outcome<T>

    public data class Failure(public val error: AppError) : Outcome<Nothing>
}
