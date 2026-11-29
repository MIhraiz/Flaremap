# Flaremap design brief: illness profiles and metrics

Run after the app shell brief. Covers the Illnesses destination list, creating and editing an
illness (feature A2), all eight metric types and their inputs, the body-area region input (from
feature E1) and photo capture (from feature E7). This brief owns the metric input components that
the check-in, onboarding and flare briefs reuse.

## How to use this brief

- This brief is self-contained: it holds everything the design needs, including the design-system
  reference at the end. Paste it whole.
- Use invented sample data only: sample names (for example "Sam", "Me"), sample illnesses and
  sample values. Never real health data, real names or secrets.
- Where this brief is silent or two rules seem to conflict, do not invent behaviour. Add a
  question to the question list (part 9) and design the rest.
- Tags such as `[B1]` or `[DS 3.4]` show where a requirement comes from: a feature ID in the
  product spec, or a section of the design-system reference at the end of this brief. `[Qn]` marks
  a proposal that depends on open question n.

## Part 1. Product context

Flaremap is an illness and diet tracker for people living with a long-term condition such as
eczema, IBS, migraine, asthma or acne, and for people who care for someone with one. It helps them
log symptoms, meals, sleep, context and treatments in a few taps, and see patterns over time. It
runs on Android and iOS phones and on desktop (Windows, macOS, Linux), with tablets and foldables
through adaptive layouts.

Fixed product rules that shape every screen:

- Local-only and offline-first. No accounts, no sign-in, no sync between devices.
- Not medical advice and no diagnosis. Association is never presented as causation; every insight
  carries a confidence level and appears only above a minimum-data gate.
- Data hierarchy: Person, then Illness, then Metrics. Every screen shows only the active person's
  data. A person is marked "me" or "someone I care for"; that changes wording only.
- Minimal text: labels of 1 to 3 words, one-line insights, icon, colour and number first.
- Severity is entered on a 0 to 10 scale. Sleep quality is a separate 1 to 5 scale.
- History is never truncated: any range or day since the first entry can be viewed.
- Arabic is the first additional language, and every screen supports right-to-left.

## Part 2. Rules for every screen

These apply to every screen and sheet in this brief.

States. Every screen has these phases, and each needs a frame:

- Loading: the first phase. It appears only after a short delay, so a fast local load never
  flashes. It uses the shared progress indicator: the Expressive loading indicator, or with reduced
  motion a still `primary` circle whose opacity pulses from 35% to full and back, 900 ms each way
  [DS 7]. No skeleton blocks are needed.
- Empty: one shape and one action, with no guilt wording.
- Error: a short message and a retry action, in the `error` roles only where an action failed.
- Content: the normal screen. While content refreshes it stays visible, with a small progress
  indicator; nothing is blanked.
- Offline: only for screens that fetch from the network. No P1 screen fetches, so no offline frame
  is needed unless this brief says otherwise.

Actions and input:

- One primary action per screen: one filled `primary` button, every other button tonal. On the
  three destinations (Today, Illnesses, Insights) the quick-log button is that one filled action, so
  buttons on those screens and their cards are tonal (proposed rule; each brief flags where it
  applies).
- A destructive action either asks for confirmation (a dialog using the `error` roles) or offers
  undo (a snackbar with "Undo"). The undo offer stays until the user acts or dismisses it.
- Text input is never lost: after a failed save the fields keep what was typed. While typed text is
  still being checked, or is invalid, the submit button is shown disabled or loading.

Copy [H3]:

- Labels of 1 to 3 words, one-line insights. Propose English copy in the frames; Arabic follows
  later.
- Never use guilt, failure or loss wording about missed logging: no "You missed", "Streak lost",
  "Don't forget", "Failed to log". Missed days are neutral gaps.
- Wording can differ for "me" and "someone I care for" (for example "How are you?" and
  "How is Sam?"). Show one example where it applies.

Layout:

- Phone first, then the larger window sizes in DS 10.
- Everything on the 4dp grid, using the spacing tokens only.
- Start and end, never left and right. Every main screen has a mirrored right-to-left frame [J4].
- No fixed height on any container that holds text; use a minimum height where a 48dp touch target
  needs one. Every interactive element has a 48 x 48dp target, even when it looks smaller.
- Every screen works at 200% font scale: text wraps and layouts reflow; nothing is clipped or
  truncated without a way to read it.
- Light and dark themes for every frame.

Accessibility [J3]:

- Contrast: text 4.5:1, large text and meaningful graphics 3:1.
- Never colour alone: severity has shape and number, selection has a ring or pill, a status dot has
  a label.
- Every icon-only control has a spoken label; every chart has a one-line text summary. List these
  labels and summaries in the hand-off.
- Reduced motion removes morphs and springs, leaving cross-fades.

Platforms:

- Each platform capability (notifications, camera, biometric lock, haptics) can be missing on a
  platform. Where this brief uses one, design the "not available" form: the control hides, or shows
  a short neutral note. Desktop has no haptics.
- Desktop adds hover and focus states, visible focus rings and scroll bars.

Not in P1. Do not design anything that belongs to the Coach (the violet tertiary role and every
model-written surface), and nothing listed under "Not in P1" in this brief.

## Part 3. Screens and sheets

Purpose and user: an illness in Flaremap is data, not a hardcoded feature. A person tracks one or
more illnesses; each has a name, an accent colour, a shape [Q1] and an ordered list of metrics.
People with any condition can set up what they want to track in under a minute, from a template
(eczema, IBS, migraine, asthma, acne) or from blank.

### 3.1 Illnesses list (destination)

