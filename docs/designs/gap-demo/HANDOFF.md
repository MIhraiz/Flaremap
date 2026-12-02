# Flaremap developer gap demo: hand-off (brief 18 of 18, optional)

Date: 2026-11-30. Frames are on the "18 Gap demo" page of the design canvas and, as static HTML,
in `frames/`. This is a temporary developer screen, not a product screen.

## 0. Summary

- The brief's only question is whether a designed version is wanted at all. I drew a plain one so
  the choice can be made by looking at it. If it is not wanted, skip this folder: the screen can be
  built from the foundation components without it.
- One column, foundation components only, no new icons.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `gapdemo-phone-light`, `-dark` | `gapdemo-fresh`, `-sketch` (stopped after case 1), `-sketch-each` (each case on its own), `-candidate`, `-failfast`; light also has `gapdemo-candidate-light-desktop` |

## 2. Screen

| Part | Spec |
|---|---|
| Top bar | `ic_back`, "Gap demo" |
| Switches | "Candidate" (off runs the sketch; the line under it says so) and "Fail fast", each a 56dp row with the switch at the end |
| Case | A `surfaceContainer` card, 28dp corners: a tonal button "1. Processor throws" and so on, then a status line in `bodyMedium` and a counter in `titleMedium` with tabular figures |
| Case 4 | A second tonal button, "Leave", with `ic_back` |
| Store stopped | The case 1 card turns `errorContainer` with the line in `onErrorContainer`; the other five buttons are disabled and read "No response: the store is stopped" |
| Fail fast | Case 2 reads "Stopped on purpose: fail fast is on" in `error` |
| Desktop | The same column, centred, 560dp wide |

Status lines used:

| Case | Sketch | Candidate |
|---|---|---|
| 1 Processor throws | "Store stopped: IllegalStateException" | "Failure reported · still working" |
| 2 Reducer throws | "Stopped updating after the throw" | "Kept the old state · failure reported · counted 2" |
| 3 Save form | "Saved a stale value: "draft 1"" | "Saved the current value: "draft 2"" |
| 4 Save then leave | "Left before the write finished" | "Write finished after leaving" |
| 5 Same twice | "2 subscriptions · final value wrong (3)" | "1 subscription · final value right (2)" |
| 6 Undo offer | "Undo offer never arrived · tick 0" | "Undo offer held until acknowledged · tick 1" |

## 3. Questions and proposals

1. **Is a designed version wanted?** Proposed: no further design work. Use this layout as it is.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Mode switch | One switch named "Candidate" | A switch has two states; "Sketch or Candidate" as a label would not say which is on |
| 2 | Progress indicator | Not drawn | The cases finish at once in the frames; show the standard indicator while a case runs |
| 3 | Frame height | 940dp | All six cases fit one frame without scrolling |

## 5. Spoken labels

Buttons read their label and number; each result area is a live region that reads its status line
and counter when they change.

## 6. Not verified

- The artboards were published without being opened or rendered.
- The status wording is mine; the real lines depend on what the demo code reports.
