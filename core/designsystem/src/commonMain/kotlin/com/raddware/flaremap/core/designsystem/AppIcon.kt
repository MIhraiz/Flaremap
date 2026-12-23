package com.raddware.flaremap.core.designsystem

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.ic_add
import flaremap.core.designsystem.generated.resources.ic_alcohol
import flaremap.core.designsystem.generated.resources.ic_archive
import flaremap.core.designsystem.generated.resources.ic_as_needed
import flaremap.core.designsystem.generated.resources.ic_back
import flaremap.core.designsystem.generated.resources.ic_body_area
import flaremap.core.designsystem.generated.resources.ic_bristol
import flaremap.core.designsystem.generated.resources.ic_bristol_1
import flaremap.core.designsystem.generated.resources.ic_bristol_2
import flaremap.core.designsystem.generated.resources.ic_bristol_3
import flaremap.core.designsystem.generated.resources.ic_bristol_4
import flaremap.core.designsystem.generated.resources.ic_bristol_5
import flaremap.core.designsystem.generated.resources.ic_bristol_6
import flaremap.core.designsystem.generated.resources.ic_bristol_7
import flaremap.core.designsystem.generated.resources.ic_caffeine
import flaremap.core.designsystem.generated.resources.ic_calendar
import flaremap.core.designsystem.generated.resources.ic_camera
import flaremap.core.designsystem.generated.resources.ic_check
import flaremap.core.designsystem.generated.resources.ic_close
import flaremap.core.designsystem.generated.resources.ic_coach
import flaremap.core.designsystem.generated.resources.ic_coach_filled
import flaremap.core.designsystem.generated.resources.ic_count
import flaremap.core.designsystem.generated.resources.ic_crash_report
import flaremap.core.designsystem.generated.resources.ic_cream
import flaremap.core.designsystem.generated.resources.ic_date_range
import flaremap.core.designsystem.generated.resources.ic_delete
import flaremap.core.designsystem.generated.resources.ic_drag_handle
import flaremap.core.designsystem.generated.resources.ic_drink
import flaremap.core.designsystem.generated.resources.ic_duration
import flaremap.core.designsystem.generated.resources.ic_edit
import flaremap.core.designsystem.generated.resources.ic_exercise
import flaremap.core.designsystem.generated.resources.ic_export
import flaremap.core.designsystem.generated.resources.ic_filter
import flaremap.core.designsystem.generated.resources.ic_flare
import flaremap.core.designsystem.generated.resources.ic_forward
import flaremap.core.designsystem.generated.resources.ic_haptics
import flaremap.core.designsystem.generated.resources.ic_hidden
import flaremap.core.designsystem.generated.resources.ic_illnesses
import flaremap.core.designsystem.generated.resources.ic_illnesses_filled
import flaremap.core.designsystem.generated.resources.ic_info
import flaremap.core.designsystem.generated.resources.ic_insights
import flaremap.core.designsystem.generated.resources.ic_insights_filled
import flaremap.core.designsystem.generated.resources.ic_lock
import flaremap.core.designsystem.generated.resources.ic_mask
import flaremap.core.designsystem.generated.resources.ic_meal
import flaremap.core.designsystem.generated.resources.ic_medication
import flaremap.core.designsystem.generated.resources.ic_more
import flaremap.core.designsystem.generated.resources.ic_note
import flaremap.core.designsystem.generated.resources.ic_offline
import flaremap.core.designsystem.generated.resources.ic_people
import flaremap.core.designsystem.generated.resources.ic_person
import flaremap.core.designsystem.generated.resources.ic_privacy
import flaremap.core.designsystem.generated.resources.ic_reminder
import flaremap.core.designsystem.generated.resources.ic_remove
import flaremap.core.designsystem.generated.resources.ic_repeat
import flaremap.core.designsystem.generated.resources.ic_restore
import flaremap.core.designsystem.generated.resources.ic_retry
import flaremap.core.designsystem.generated.resources.ic_scale
import flaremap.core.designsystem.generated.resources.ic_settings
import flaremap.core.designsystem.generated.resources.ic_sleep
import flaremap.core.designsystem.generated.resources.ic_sleep_quality_1
import flaremap.core.designsystem.generated.resources.ic_sleep_quality_2
import flaremap.core.designsystem.generated.resources.ic_sleep_quality_3
import flaremap.core.designsystem.generated.resources.ic_sleep_quality_4
import flaremap.core.designsystem.generated.resources.ic_sleep_quality_5
import flaremap.core.designsystem.generated.resources.ic_storage
import flaremap.core.designsystem.generated.resources.ic_stress
import flaremap.core.designsystem.generated.resources.ic_supplement
import flaremap.core.designsystem.generated.resources.ic_theme
import flaremap.core.designsystem.generated.resources.ic_therapy
import flaremap.core.designsystem.generated.resources.ic_time
import flaremap.core.designsystem.generated.resources.ic_today
import flaremap.core.designsystem.generated.resources.ic_today_filled
import flaremap.core.designsystem.generated.resources.ic_trackers
import flaremap.core.designsystem.generated.resources.ic_warning
import flaremap.core.designsystem.generated.resources.ic_water
import flaremap.core.designsystem.generated.resources.ic_yes_no
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * How large an icon is drawn. The artwork is on a 24 x 24 grid (`DESIGN_SYSTEM.md` section 8.1) and scales: [Small]
 * (18dp) marks a selected chip or segment, [Default] (24dp) is every other icon, [Large] (48dp) heads a screen state.
 * At Compact density each is one step smaller: 16, 20 and 40dp (section 6.1).
 */
