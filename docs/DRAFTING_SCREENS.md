# Drafting screens

How to draw a screen for the owner's approval before it is coded (UI-13). A draft is one HTML file that
opens with a double-click. The owner decided on 2026-12-19 that screen drafts follow this guide from then
on. The onboarding drafts of that day came before it and stay as they are.

This guide says how to draft. `DESIGN_SYSTEM.md` (DS below) says how things look and `standards.md` holds
the rules; both win over this guide. What cites S960 is an integrator's choice, logged in
`DECISIONS-TO-REVIEW.md` for the owner to review, unless it names the owner.

## 1. Before drawing

Read, in this order:

1. The feature in `SPEC.md`, and the owner's answers in `DECISIONS-TO-REVIEW.md`, `adr/` and `plans/`.
2. DS, all of it for a first draft. Sections 3 to 6.1, 10, 11 and 12 are needed every time.
3. The area's folder in `designs/`: `HANDOFF.md` is what was drawn; the owner's decisions on it are in
   `REVIEW.md`, or where the folder's `README.md` points. The decisions win over the hand-off. Open items
   are in `designs/FOLLOW-UPS.md`.
4. The built screens and components next to the new one, so that it matches them.

Approved means one of these, and nothing else:

- an answer of the owner, recorded with its date;
- a value or component in DS, unless it is marked open or pending;
- a delivered frame the owner has approved, read together with the decisions on it.

An "integrator's choice, for the owner to review" may be drawn, but it is labelled as that. An earlier
draft without an answer approves nothing.

**Ask when something is missing.** A missing token, state, behaviour or wording that readers see is a
question with options and a recommendation, asked before drawing (PROC-01). If the rest can be drawn
meanwhile, draw it and mark the gap. Read every token from DS at the time of drawing; never copy values from
an older draft or a brief, and never invent one.

## 2. The file

- One self-contained HTML file: styles, icons and fonts inside it, no network request of any kind, no server
  and no build step. It works offline.
- Fonts are the app's own, from `core/designsystem/src/commonMain/composeResources/font/`, embedded and cut
  down to the characters used. Icons are the app's drawables as inline SVG (DS 8).
- Invented sample data only: never real names, health data or secrets (PROC-07).
- Saved as `docs/designs/<area>-drafts/<area>-drafts.html` (S960). A revision replaces the file;
  git keeps the old one.
- The top of the page gives the title, the date, the revision, what is asked of the owner, and links to the
  screens. Then one section per screen, in the order the user meets them.
- Every frame has a visible caption with its size, theme and state, and an id named
  `<screen>-<state>-<theme>-<phone|desktop>[-rtl|-200]`, so that feedback can point at it.
- The frames are drawings. Say so on the page, and describe motion in one line with its reduced-motion form
  (DS 7).

## 3. Frames

| Frame | Size | Density | Values from |
|---|---|---|---|
| Phone | 360 x 800 | Default | DS 4, 6 |
| Desktop | 1280 x 800 | Compact | DS 6.1 |

Which frames are required (S960; the first four rows are the set the follow-ups brief of 2026-12-12
asked for, whose results the owner approved on 2026-12-13):

| What is drawn | Phone | Desktop |
|---|---|---|
| The screen's main state | Light and dark | Light and dark |
| The main state in Arabic, right to left | Light | Light |
| The main state at 200% text | Light | Light |
| Each other state | Light and dark | Light |
| Keyboard open, on a screen with a text field | Light | Not needed |

- Draw the desktop frame from the window size class (DS 9.3 and 10): its own navigation, panes or dialog.
  It is never the phone frame made wider.
- Phone and desktop frames always. Tablet frames only when DS does not already settle how the screen looks at
  that width (owner, 2026-12-19; S960).
- Arabic uses its own fonts, line heights and text rules (DS 4.2, 12). New Arabic text is labelled "draft
  translation"; words the app already has are taken from its `Arabic*Strings` files.
- 200% means every text size and line height doubled, and everything else unchanged. Zooming the frame shows
  nothing. The content reflows, scrolls or falls to one column; it is never cut.
- A desktop frame may be shown smaller to fit the page, if one click shows it at full size.