- Job: show the active person's illnesses and open one.
- Content: one row or card per illness with name, accent graphic, and today's value if logged
  [Q2]. Archived illnesses are reachable in a separate section or filter, not mixed in.
- Primary action: on this destination the quick-log button is the one filled action, so "Add illness" is tonal [Q15].
- States: loading; empty (no illnesses: one shape, "Add illness"); error; content; content with
  archived illnesses.
- Expanded and larger: list and illness detail side by side (the detail is designed in the illness
  detail brief; show a placeholder pane here).

### 3.2 Add illness: choose a template [A2]

- Job: start an illness from a template or blank.
- Content: template options Eczema, IBS, Migraine, Asthma, Acne and "Blank". Choosing one opens the
  illness editor prefilled with that template's metrics [Q3].
- States: content; loading; error.

### 3.3 Illness editor [A2]

- Job: name the illness, pick its accent and shape, and order its metrics.
- Content: name field; accent picker with the seven accents (each swatch labelled with its name,
  never colour alone); shape picker [Q1]; ordered metric list with drag-to-reorder handles; "Add
  metric".
- Each metric row: name, type, a "Required in check-in" switch, and its direction (lower or higher
  is better) for charts.
- Primary action: "Save". Text input is kept after a failed save; "Save" is disabled while the name
  is empty.
- Destructive: "Archive illness" (illnesses are archived, never deleted) with a confirmation, and
  "Restore" for an archived one [Q4]. Removing a metric from the list keeps its history [Q5].
- States: content (new from template, new blank, editing existing); saving; save failed (input
  kept, error message); archived (read-only with "Restore").
- Flow limit: a custom illness is created in under a minute.

### 3.4 Metric editor [A2]

- Job: add or edit one metric.
- Content: name; type, one of the eight below; "Required in check-in"; direction (lower or higher
  is better), shown only for types that chart [Q6]; type-specific settings [Q7].
- Editing an existing metric keeps old entries (history is versioned); say so in one line only if
  the change affects how old entries read [Q5].
- Primary action: "Save".
- States: new; editing; save failed.

### 3.5 Metric inputs (components owned by this brief)

Each is a component used inside the check-in sheet, flare mode and onboarding. Draw each in empty,
filled and disabled states, light and dark, right-to-left, and 200% font.

| Type | Input |
|---|---|
| Scale 0 to 10 | The foundation severity input: large shape with number, minus and plus steppers, five band buttons, "None" chip [DS 11] |
| Yes / no | Two chips, "Yes" and "No", or a switch [Q8] |
| Count | A number with minus and plus steppers |
| Duration | Duration chips or a minutes and hours picker [Q8] |
| Bristol | Seven options for the Bristol stool scale types 1 to 7, each with a number and a glyph [Q9] |
| Body area | The region input below |
| Photo | The photo capture below |
| Note | A multi-line text field |

### 3.6 Body-area region input [E1, A2]

- Job: log which body regions are affected, with a severity per region, in two taps.
- Content: a neutral front and back silhouette with about 30 predefined regions [Q10]; a front and
  back toggle; tap a region to select it, or brush across several; each selected region gets a
  severity value (0 to 10, using the severity colours and shapes as a legend, with the number).
- Regions are filled with the severity colour of their value; unselected regions are neutral.
  Never colour alone: a selected region shows its number, and the selection list below the
  silhouette names each region with its value.
- Screen-reader form: a list of regions that can each be selected and given a value without the
  silhouette.
- States: nothing selected; one region selected with a value; several regions; brush in progress.
- Flow limit: a region is logged in two taps.
- The silhouette is an illustration: one light and one dark file, with each region as a separate
  closed path named by its region id [Q10].

### 3.7 Photo capture [E7, A2]

- Job: take a photo for a photo metric, kept privately in the app.
- Content: camera view with capture, retake and use; on desktop a file picker instead [Q11]; a
  one-line note that the photo stays private to the app and is not added to the gallery [Q12].
- States: camera permission not granted (a short neutral explanation and a button to allow);
  camera not available on this device (file picker or a neutral note); capturing; preview; saving;
  save failed.
- Primary action: "Use photo".
- Destructive: removing a captured photo before it is saved: no confirmation is proposed [Q14]; deleting a saved photo
  is covered in the illness detail brief.

## Part 4. Layout

- Illnesses list: one pane on compact and medium; list and detail side by side on expanded and
  larger.
- Editors: full screen on phone; a dialog or the detail pane on larger windows [Q13].
- Body map: the silhouette scales with the window; the region list sits below on phone and beside
  it on wider windows. The silhouette does not mirror in right-to-left (front and back are not
  directional), but the toggle and the list do.
- Drag handles for reorder work by keyboard on desktop (move up, move down).

## Part 5. Motion

- Reorder: the dragged row lifts (tonal change, no shadow on content) and others make room with a
  spring. Reduced motion: rows swap with a cross-fade.
- Region selection: the region fills with its severity colour. Reduced motion: instant fill.
- Template to editor: shared-element style transition optional. Reduced motion: cross-fade.

## Part 6. Icons

Reuse: `ic_add`, `ic_edit`, `ic_delete`, `ic_archive`, `ic_camera`, `ic_note`, `ic_back`,
`ic_forward`, `ic_more`, `ic_close`, `ic_check`, `ic_remove`.

New, owned by this brief:

| Name | Meaning | Mirrors in RTL |
|---|---|---|
| `ic_drag_handle` | Reorder handle | no |
| `ic_restore` | Restore an archived illness | no |
| `ic_body_area` | Body-area metric type | no |
| `ic_scale` | Scale 0 to 10 metric type | no |
| `ic_yes_no` | Yes / no metric type | no |
| `ic_count` | Count metric type | no |
| `ic_duration` | Duration metric type | no |
| `ic_bristol` | Bristol metric type | no |
| `ic_flip` | Front and back toggle on the body map | no |
| `ic_bristol_1` to `ic_bristol_7` | Bristol type glyphs, if glyphs are used [Q9] | no |

