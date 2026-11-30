# Plan: align the design system with the foundation design

- Date: 2026-11-30.
- Requested by the owner, 2026-11-30, through the coordinator. The owner answered the (b) list of
  `docs/designs/foundation/REVIEW.md` and asked to record the answers, write this plan and implement
  it.
- Rules: PROC-01, PROC-02, PROC-04, PROC-05, UI-01 to UI-07, UI-13, UI-15, A11Y-01 to A11Y-06, KT-02.

## Owner decisions (2026-11-30)

These are the approvals this plan builds on (PROC-01). The numbers are those of the review's (b) list.

| # | Decision |
|---|---|
| 1 | The active colour is teal. DS 8.6 is closed. Orange is dropped, because it equals `severity.fill.7` |
| 2 | Text font: Atkinson Hyperlegible Next replaces Inter. Bundle Atkinson Hyperlegible Next, Bricolage Grotesque (numbers and titles), and Alexandria with IBM Plex Sans Arabic (Arabic). Take them only from github.com/google/fonts or the foundry's own release. Read each licence; it must be OFL. Bundle only the weights the design uses |
| 3 | Arabic uses Alexandria and IBM Plex Sans Arabic. Digits are always Western (0 to 9), never Eastern Arabic. DS 15.3 and 15.4 are closed |
| 4 | Tab labels follow DS: `labelMedium` |
| 5 | The grid becomes 2dp. The existing tokens stay; 6dp is added |
| 6 | Disabled button container: the coordinator delegated the choice; this plan chose 12% `onSurface` (see the table below) |
| 7 | Text field: Material's floating label inside the field. The design's 8dp corners and 56dp height stay only where they match Material's field |
| 8 | `ic_warning` may be tinted `error` in an error message. DS 8.5 is amended |
| 9 | Loading indicator: Material's default shape sequence, no custom shapes |
| 10 | Empty states have a picture (an illustration). Until one exists, a dashed rounded square in DS's gap colour (`outlineVariant`) stands in |
| 11 | Focus ring: 2dp `onSurface`, 2dp offset. Add a critical owner test |
| 12 | Snackbar "Undo" stays 40dp high: an owner exception to A11Y-01 for that control. Add a critical owner test |
| 13 | Bento: one column when two do not fit. Add the rule to DS 10 |
| 14–16 | Accepted: the motion proposals, star normalisation, the 144dp large severity shape and the 32dp heatmap cell |
| 17 | Accepted, each with a critical owner test: band-button colours, the nothing-selected severity state, the tonal label and empty-state action, one dialog for date and time |
| 18 | Decided after a UX review (owner, 2026-11-30): DS 1 principle 2 and the DS 6 elevation rule are rewritten, menus use `surfaceContainerHighest` (DS 3.2), the deliberate deviations from Material go in DS 14, and the pill's edge contrast gets an owner device test |

Two other points stay as owner test notes and change nothing now: the HTML frames in the repository,
and the design's screen-state copy against the code's.

Choices this plan makes where the decisions leave room (PROC-01):

| Topic | Choice | Reason |
|---|---|---|
| Disabled container | 12% `onSurface`, Material's default, which the code already has | It matches the design's own switch and text field. A 12% container separates a disabled button from the surface more clearly than 10% for people with low vision. 38% content stays as it is |
| Text-field corners | Material's 4dp (`extraSmall`), not the design's 8dp | Material's outlined field uses extra-small corners. An 8dp field would look like neither Material nor a chip |
| Text-field height | 56dp minimum | Material's own minimum height, so it already matches |
| Tabular figures | `tnum` on every type role | DS 4.1 asks for them on updating and column numbers. Atkinson Hyperlegible Next, Bricolage Grotesque and Alexandria have the feature. IBM Plex Sans Arabic does not, so the feature does nothing there |
| `labelSmall` in Arabic | 12sp with 19sp line height | DS 4.2: minimum 12sp, and `labelSmall` is not used in Arabic. Raising it keeps a stray use readable |
| Empty-state placeholder | 96dp, `extraLarge` corners, 2dp dashed `outlineVariant` stroke | The design's size and stroke, in DS's gap colour (decision 10) |