public enum class AppIconSize(internal val dp: Dp, internal val compactDp: Dp) {
    Small(18.dp, 16.dp),
    Default(24.dp, 20.dp),
    Large(48.dp, 40.dp),
}

/** This size at the theme's density (section 6.1). */
internal val AppIconSize.current: Dp
    @Composable @ReadOnlyComposable
    get() = if (AppTheme.density == AppDensity.Compact) compactDp else dp

/**
 * One single-colour icon of [AppIcons]. [mirrorsInRtl] is the "Mirrors in RTL" column of section 8.6;
 * [AppIcon] mirrors it in code, never through the drawable's own auto-mirror flag.
 */
@Immutable
public class AppIconSource internal constructor(
    internal val resource: DrawableResource,
    public val mirrorsInRtl: Boolean,
)

/**
 * The project's icons, one [AppIconSource] each, named after their drawable without the `ic_` prefix
 * (`ic_date_range` is [DateRange]). The masters and the preview sheets are in `docs/designs/icons/` and
 * `docs/designs/foundation/icons/`; an icon is added only when its drawable exists. The active colour of an icon is a
 * theme role (`onPrimaryContainer` on an active item), not part of the files.
 */
public object AppIcons {
    // The first set (`docs/designs/briefs/2026-11-29-icons.md`, section 2.1).
    public val Back: AppIconSource = AppIconSource(Res.drawable.ic_back, mirrorsInRtl = true)
    public val Forward: AppIconSource = AppIconSource(Res.drawable.ic_forward, mirrorsInRtl = true)
    public val Close: AppIconSource = AppIconSource(Res.drawable.ic_close, mirrorsInRtl = false)
    public val Check: AppIconSource = AppIconSource(Res.drawable.ic_check, mirrorsInRtl = false)
    public val Add: AppIconSource = AppIconSource(Res.drawable.ic_add, mirrorsInRtl = false)
    public val More: AppIconSource = AppIconSource(Res.drawable.ic_more, mirrorsInRtl = false)
    public val Settings: AppIconSource = AppIconSource(Res.drawable.ic_settings, mirrorsInRtl = false)
    public val Info: AppIconSource = AppIconSource(Res.drawable.ic_info, mirrorsInRtl = false)
    public val Warning: AppIconSource = AppIconSource(Res.drawable.ic_warning, mirrorsInRtl = false)
    public val Retry: AppIconSource = AppIconSource(Res.drawable.ic_retry, mirrorsInRtl = false)
    public val Offline: AppIconSource = AppIconSource(Res.drawable.ic_offline, mirrorsInRtl = false)