Illustration: `body_silhouette_front_light`, `body_silhouette_front_dark`,
`body_silhouette_back_light`, `body_silhouette_back_dark`.

## Part 7. Tokens and components

- Accent swatches: all seven accents in DS 3.6, with container pairs for labelled chips.
- Severity fills, text colours and stroke from DS 3.4 for the severity input and body regions.
- Text: `headlineSmall` titles, `titleMedium` metric names, `bodyMedium` supporting text,
  `labelMedium` chips.
- Components: list row, text field, switch, chip, segmented tabs (front and back), severity input,
  buttons, dialog, top app bar, empty state.

## Part 8. Not in P1

The heat overlay on the body map over a range; organising photos by body region; the ghost overlay
and before and after slider; the backup choice for photos; importing or exporting illness
templates as files or QR codes; questionnaires.

## Part 9. Open questions

1. Identity shape for illnesses: the product spec gives each illness "a shape", but whether it is a
   fixed identity shape separate from the severity family is undecided. Show the editor with an
   accent only, and one option with a shape picker.
2. What the Illnesses list shows per illness (today's value, sparkline, nothing) is not specified.
3. Whether a template can be previewed before choosing, and what "confirm metrics" looks like here
   versus onboarding, is not specified.
4. Where archived illnesses live and whether they can be restored is not specified; the spec says
   only "archived, never hard-deleted".
5. How removing or editing a metric is explained to the user is not specified.
6. Which metric types have a direction (lower or higher is better): the spec says each metric has
   one, but yes / no, note and photo do not chart.
7. Type-specific settings (count unit, duration range, body-area severity on or off) are not
   specified.
8. The exact input for yes / no and duration is not specified.
9. Bristol scale: whether types are shown with glyphs, words or numbers is not specified.
10. Body regions: the spec says "about 30 predefined regions" but does not list them. Propose a
    region set and names as a draft for the owner to approve.
11. Camera on desktop: a file picker is the expected substitute, not yet decided.
12. Photo privacy copy: on iOS the app's data is included in the user's iCloud and computer backups,
    while on Android it is left out of platform backup. A line such as "stays on this device" may be
    inaccurate on iOS. Propose wording that is true on both.
13. Editor placement on larger windows is not specified.
14. Whether discarding a captured but unsaved photo needs a confirmation or undo is not specified.
15. One primary action per screen: on the Illnesses destination the quick-log button is the filled
    action, so "Add illness" is tonal. Confirm, or say which wins.

## Part 10. Deliverables and acceptance

Window sizes for frames:

| Name | Frame (dp) | Size class |
|---|---|---|
| Phone | 360 x 800 | Compact, under 600 wide |
| Tablet portrait or unfolded | 720 x 1024 | Medium, 600 to 839 wide |
| Tablet landscape | 1024 x 768 | Expanded, 840 to 1199 wide |
| Desktop | 1440 x 900 | Large, 1200 and up |

Frames to deliver:

1. Every screen and sheet in part 3, phone size, in every state that part lists, in light
   and dark.
2. The primary state of each main screen at the tablet and desktop sizes, light theme, where the
   layout differs from the phone (panes, rail, dialogs).
3. The primary state of each main screen in right-to-left with draft Arabic text in the proposed
   Arabic fonts, marked "draft translation". Any chart appears in both directions (time running
   left-to-right and right-to-left) until the direction is decided.
4. The primary state of each main screen at 200% font scale, phone size.
5. The interaction notes in part 5 (motion) and part 3 (taps), including the tap count for
   each flow that has a limit.

Files to deliver:

- An export of the frames, named `<screen>-<state>-<theme>[-rtl|-200]`, for example
  `checkin-content-dark-rtl`.
- An `icons/` folder for the icons this brief owns (part 6), laid out as in the icon brief:
  `icons/svg/ic_<name>.svg` (masters), `icons/xml/ic_<name>.xml` (vector drawables) and a preview
  sheet at the top of `icons/` (every icon at 24 and 48px, light and dark surface, default and active
  colour, mirrored icons also shown flipped, each labelled with its file name). All files meet DS 8. Deliver only the icons the frames actually use; drop any listed icon you did not need and say so.
- A deviation list: every place the design departs from this brief or the reference (a new value, a
  changed component, a different layout), each with its reason.
- A question list: every gap or conflict you found, numbered, with your proposed answer if you have
  one. Include the open questions in part 9 that the design leaves unresolved.
- A list of the spoken labels for icon-only controls and the text summary for each chart.

Acceptance:

- Every colour, type style, corner, spacing and size in the frames is a token from the reference,
  or appears in the deviation list.
- Every icon is a named component from part 6 or the starter inventory, and every new icon has
  its SVG and XML.
- Every state in part 3 has a frame in both themes.
- The right-to-left and 200% frames show nothing clipped, overlapped or misordered.
- The flow limits in part 3 hold in the tap walk-through.

## Reference: the Flaremap design system

This block is identical in every brief. Its headings are numbered as in the project's design-system
document, and "DS 3.4" anywhere in this brief means the heading DS 3.4 below. Use these
names and values exactly; a design that needs a value not listed here records it as a deviation.

### DS 1 Principles

1. Number, shape, colour, then words. A screen is readable from its numbers and shapes alone.
   Labels are 1 to 3 words; insights are one line.
2. Calm paper, quiet chrome. Warm neutral surfaces, flat tonal layers, no drop shadows on content.
   Only floating navigation, the quick-log button and menus are elevated.
3. Severity is a shape first. Spikier means worse. Colour reinforces the shape and is never the
   only signal.
4. Each key colour has one job. Teal is action and completion. Clay is caution. Violet is the
   Coach (not in P1). The warm ramp is severity.
5. Gaps are neutral. Missing data is drawn as absence, never as failure.
6. One primary action per screen, reachable with a thumb.
7. Arabic is a first-class language. Every screen is designed for right-to-left as well as
   left-to-right.

Material 3 Expressive is the base. Dynamic colour is off: severity, accents and roles use fixed
hues. The theme is System, Light or Dark (default System).

### DS 3.1 Colour roles

| Role | Light | Dark | Source |
|---|---|---|---|
| `primary` | `#2C6B66` | `#7ED3C9` | original |
| `onPrimary` | `#FFFFFF` | `#003733` | light added, dark original |
| `primaryContainer` | `#BDEBE5` | `#1C4D49` | original |
| `onPrimaryContainer` | `#00201E` | `#BDEBE5` | original |
| `secondary` | `#8C5A45` | `#E5B8A3` | original |
| `onSecondary` | `#FFFFFF` | `#492818` | added |
| `secondaryContainer` | `#F2DDD2` | `#4A2F22` | original |
| `onSecondaryContainer` | `#3A1F12` | `#F2DDD2` | original |
| `tertiary` | `#655A9E` | `#CCBEFF` | original |
| `onTertiary` | `#FFFFFF` | `#322666` | added |
| `tertiaryContainer` | `#E6DEFF` | `#3E3375` | original |
| `onTertiaryContainer` | `#1F1745` | `#E6DEFF` | original |
| `error` | `#BA1A1A` | `#FFB4AB` | added |
| `onError` | `#FFFFFF` | `#690005` | added |
| `errorContainer` | `#FFDAD6` | `#93000A` | added |
| `onErrorContainer` | `#410002` | `#FFDAD6` | added |
| `background` | `#F8F5EE` | `#14130F` | original |
| `onBackground` | `#1D1B16` | `#E9E3D7` | original |
| `surface` | `#F8F5EE` | `#14130F` | original |
| `onSurface` | `#1D1B16` | `#E9E3D7` | original |
| `surfaceVariant` | `#E9E2D2` | `#4A473B` | added |
| `onSurfaceVariant` | `#5E5A4E` | `#C9C3B4` | original |
| `surfaceDim` | `#DCD7CE` | `#14130F` | light added, dark original |
| `surfaceBright` | `#F8F5EE` | `#3B3933` | light original, dark added |
| `surfaceContainerLowest` | `#FFFFFF` | `#0F0E09` | added |
| `surfaceContainerLow` | `#F6F0E7` | `#1A1814` | light added, dark original |
| `surfaceContainer` | `#EFEAE0` | `#201E19` | original |
| `surfaceContainerHigh` | `#EAE5DC` | `#2A2823` | light added, dark original |
| `surfaceContainerHighest` | `#E4DFD6` | `#34322C` | added |
| `outline` | `#7B7769` | `#969082` | added |
| `outlineVariant` | `#D6CFBF` | `#3A3730` | original |
| `inverseSurface` | `#32302A` | `#E9E3D7` | light added, dark original |
| `inverseOnSurface` | `#F6F0E7` | `#32302A` | added |
| `inversePrimary` | `#7ED3C9` | `#2C6B66` | added |
| `scrim` | `#000000` | `#000000` | added |
| `surfaceTint` | `#2C6B66` | `#7ED3C9` | added |

Fixed roles (same in both themes):

| Role | Value |
|---|---|
| `primaryFixed` | `#A8F0E8` |
| `primaryFixedDim` | `#8CD3CC` |
| `onPrimaryFixed` | `#00201E` |
| `onPrimaryFixedVariant` | `#00504B` |
| `secondaryFixed` | `#FFDBCC` |
| `secondaryFixedDim` | `#F1BBA3` |
| `onSecondaryFixed` | `#301306` |
| `onSecondaryFixedVariant` | `#633D2C` |
| `tertiaryFixed` | `#E6DEFF` |
| `tertiaryFixedDim` | `#CABEFF` |
| `onTertiaryFixed` | `#1C0D50` |
| `onTertiaryFixedVariant` | `#483D7E` |

### DS 3.2 Which surface goes where

| Element | Role |
|---|---|
| Screen background | `surface` |
| Card (bento tile) | `surfaceContainer` |
| Chip or control sitting on a card | `surface` |
| Unselected control sitting on the screen | `surfaceContainer` |
| Bottom sheet, dialog, side pane | `surfaceContainerLow` |
| Unselected control inside a sheet | `surfaceContainerHigh` |
| Floating navigation bar and rail | `surfaceContainerHighest` |
| Selected control, active navigation item | `primaryContainer` with `onPrimaryContainer` |
| Divider, ring track, sheet handle | `outlineVariant` |
| Input border, unchecked box | `outline` |
| Scrim behind sheets | `scrim` at 35% in light, 55% in dark |

### DS 3.3 What each key colour means

| Colour | Use it for | Never for |
|---|---|---|
| Primary (teal) | The main action, completion (rings, done dots), selection, sleep quality | Severity |
| Secondary (clay) | Caution: suspects, "worse than usual", experiments in progress | Errors, destructive actions |
| Tertiary (violet) | Coach and anything written by the model | Any non-AI feature |
| Error (red, added) | Destructive confirmation, failed actions, the static "seek care" card | Severity values |

### DS 3.4 Severity, 0 to 10

Each value has its own colour; shape comes from the band (five shapes, two values each).

| Value | Band | Shape | Light fill | Light text | Dark fill | Dark text | Source |
|---|---|---|---|---|---|---|---|
| 0 | 0 | Circle with stroke | `#E4DDCC` | `#1D1B16` | `#2B2822` | `#E9E3D7` | original |
| 1 | 1 | Circle | `#F3D9A6` | `#1D1B16` | `#5A4A2A` | `#E9E3D7` | original |
| 2 | 1 | Circle | `#F0C685` | `#1D1B16` | `#735A2E` | `#E9E3D7` | added |
| 3 | 2 | Star, ratio 0.87 | `#EDB267` | `#1D1B16` | `#8F6A33` | `#E9E3D7` | original |
| 4 | 2 | Star, ratio 0.87 | `#E59855` | `#1D1B16` | `#AB7A3C` | `#14130F` | added |
| 5 | 3 | Star, ratio 0.73 | `#DB7F4B` | `#1D1B16` | `#C98A47` | `#14130F` | original |
| 6 | 3 | Star, ratio 0.73 | `#CB683C` | `#1D1B16` | `#DB9454` | `#14130F` | added |
| 7 | 4 | Star, ratio 0.60 | `#B9512F` | `#FFFFFF` | `#EE9E63` | `#14130F` | original |
| 8 | 4 | Star, ratio 0.60 | `#9B3D25` | `#FFFFFF` | `#F7AA77` | `#14130F` | added |
| 9 | 5 | Star, ratio 0.47 | `#7E2A1B` | `#FFFFFF` | `#FFB68A` | `#14130F` | original |
| 10 | 5 | Star, ratio 0.47 | `#5C1E15` | `#FFFFFF` | `#FFD4BB` | `#14130F` | added |

- Band from value: 0 is band 0; otherwise (value + 1) / 2, rounded down.
- Shape geometry: one 8-point rounded star family. Inner-to-outer radius ratio 1.00 (circle),
  0.87, 0.73, 0.60, 0.47; corner rounding about 13% of the outer radius. The shape is drawn in
  code so it can morph; draw it accurately, but it is not delivered as an icon.
- Stroke: a severity shape or heatmap cell whose fill has under 3:1 contrast with its parent gets
  a 1.5dp stroke in `severity.stroke` (light `#90682C`, dark `#C98A47`): values 0 to 5 in light
  and 0 to 2 in dark, on a card.
- Text on a severity fill uses that value's text colour and is large (24sp or more, or 18.66sp
  bold). Small text never sits on a severity fill.