## 4. Layout

Lessons from the onboarding drafts (2026-12-19):

| Lesson | Status |
|---|---|
| Full-width elements (progress marks, fields, rows, the main button of a step) share the same two edges. On a phone that is the screen inside its margins; on desktop, the content column, never the window | Owner |
| A choice stands above the text or field that depends on it, so nothing above the user's finger changes | Owner |
| A control with a fixed size, such as the time boxes, is centred in the column, not stretched | Integrator's choice after the owner's remark (S960) |
| In a flow of steps, Back and the main button stay in the same place on every step. A step without Back keeps its empty row, and an extra action such as "Skip" goes where it does not move the main button. If the column has a fixed height for this, its content scrolls at 200% text (UI-15) | Integrator's choice (S960) |

Always: one main action per screen (UI-10), start and end instead of left and right (UI-05), spacing tokens
only (UI-01), and no fixed height around text (UI-15).

## 5. Components

- Only Material 3 components, customised as DS 11 says (UI-17). Nothing Material 3 provides is drawn as
  something new.
- List each screen's components by their Compose names: the project's and the Material 3 one it wraps, for
  example "`AppSegmentedTabs` (`SingleChoiceSegmentedButtonRow`)". If the project has none yet, name the
  Material 3 component and mark it new.
- If no Material 3 component fits, stop and ask; do not draw a replacement.

Beside each screen, sort everything in it under three labels:

| Label | Meaning |
|---|---|
| Approved | Already decided (section 1), with its source: a DS section, a `REVIEW.md` item or a decision id |
| New | Needed by a decided behaviour, but never drawn before |
| Proposal | The drafter's own idea, with its reason and the approved alternative |

## 6. States

Draw each state the screen can reach. List the ones it cannot reach, with the reason.

| State | What to show |
|---|---|
| Content | Realistic sample data, not the neatest case |
| Empty | One picture, one line and one action, no guilt wording (DS 11, UI-14) |
| Loading | The shared progress indicator, shown only after a short delay (UI-06) |
| Error | One frame per failure the user can see, each with its own message and an action that fits it (UI-16). A generic message is only for an unknown failure |
| Failed save | The typed input is still there (UI-12) |
| Offline | Only on a screen that fetches (DS 11) |
| Long text | The longest real label, a long name the user typed, and the Arabic text; it wraps |
| Keyboard open | A plain block where the keyboard is; the focused field stays visible and the main action reachable |

Add the states the controls bring: nothing chosen yet, the main button off, and on desktop hover and
keyboard focus for a component that is new.

## 7. Check it before showing it

Render the file and look at every frame at full size, one at a time. Reading the HTML is not a check.

- [ ] The file opens by double-click with the network off, and no address in it loads anything.
- [ ] Every frame that sections 3 and 6 require is there, with its caption.
- [ ] Every colour, text style, corner, spacing and size is found in DS.
- [ ] Contrast is measured for each pair of colours, in light and dark (A11Y-02; DS 3.7 lists the proven pairs).
- [ ] Every touch target meets its density's minimum, with small controls padded to it (A11Y-01).
- [ ] Nothing is clipped, overlapped or cut off, above all at 200%, in Arabic and with the keyboard open.
- [ ] Right to left mirrors the layout and the directional icons, but not what DS 12 excludes.
- [ ] Nothing is said by colour alone (A11Y-04), and every icon-only control has its spoken label listed.
- [ ] Full-width elements line up, and in a flow the fixed parts do not move from step to step.
- [ ] The text follows UI-14.

Fix what fails and render again. What could not be checked is named in the hand-over.

## 8. Hand-over

Give the owner the path of the file and, in this order:

1. Recommendations: what to approve, and each proposal with its reason.
2. Open questions, each with its options, the recommended one first.
3. What changed since the last revision, by frame.
4. Deviations from DS or from an approved frame, with the reason for each.
5. What was not checked.

Then wait. No code is written for the screen until the owner approves the draft (UI-13). Silence is not
approval, and a proposal is never written as if it were decided. The owner's answers are recorded, the draft
is updated to match them, and the approved file stays as the reference the screen is built against.