    // The rest of the starter inventory (section 2.2).
    public val Today: AppIconSource = AppIconSource(Res.drawable.ic_today, mirrorsInRtl = false)
    public val Illnesses: AppIconSource = AppIconSource(Res.drawable.ic_illnesses, mirrorsInRtl = false)
    public val Insights: AppIconSource = AppIconSource(Res.drawable.ic_insights, mirrorsInRtl = false)
    public val Coach: AppIconSource = AppIconSource(Res.drawable.ic_coach, mirrorsInRtl = true)
    public val Edit: AppIconSource = AppIconSource(Res.drawable.ic_edit, mirrorsInRtl = false)
    public val Delete: AppIconSource = AppIconSource(Res.drawable.ic_delete, mirrorsInRtl = false)
    public val Calendar: AppIconSource = AppIconSource(Res.drawable.ic_calendar, mirrorsInRtl = false)
    public val DateRange: AppIconSource = AppIconSource(Res.drawable.ic_date_range, mirrorsInRtl = false)
    public val Person: AppIconSource = AppIconSource(Res.drawable.ic_person, mirrorsInRtl = false)
    public val People: AppIconSource = AppIconSource(Res.drawable.ic_people, mirrorsInRtl = false)
    public val Meal: AppIconSource = AppIconSource(Res.drawable.ic_meal, mirrorsInRtl = false)
    public val Drink: AppIconSource = AppIconSource(Res.drawable.ic_drink, mirrorsInRtl = false)
    public val Sleep: AppIconSource = AppIconSource(Res.drawable.ic_sleep, mirrorsInRtl = false)
    public val Medication: AppIconSource = AppIconSource(Res.drawable.ic_medication, mirrorsInRtl = false)
    public val Flare: AppIconSource = AppIconSource(Res.drawable.ic_flare, mirrorsInRtl = false)
    public val Stress: AppIconSource = AppIconSource(Res.drawable.ic_stress, mirrorsInRtl = false)
    public val Exercise: AppIconSource = AppIconSource(Res.drawable.ic_exercise, mirrorsInRtl = true)
    public val Caffeine: AppIconSource = AppIconSource(Res.drawable.ic_caffeine, mirrorsInRtl = false)
    public val Alcohol: AppIconSource = AppIconSource(Res.drawable.ic_alcohol, mirrorsInRtl = false)
    public val Water: AppIconSource = AppIconSource(Res.drawable.ic_water, mirrorsInRtl = false)
    public val Note: AppIconSource = AppIconSource(Res.drawable.ic_note, mirrorsInRtl = false)
    public val Reminder: AppIconSource = AppIconSource(Res.drawable.ic_reminder, mirrorsInRtl = false)
    public val Lock: AppIconSource = AppIconSource(Res.drawable.ic_lock, mirrorsInRtl = false)
    public val Export: AppIconSource = AppIconSource(Res.drawable.ic_export, mirrorsInRtl = false)
    public val Archive: AppIconSource = AppIconSource(Res.drawable.ic_archive, mirrorsInRtl = false)
    public val Camera: AppIconSource = AppIconSource(Res.drawable.ic_camera, mirrorsInRtl = false)
    public val Filter: AppIconSource = AppIconSource(Res.drawable.ic_filter, mirrorsInRtl = false)
    public val Theme: AppIconSource = AppIconSource(Res.drawable.ic_theme, mirrorsInRtl = false)
    public val Haptics: AppIconSource = AppIconSource(Res.drawable.ic_haptics, mirrorsInRtl = false)
    public val Trackers: AppIconSource = AppIconSource(Res.drawable.ic_trackers, mirrorsInRtl = false)
    public val Privacy: AppIconSource = AppIconSource(Res.drawable.ic_privacy, mirrorsInRtl = false)
    public val Mask: AppIconSource = AppIconSource(Res.drawable.ic_mask, mirrorsInRtl = false)
    public val Hidden: AppIconSource = AppIconSource(Res.drawable.ic_hidden, mirrorsInRtl = false)
    public val Storage: AppIconSource = AppIconSource(Res.drawable.ic_storage, mirrorsInRtl = false)