- The value is always shown as a number with the shape.
- No data is not value 0. A gap is an empty cell with a dashed `outlineVariant` border, or a break
  in a line chart.

### DS 3.5 Sleep quality, 1 to 5

Higher is better, so it never uses the star shapes or the warm ramp. The glyph is a moon that fills
as quality rises, in the primary hue.

| Quality | Word | Glyph | Light | Dark | Source |
|---|---|---|---|---|---|
| 1 | Very poor | Thin crescent | `#C5DCD8` | `#3A4F4D` | added |
| 2 | Poor | Crescent | `#98BDB9` | `#4C6F6B` | added |
| 3 | Fair | Half | `#6E9F9A` | `#5C8F8A` | added |
| 4 | Good | Gibbous | `#4A837E` | `#6CB2AB` | added |
| 5 | Great | Full | `#2C6B66` | `#7ED3C9` | original primary |

- The unlit part of the moon is `surface`, with a 1.5dp outline in `primary`.
- The word and the number accompany the glyph; the glyph is never the only signal.
- Moons do not mirror in right-to-left layouts.

### DS 3.6 Illness accents

| Name | Light | Light container | On light container | Dark | Dark container | On dark container |
|---|---|---|---|---|---|---|
| Terracotta | `#B4583E` | `#FFDBD1` | `#44180C` | `#F0A08A` | `#653527` | `#FFDBD1` |
| Olive | `#6B7D2A` | `#E0E6BF` | `#202900` | `#C9D56F` | `#3C4618` | `#E0E6BF` |
| Violet | `#7A5BB0` | `#EBDDFB` | `#2D1D47` | `#C2A6F2` | `#4A3B63` | `#EBDDFB` |
| Blue | `#3F6FB5` | `#D7E3FC` | `#09264A` | `#8FB5F0` | `#2D4365` | `#D7E3FC` |
| Rose | `#B8527A` | `#FFD9E3` | `#421728` | `#F0A3C0` | `#623444` | `#FFD9E3` |
| Mustard | `#9C7312` | `#F8DFB6` | `#332300` | `#E3C25C` | `#553E0A` | `#F8DFB6` |
| Sea green | `#3E8068` | `#CBE9DA` | `#002C1F` | `#8ED3B5` | `#154B39` | `#CBE9DA` |

