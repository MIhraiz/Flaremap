# Start error: review of the draft

Draft: `start-error-draft.html` (revision 3, 2026-12-22). **Approved by the owner on 2026-12-22.** The approved file is
the reference the screen is built against. What the page marks "integrator's choice, for the owner to review" is the
integrator's reading of an answer, below.

## Owner's decisions, 2026-12-21

1. "Try again" is the filled button.
2. The report holds the technical facts and the error message, masked. The owner was told a name in a file path can
   get through and chose it anyway. Proposal for the builder, not decided: mask file paths too, as `<path>`.
3. "Start fresh" suggests saving a copy; it does not require it.
4. The device unlock is asked before "Save a copy" and before "Delete everything" whenever the device has a screen lock.
   The report never asks.
5. When a read succeeds, any dialog closes and the app opens; a copy or delete already running finishes first.
6. Results show in a status card on the screen (the screen has no toasts, S1004 and S1005).
7. The confirmation is a dialog with a tick box.
8. The report is an email to mohammad.a.ihraiz@gmail.com, here and in Settings, replacing the GitHub issue of ADR 0008
   and the plan.
9. All the actions show at once (changed per cause by answer 11).
10. The causes are told apart: each gets its own message and advice; for data from a newer app version "Start fresh" is
    replaced by "Update the app".

## Owner's decisions, 2026-12-22

11. Buttons per cause, as drawn: "Start fresh" only for a damaged file and a cause not known; "Try again" is left out
    for a damaged file and for a newer version, where it cannot help.
12. "Update the app" is a placeholder for now. His words: "make it a placeholder for now and it shows a toast that it
    is a TODO and add a TODO so we know about it". The button is on every platform, iOS included.
    **Integrator's reading, for the owner to review:** this screen has no toasts and the owner chose the status card
    for results, so the message "Updating from here isn't built yet." shows in the status card (drawn).
13. **Integrator's choice, for the owner to review:** "no free space" and "in use" are shown when the app is sure of
    the cause, and the general message otherwise. It follows from "tell the causes apart" (answer 10).
14. "Save a copy" saves one ZIP with the main data file and its `-wal` file.
15. The logs and the crash record stay when "Start fresh" runs.

## For the builder

- A TODO in the code at the "Update the app" button's handler and a row in the plan: the link to open on each platform
  (a store page on Android and iOS, a download page on desktop) is not decided and no page exists.
- The causes are named by a small classifier in `core:data` that reads the result number out of the library's error
  message, pinned by a test to androidx.sqlite 2.7.1, with "not known" for everything unrecognised. "Newer version"
  needs a probe that reads `PRAGMA user_version` before Room opens the file, and cannot occur before the first release.
  Both are new and need a short ADR (amends ADR 0006 and ADR 0014). Evidence and limits: page, section 3.
- "Start fresh" recommendations on the page, section 10: what is deleted, the order and a "reset pending" marker for a
  delete that ends half-done, language and theme as System when unreadable, masking file paths.

## Documents to amend once the screen is built

ADR 0008 and the plan (the email replaces the GitHub issue; D10, Q18 and X7 close); ADR 0014 (the start error's causes
and actions, and "stored language and theme" when the data cannot be read); `docs/DECISIONS-TO-REVIEW.md` (S1004 and
the choices above).

## Correction, 2026-12-22 (ADR 0015)

The page's section 3 said the number in the error message is a primary result code, because extended codes are off.
The library's sources say otherwise: androidx.sqlite 2.7.1 turns extended result codes on after it opens a file, on
every platform. That sentence on the page is corrected. Nothing the owner approved changes: the classifier takes the
number's low byte, which is the primary code, and the causes and their screens stay as drawn. The page's line that an
I/O error "cannot be told from other I/O errors without extended codes" is left as written; the classifier still gives
"not known" for every I/O error.

## Answers after the ADR, 2026-12-22

- A failed unlock is a cancel and shows nothing (S783). "Couldn't confirm it's you" shows only when the prompt cannot be
  shown. Where the device has no lock the app can use, the copy and the delete go on unasked (S1079, S1080).
- A delete that did not finish is finished by the app itself, at the next read or the next start. The dialog then says
  so and its second button is "Close", not "Cancel" (S1081; words in ADR 0015, decision 4). This replaces the frame
  "Delete failed" for that case; "Nothing was deleted" keeps "Cancel".
- "Save a copy" stays on iOS for "no free space" (S1083).