    public val CrashReport: AppIconSource = AppIconSource(Res.drawable.ic_crash_report, mirrorsInRtl = false)

    // Illness profiles (design 04): the reorder handle, Restore and the metric types.
    public val DragHandle: AppIconSource = AppIconSource(Res.drawable.ic_drag_handle, mirrorsInRtl = false)
    public val Restore: AppIconSource = AppIconSource(Res.drawable.ic_restore, mirrorsInRtl = false)
    public val Scale: AppIconSource = AppIconSource(Res.drawable.ic_scale, mirrorsInRtl = false)
    public val YesNo: AppIconSource = AppIconSource(Res.drawable.ic_yes_no, mirrorsInRtl = false)
    public val Count: AppIconSource = AppIconSource(Res.drawable.ic_count, mirrorsInRtl = false)
    public val Duration: AppIconSource = AppIconSource(Res.drawable.ic_duration, mirrorsInRtl = false)
    public val Bristol: AppIconSource = AppIconSource(Res.drawable.ic_bristol, mirrorsInRtl = false)
    public val BodyArea: AppIconSource = AppIconSource(Res.drawable.ic_body_area, mirrorsInRtl = false)

    // Check-in (design 06): "Same as last time".
    public val Repeat: AppIconSource = AppIconSource(Res.drawable.ic_repeat, mirrorsInRtl = false)

    // Treatments (the treatments design's `icons/`): the kinds a starter icon does not cover, and the as-needed use.
    public val Cream: AppIconSource = AppIconSource(Res.drawable.ic_cream, mirrorsInRtl = false)
    public val Supplement: AppIconSource = AppIconSource(Res.drawable.ic_supplement, mirrorsInRtl = false)
    public val Therapy: AppIconSource = AppIconSource(Res.drawable.ic_therapy, mirrorsInRtl = false)
    public val AsNeeded: AppIconSource = AppIconSource(Res.drawable.ic_as_needed, mirrorsInRtl = false)

    // A time (check-in design, `icons/`), which the treatments and reminders frames use too. A clock does not mirror.
    public val Time: AppIconSource = AppIconSource(Res.drawable.ic_time, mirrorsInRtl = false)

    // Filled variants, for the active navigation item only (`DESIGN_SYSTEM.md` section 8.1).
    public val TodayFilled: AppIconSource = AppIconSource(Res.drawable.ic_today_filled, mirrorsInRtl = false)
    public val IllnessesFilled: AppIconSource = AppIconSource(Res.drawable.ic_illnesses_filled, mirrorsInRtl = false)
    public val InsightsFilled: AppIconSource = AppIconSource(Res.drawable.ic_insights_filled, mirrorsInRtl = false)
    public val CoachFilled: AppIconSource = AppIconSource(Res.drawable.ic_coach_filled, mirrorsInRtl = true)

    // Component icons (`docs/designs/briefs/2026-11-29-foundation.md`, part 6). The moons are the lit part only, drawn
    // over a `surface` disc with a `primary` outline and tinted with the sleep colours (`DESIGN_SYSTEM.md` 3.5, 8.4).
    public val Remove: AppIconSource = AppIconSource(Res.drawable.ic_remove, mirrorsInRtl = false)
    public val SleepQuality1: AppIconSource = AppIconSource(Res.drawable.ic_sleep_quality_1, mirrorsInRtl = false)
    public val SleepQuality2: AppIconSource = AppIconSource(Res.drawable.ic_sleep_quality_2, mirrorsInRtl = false)
    public val SleepQuality3: AppIconSource = AppIconSource(Res.drawable.ic_sleep_quality_3, mirrorsInRtl = false)
    public val SleepQuality4: AppIconSource = AppIconSource(Res.drawable.ic_sleep_quality_4, mirrorsInRtl = false)
    public val SleepQuality5: AppIconSource = AppIconSource(Res.drawable.ic_sleep_quality_5, mirrorsInRtl = false)