### DS 3.7 Contrast summary

Contrast is proven by a test over the theme tokens in both themes: every pair that DS 3.2 to DS 3.7 name passes (text 4.5:1 or better, large text and meaningful graphics 3:1 or better). Two pairs that no section names fail and must not be used without a check: `secondary` as text on `surfaceContainerHighest` in light, and `outline` on `surfaceVariant` in dark.

| Check | Result |
|---|---|
| `onSurface` on every surface tier | 12.9:1 or better in light, 10.0:1 or better in dark |
| `onSurfaceVariant` on every surface tier | 5.1:1 or better in light, 7.2:1 or better in dark |
| Key colours as text on `surface` | 5.2:1 or better in light, 10.3:1 or better in dark |
| On-colours on their key colour and container | 5.7:1 or better in light, 7.2:1 or better in dark |
| Added `outline` on every surface tier | 3.3:1 or better in light, 4.0:1 or better in dark |
| Large number on its severity fill, all 11 values | 4.5:1 or better in light, 3.8:1 or better in dark |
| Severity and sleep strokes on cards and sheets | 4.1:1 or better |
| Accents on surface, cards and sheets | 3.4:1 or better in light, 7.9:1 or better in dark |
| Accent container text | 11.7:1 or better in light, 7.7:1 or better in dark |