## Scope

Documents:

- `DESIGN_SYSTEM.md` 1, 3.2, 3.4, 4.1, 4.2, 6, 7, 8.5, 8.6, 10, 11, 12, 14 and 15.
- `standards.md`: UI-01 and the A11Y-01 exception.
- ADR 0002 and ADR 0007: font sources and the end of the D11 "no fonts" decision.
- The D11 row of the infrastructure plan.
- A note in the foundation brief.
- `UNVERIFIED.md`: one group of critical owner tests.
- `REVIEW.md`: the owner's answers.

Code in `core:designsystem` and `core:ui` only. No new library or plugin. The fonts are resource
files.

Out of scope:

- New components: the review's (c) list. Each arrives with its screen.
- The DS reference block in the other 16 briefs. It still says Inter and 4dp; the coordinator decides.

## API changes

```kotlin
// core:designsystem
public enum class AppIconSize { Small, Default, Large }   // 18, 24 and 48dp

public fun AppIcon(
    icon: AppIconSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: AppIconSize = AppIconSize.Default,
)

public fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: AppIconSource? = null,
)

public data class AppTextFieldOptions(
    /* existing fields */
    val errorMessage: String? = null,   // shown under the field with ic_warning; implies an error
)

/** Stands in for an empty-state picture until its illustration exists. */
public fun AppPicturePlaceholder(modifier: Modifier = Modifier)

public data class AppSpacing(/* existing fields */ val x1Half: Dp /* 6dp */)

public object AppIcons {
    /* existing */
    val Remove; val SleepQuality1; …; val SleepQuality5
}

// core:ui
public class EmptyStateAction(val label: String, val onClick: () -> Unit, val icon: AppIconSource? = null)

public fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    action: EmptyStateAction? = null,
    picture: @Composable () -> Unit = { AppPicturePlaceholder() },
)

public fun String.withWesternDigits(): String
```

Internal changes, with no public signature:

- `AppTheme` loads the bundled fonts and provides the typography with them. In the Arabic locale it
  uses the Arabic families and line heights about 20% taller.
- Every role has letter spacing 0 and `tnum`.
- `AppButton` and `AppSwitch` draw the focus ring.
- The default empty slot is `EmptyState(screen_empty)` with the placeholder picture and no action.
  A screen passes its own `EmptyState` with its action.
- The default error and offline slots: a 48dp icon, the message in `titleMedium`, "Try again" with
  `ic_retry`, and 24dp padding.

## Commit split

Each commit builds and passes its tests on its own, in this order.

1. `docs(design-system): record the foundation decisions and the 2dp grid`
   - All documents above except the font sources in ADR 0002 and ADR 0007.
   - The `x1Half` token, and `TokenTest` updated for it.
2. `feat(designsystem): bundle the fonts and set tracking and tabular figures`
   - The eight font files and the licence texts.
   - `AppFonts`, the typography changes, and the font records in ADR 0002 and ADR 0007.
   - Tests.
3. `feat(designsystem): add icon sizes, button icon, field error, focus ring and the empty picture`
   - Also `core:ui`: the screen states, `EmptyState` and the digit helper. Tests.
4. `feat(designsystem): add the foundation component icons`
   - The six drawables, the `AppIcons` entries and `checkDrawables`.

## Verification

Narrowest tasks (PROC-05):

- `:core:designsystem:jvmTest` and `:core:designsystem:checkDrawables`.
- `:core:ui:jvmTest`.
- detekt and ktlint on both modules.
- `:architecture-tests:test` for the literal rules.

Each new test is planted: the code is broken, the test is seen to fail, then the code is reverted.
iOS and Android rendering of the fonts is unverified and goes to `UNVERIFIED.md`.

## Design check

- Patterns: Facade, unchanged (`App*` over Material). `EmptyState` is a slot API, so a screen picks
  its picture and action without flags.
- SOLID: the theme alone resolves the fonts, so components stay closed to font changes. Each new
  parameter has a default, so callers do not change (open-closed).
- Clean Architecture: no new dependency. `core:ui` depends only on `core:designsystem` and `core:mvi`,
  as before.