    // The seven Bristol stool types of the Bristol input (`DESIGN_SYSTEM.md` section 11).
    public val Bristol1: AppIconSource = AppIconSource(Res.drawable.ic_bristol_1, mirrorsInRtl = false)
    public val Bristol2: AppIconSource = AppIconSource(Res.drawable.ic_bristol_2, mirrorsInRtl = false)
    public val Bristol3: AppIconSource = AppIconSource(Res.drawable.ic_bristol_3, mirrorsInRtl = false)
    public val Bristol4: AppIconSource = AppIconSource(Res.drawable.ic_bristol_4, mirrorsInRtl = false)
    public val Bristol5: AppIconSource = AppIconSource(Res.drawable.ic_bristol_5, mirrorsInRtl = false)
    public val Bristol6: AppIconSource = AppIconSource(Res.drawable.ic_bristol_6, mirrorsInRtl = false)
    public val Bristol7: AppIconSource = AppIconSource(Res.drawable.ic_bristol_7, mirrorsInRtl = false)

    /** The glyph of Bristol type [type], from 1 to 7. */
    public fun bristol(type: Int): AppIconSource = bristolTypes[(type - 1).coerceIn(0, bristolTypes.lastIndex)]

    private val bristolTypes: List<AppIconSource> =
        listOf(Bristol1, Bristol2, Bristol3, Bristol4, Bristol5, Bristol6, Bristol7)

    /** Every icon above, once, so a test can hold the set against the drawables. */
    internal val all: List<AppIconSource> = listOf(
        Back,
        Forward,
        Close,
        Check,
        Add,
        More,
        Settings,
        Info,
        Warning,
        Retry,
        Offline,
        Today,
        Illnesses,
        Insights,
        Coach,
        Edit,
        Delete,
        Calendar,
        DateRange,
        Person,
        People,
        Meal,
        Drink,
        Sleep,
        Medication,
        Flare,
        Stress,
        Exercise,
        Caffeine,
        Alcohol,
        Water,
        Note,
        Reminder,
        Lock,
        Export,
        Archive,
        Camera,
        Filter,
        Theme,
        Haptics,
        Trackers,
        Privacy,
        Mask,
        Hidden,
        Storage,
        CrashReport,
        DragHandle,
        Restore,
        Scale,
        YesNo,
        Count,
        Duration,
        Bristol,
        BodyArea,
        Repeat,
        Cream,
        Supplement,
        Therapy,
        AsNeeded,
        Time,
        TodayFilled,
        IllnessesFilled,
        InsightsFilled,
        CoachFilled,
        Remove,
        SleepQuality1,
        SleepQuality2,
        SleepQuality3,
        SleepQuality4,
        SleepQuality5,
        Bristol1,
        Bristol2,
        Bristol3,
        Bristol4,
        Bristol5,
        Bristol6,
        Bristol7,
    )
}

/**
 * An icon tinted with [tint], or with the content colour of its surface, at [size]. An icon that only decorates gets a
 * null [contentDescription]; an icon that is the only content of a control needs one (A11Y-03).
 */
@Composable
public fun AppIcon(
    icon: AppIconSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: AppIconSize = AppIconSize.Default,
) {
    val mirrored = icon.mirrorsInRtl && LocalLayoutDirection.current == LayoutDirection.Rtl
    Icon(
        painter = painterResource(icon.resource),
        contentDescription = contentDescription,
        modifier = modifier
            .size(size.current)
            .graphicsLayer { if (mirrored) scaleX = -1f },
        tint = if (tint.isSpecified) tint else LocalContentColor.current,
    )
}