- Accents are for graphics: shapes, sparklines, headers. Never set body text in an accent; use the
  container pair for labelled chips.
- Terracotta and Mustard sit close to the severity ramp, Violet to the Coach colour and Sea green
  to primary, so an accent never appears without the illness name beside it and never signals a
  state on its own.

### DS 4.1 Typography (Latin)

Bricolage Grotesque 700 for numbers and titles, Inter 400, 500 and 600 for everything else. Use
tabular figures for numbers that update or sit in a column. All sizes are sp and must hold at 200%
font scale: text wraps or the layout reflows; nothing is clipped.

| Role | Family | Weight | Size / line (sp) | Used for |
|---|---|---|---|---|
| `displayLarge` | Bricolage Grotesque | 700 | 56 / 60 | Current status number on Illness detail |
| `displayMedium` | Bricolage Grotesque | 700 | 44 / 48 | Value on an illness pulse card |
| `displaySmall` | Bricolage Grotesque | 700 | 40 / 44 | Value inside the check-in shape |
| `headlineLarge` | Bricolage Grotesque | 700 | 32 / 36 | Large section titles |
| `headlineMedium` | Bricolage Grotesque | 700 | 28 / 32 | Ring value |
| `headlineSmall` | Bricolage Grotesque | 700 | 24 / 28 | Screen title, sleep duration |
| `titleLarge` | Bricolage Grotesque | 700 | 22 / 28 | Card value (Suspect, stat tiles) |
| `titleMedium` | Inter | 600 | 16 / 24 | Metric name, row title |
| `titleSmall` | Inter | 600 | 14 / 20 | Small titles |
| `bodyLarge` | Inter | 400 | 16 / 24 | Long text (Coach, notes) |
| `bodyMedium` | Inter | 400 | 14 / 20 | Default body |
| `bodySmall` | Inter | 400 | 12 / 16 | Captions, card labels |
| `labelLarge` | Inter | 600 | 14 / 20 | Buttons, active navigation label |
| `labelMedium` | Inter | 500 | 12 / 16 | Chips, tabs, rail labels |
| `labelSmall` | Inter | 500 | 11 / 16 | Dense annotations only |

### DS 4.2 Typography (Arabic)

The Arabic locale swaps both families. Proposed pairing, to judge by eye with real Arabic text:

| Replaces | Arabic family | Weights | Why |
|---|---|---|---|
| Bricolage Grotesque | Alexandria | 700 | Variable from Thin to Black, sturdy at display sizes, includes Arabic-Indic digits |
| Inter | IBM Plex Sans Arabic | 400, 500, 600 | Neutral text face with matching weights; static files from 100 to 700 |

- Same roles and sizes, line height about 20% taller, no letter spacing.
- Minimum 12sp; `labelSmall` is not used in Arabic.
- No all caps, italics or letter spacing as the only emphasis; use weight.
- Numbers, dates and durations follow the locale. Arabic-Indic or Western digits is undecided.
- Mixed-direction strings (a Latin medicine name in Arabic text, times, units) keep punctuation and
  numbers in place.

### DS 5.1 Corners

| Token | Radius (dp) | Used for |
|---|---|---|
| `small` | 8 | Heatmap cells |
| `medium` | 12 | Menus, tooltips |
| `large` | 16 | Swatches, small tiles |
| `largeIncreased` | 20 | Quick-log FAB |
| `extraLarge` | 28 | Cards |
| `extraLargeIncreased` | 32 | Bottom sheet top corners, dialogs |
| `full` | 50% | Buttons, chips, navigation pill, avatars |

On an illness pulse card the severity shape is filled with the illness accent; in the check-in and
in heatmaps it is filled with the severity colour. Whether illnesses and people also get a fixed
identity shape is undecided (ask, do not invent).

### DS 6 Spacing, size and elevation

- Grid: 4dp. Spacing tokens: 4, 8, 12, 16, 20, 24, 32, 48.
- Screen margin: 16 (compact), 24 (medium), 32 (expanded and larger).
- Gap between cards: 8 (compact), 12 (medium), 16 (expanded and larger). Card padding: 16.
- Minimum touch target: 48 x 48dp, including chips and icon buttons that look smaller.

| Component | Visual size (dp) |
|---|---|
| Button | 48 high; 56 high for the sheet's primary and secondary actions |
| Chip | 32 high |
| Icon button, avatar | 48 |
| Severity button | 56 |
| Quick-log FAB | 64 |
| Floating navigation pill | 64 high |
| Bottom-sheet drag handle | 36 x 4 |

- Elevation is tonal. Content has no shadows. Only the floating navigation, the quick-log button
  and menus cast a shadow (Material level 3).
- A container that holds text never has a fixed height: its height is content plus padding, with
  a minimum height where a touch target needs one. Fixed sizes are only for icons, images,
  avatars, dividers and indicators.

### DS 7 Motion and haptics

- Use the Expressive motion scheme (spring-based) for spatial movement and the standard scheme for
  colour and opacity.
- Signature moments: the severity shape morphs when the band changes and its colour steps on
  every value; the FAB morphs into the check-in sheet; saving plays one confirm morph.
