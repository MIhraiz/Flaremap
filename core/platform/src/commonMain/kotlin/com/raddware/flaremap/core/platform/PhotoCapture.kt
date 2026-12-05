package com.raddware.flaremap.core.platform

/**
 * Takes a photo, or picks an image file, and keeps it in the app's private storage (SPEC E7). Implemented per platform
 * in `:composeApp` (KMP-02); a source the platform lacks is missing from [sources], and [take] answers
 * [PhotoResult.NotAvailable] for it (ARCH-02). Which camera is used is plan question Q20; this shape fits the system
 * camera, and an in-app camera would need a preview it cannot carry.
 */
public interface PhotoCapture {
    /** The sources this platform offers; empty where it offers none. */
    public val sources: Set<PhotoSource>

    /** Lets the user take or pick one photo from [source] and stores it privately; waits for the user. */
    public suspend fun take(source: PhotoSource): PhotoResult
}

public enum class PhotoSource {
    /** A new photo from the camera. */
    Camera,

    /** An existing image file the user chooses. */
    File,
}

public sealed interface PhotoResult {
    /** The photo is stored in the app's private storage as [fileName]. */
    public data class Stored(public val fileName: String) : PhotoResult

    /** The user closed the camera or the chooser without a photo. */
    public data object Cancelled : PhotoResult

    /** The photo could not be stored. */
    public data object NotStored : PhotoResult

    /** The platform does not offer this source (ARCH-02). */
    public data object NotAvailable : PhotoResult
}