- Reduced motion: no morphs, no spatial springs; cross-fade only. Flare mode also reduces motion.
- Loading (owner, 2026-11-29, "Expressive + pulse"): the indeterminate progress indicator is
  Material's Expressive loading indicator, a shape morph, with full motion. With reduced motion it
  is a still `primary` circle whose opacity pulses (from 35% to full and back, 900 ms each way), so
  nothing moves in space.
- Haptics (phones only): a light tick on each severity value, a confirm on save.
- Design briefs: a brief for a screen asks for motion where it improves the screen and suits it,
  without overdoing it. Every animation still needs its reduced-motion form.

### DS 8 Icons and drawables

- Outline icons on a 24 x 24 grid, 2px stroke, round caps and joins, no fill. An active
  navigation item may use a filled variant named `ic_<name>_filled`.
- Every icon is a named component whose name is its file name, used by reference on every screen.
  No icon is drawn inline, pasted as an image, or taken from an icon font, an icon library or
  emoji.
- Screens show icons in `onSurfaceVariant`, `onSurface` or an on-container colour only.

Rules every SVG must meet (they come from the Android vector drawable format):

| Rule | Requirement |
|---|---|
| File | One icon per file, `ic_<name>.svg`, lowercase snake case, no spaces |
| Canvas | `viewBox="0 0 24 24"`, width and height 24, artwork inside the central 20 x 20 |
| Colour | One colour, `#000000`; icons are tinted in code. No `currentColor` |
| Styling | Presentation attributes only (`fill`, `stroke`, `stroke-width`, `stroke-linecap`, `stroke-linejoin`). No `<style>` blocks, classes or inline `style=` |
| Elements | `path` preferred; basic shapes are acceptable. Transforms flattened before export |
| Text | None. Convert any lettering to outlines |
| Not allowed | Raster images, gradients, patterns, masks, clip paths, filters, blur, shadows, dashed strokes, blend modes, group opacity, `<use>` and symbols, scripts, animation |
| Numbers | Plain px units, at most two decimals, no percentages |
| Fill rule | Non-zero by default; set even-odd explicitly on the path that needs it |

Each icon is delivered twice: the SVG master, and an Android vector drawable XML converted from it: root `<vector>` with `android:width="24dp"`, `android:height="24dp"`, viewport 24 x 24; the same paths as the SVG (identical `pathData`, stroke width, caps and joins, same order, none redrawn by hand); literal values only, colour `#FF000000`, no `@color`, `@dimen`, `?attr` or other reference; no `android:autoMirrored` (the app mirrors in code), no `android:tint`, no `<group>` transforms and no `<clip-path>`.

Illustrations and multi-colour drawables follow the same rules with flat fills from the token
tables. They cannot be tinted, so each ships as a light and a dark file, `<name>_light` and
`<name>_dark`.

Directional icons mirror in right-to-left; the table says which. Clocks, moons, check marks,
media-style controls, severity shapes and the logo never mirror.

Starter inventory. It is owned by the separate icon brief, which runs first; every other brief reuses these icons and never redraws them.

| Name | Used for | Mirrors in RTL |
|---|---|---|
| `ic_today` | Today destination | no |
| `ic_illnesses` | Illnesses destination | no |
| `ic_insights` | Insights destination | no |
| `ic_coach` | Coach destination | yes |
| `ic_add` | Quick log, add meal | no |
| `ic_settings` | Settings | no |
| `ic_check` | Mark taken, done | no |
| `ic_close` | Dismiss | no |
| `ic_back` | Back | yes |
| `ic_forward` | Next, disclosure | yes |
| `ic_more` | Overflow menu | no |
| `ic_edit` | Edit entry | no |
| `ic_delete` | Delete | no |
| `ic_calendar` | Go to date | no |
| `ic_date_range` | Custom range | no |
| `ic_person` | Person | no |
| `ic_people` | Switcher, household | no |
| `ic_meal` | Meals | no |
| `ic_drink` | Drinks | no |
| `ic_sleep` | Sleep | no |
| `ic_medication` | Treatments | no |
| `ic_flare` | Flare mode | no |
| `ic_stress` | Stress tracker | no |
| `ic_exercise` | Exercise tracker | yes |
| `ic_caffeine` | Caffeine tracker | no |
| `ic_alcohol` | Alcohol tracker | no |
| `ic_water` | Water tracker | no |
| `ic_note` | Note | no |
| `ic_reminder` | Reminders | no |
| `ic_lock` | App lock | no |
| `ic_export` | Export, share | no |
| `ic_archive` | Archive illness | no |
| `ic_camera` | Photo | no |
| `ic_filter` | Overlays, filters | no |
| `ic_info` | Information | no |
| `ic_warning` | Seek-care card; screen error state (proposed in C19, pending the owner's approval of the icon designs) | no |
| `ic_retry` | Try again, in the screen error and offline states (proposed in C19, pending the owner's approval of the icon designs) | no |
| `ic_offline` | No connection, in the offline state (proposed in C19, pending the owner's approval of the icon designs) | no |

### DS 9 Navigation shell

P1 destinations: Today, Illnesses, Insights. Coach arrives later. Quick log is an action on a
floating button, not a destination. Settings and the person switcher open from the Today top bar.

Phone (compact width): a floating pill with a separate quick-log button (FAB) beside it, anchored
bottom-centre.

| Part | Spec |
|---|---|
| Pill | 64dp high, `full` corners, `surfaceContainerHighest`, level 3 shadow, 8dp inner padding, 4dp between items |
| Inactive item | 48 x 48dp, icon only, `onSurfaceVariant` (the Coach icon uses `tertiary`) |
| Active item | 48dp-high pill with icon and label in `labelLarge`; `primaryContainer` / `onPrimaryContainer`; Coach uses `tertiaryContainer` / `onTertiaryContainer` |
| FAB | 64 x 64dp, `largeIncreased` corners, `primary` / `onPrimary`, 8dp from the pill on the trailing side |
| Position | 12dp above the system navigation inset, at least 16dp from each side edge |
| Content inset | Scrolling content gets bottom padding equal to the pill height plus offsets, so the last item is never covered |

- The pill is a tab list; each item is a tab with a selected state and a label, even when the label
  is not drawn. At 200% font the pill falls back to icon-only with the active pill still drawn.
- In right-to-left the item order reverses and the FAB moves to the left side.

Larger windows:

| Window width | Navigation | Quick log |
|---|---|---|
| Compact, under 600dp | Floating pill, bottom-centre | FAB beside the pill |
| Medium, 600 to 839dp | Floating vertical rail on the leading edge, icons with labels beneath | FAB at the top of the rail |
| Expanded, 840 to 1199dp | Same floating rail | FAB at the top of the rail |
| Large, 1200dp and up | Docked rail with labels beside icons | Extended FAB at the top of the rail |

### DS 10 Adaptive layout

Layout follows the window size class, never the device type.

| Screen | Compact | Medium | Expanded and larger |
|---|---|---|---|
| Today | Bento, 2 columns | Bento, 4 columns | Bento, 6 columns, max content width 1200dp |
| Illnesses and Illness detail | One pane, push to detail | One pane | List and detail side by side |
| Insights | One pane | One pane | List and chart side by side |
| Check-in | Modal bottom sheet | Centred dialog, max width 560dp | Supporting pane beside the current screen |
| Date range picker | Full-screen modal | Dialog | Dialog |
| Coach | One pane | One pane | Thread list and conversation |
| Settings | One pane | One pane | List and detail |

- Foldables: never place a control across the hinge; with two panes, split at the hinge.
- Desktop adds hover and focus states on every control, visible focus rings, keyboard shortcuts for
  the destinations and quick log, scroll bars, and a minimum window of 400 x 600dp.
- Bento tiles keep their aspect and reflow; they never stretch into wide strips.

### DS 11 Components

| Component | Notes |
|---|---|
| Bento card | `surfaceContainer`, `extraLarge` corners, 16dp padding, answers one question, no shadow |
| Today ring | Track `outlineVariant`, progress `primary`, round caps, value in `headlineMedium` |
| Illness pulse card | Label, current severity shape in the illness accent, value in `displayMedium`, 7-day sparkline in accent |
| Sparkline and charts | 2.5dp stroke, round joins; gaps break the line; baseline is dashed `outlineVariant`; every chart has a text summary |
| Heatmap cell | `small` corners, severity fill by value, stroke rule from DS 3.4, dashed empty cell for no data |
| Chip | 32dp high, `full` corners; selected uses `primaryContainer`; status dot plus label, never dot alone |
| Severity input, 0 to 10 | Large shape with the number, and five 56dp shape buttons. First tap on a button sets the band's lower value (1, 3, 5, 7, 9); a second tap sets the upper (2, 4, 6, 8, 10). A "None" chip sets 0. Minus and plus steppers on the large shape reach any value. Selected button has a 3dp `primary` ring |
| Sleep quality input, 1 to 5 | Five 56dp moon buttons from DS 3.5, with the word under the selected one |
| Range selector | Chips: 7, 30, 90, All, Custom. Custom opens the date range picker; the chosen range then shows in the chip (for example "1 Sep to 23 Nov") |
| Date range picker | Material date range picker bounded by the first entry and today; selected days `primaryContainer`, endpoints `primary`; week start and month names from the locale |
| Go-to-date | A calendar action on Today and on the Timeline that opens a single-date picker and shows that day's entries |
| Segmented tabs | Connected button group; selected `primaryContainer` |
| Buttons | Filled `primary` for the one main action; tonal `surfaceContainer` tier for the rest; `secondaryContainer` for "Test" on a suspect |
| Confidence bar | Three segments, filled in `secondary`, with the word (Low, Medium, High) beside it |
| Bottom sheet | `surfaceContainerLow`, `extraLargeIncreased` top corners, drag handle `outlineVariant` |
| Coach surfaces | `tertiaryContainer` bubbles and chips; "data used" chips outlined; a "generated" label on model text |
| Seek-care card | `errorContainer` / `onErrorContainer`, static text, never styled as Coach output |
| Empty state | One shape and one action; no guilt copy |
| Progress indicator | Indeterminate, 48dp, `primary`; Expressive loading indicator, or the opacity pulse with reduced motion (DS 7) |

Every screen defines loading, empty, error and content states. "Offline" applies only to features
that fetch from the network, and no P1 feature does.

### DS 12 Accessibility and right-to-left

- Text contrast 4.5:1, large text and meaningful graphics 3:1; every pair DS 3.2 to DS 3.7 name is
  verified by the contrast test (see DS 3.7). Any new colour pair is a deviation that needs its
  contrast stated.
- Never colour alone: severity has shape and number, sleep has a glyph and a word, selection has a
  ring or pill, status dots have labels.
- 48dp touch targets; every icon-only control has a spoken label; every chart has a one-line text
  summary.
- 200% font scale and the largest display size work on every screen.
- Right-to-left: layouts use start and end, never left and right. Rows, the navigation pill, tabs,
  chips and the rail reverse; the FAB sits on the trailing side. The severity and sleep button
  rows run from the leading edge, so the lowest value is on the right in Arabic. Text aligns to the
  start; numbers inside Arabic text keep their own direction.
- Whether time-series charts and sparklines run right-to-left in Arabic is undecided: design both
  and keep axis labels unambiguous.
