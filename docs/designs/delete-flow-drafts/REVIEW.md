# Review: deleting data and "Clear records", draft

Draft: `delete-flow-drafts.html` in this folder. Open it from disk; it needs no network.

Revision 1, 2026-12-23. **Status: awaiting the owner. Nothing here is approved.**

## 1. Recommendations

Approve these as drawn, or name the frame and what to change:

1. **What is stored** with "Delete data" under the export (section 2 of the page).
2. **Step 1, choose** (section 3) and **step 2, review and confirm** (section 4).
3. **After the people were deleted**: onboarding's first step, unchanged (section 5).
4. **"Clear records"** in the person editor (section 6) and its two steps (sections 7 and 8).

Proposals that go beyond what was decided, each with its reason:

- Each "goes too" line stands under its own category, so nobody matches notes with rows.
- "What stays" names everything that was not ticked.
- "This can't be undone." is fixed above the red button, so it is seen without scrolling.
- Every checkbox row keeps the two-line height, so rows do not move when a tick adds or removes a line.
- A locked row greys only its box. Material greys the whole row, but the count is still worth reading.
- "Clear records" has `ic_storage`, so that it does not look like "Delete person", which has `ic_delete`.
- The delete button is under the line about the export file, not above it as in the settings hand-off.

New parts needed: a checkbox row (Material's `ListItem` with `Checkbox`), a line under a count row's name and a count
row without a count, a busy form of `DestructiveAppButton`, and the redrawn `ic_crash_report` for Logs, which is in
`docs/designs/follow-ups/icons/` but not in the app.

The frames also rest on integrator's choices that are still for you to review: S772, S881, S883, S884, S947,
S948, S952, S953 and S954. The page labels them.

Frames, with the number of variants of each (151 in all): `stored-content` (9), `stored-exporting` (3), `stored-deleted` (3), `stored-logsfailed` (3), `stored-failedafterleaving` (3), `choose-all` (10), `choose-illnesses` (3), `choose-some` (3), `choose-nothing` (3), `choose-loading` (3), `choose-error` (3), `review-all` (11), `review-some` (3), `review-settings` (3), `review-deleting` (3), `review-failed` (3), `review-noscreenlock` (3), `review-locknotavailable` (3), `review-alternativedialog` (2), `onboarding-restart` (3), `onboarding-logsfailed` (3), `editor-person` (10), `editor-last` (3), `editor-cleared` (3), `clearchoose-all` (9), `clearchoose-some` (3), `clearchoose-nothing` (3), `clearchoose-zero` (3), `clearchoose-longname` (3), `clearchoose-loading` (3), `clearchoose-error` (3), `clearreview-all` (10), `clearreview-last` (3), `clearreview-some` (3), `clearreview-clearing` (3), `clearreview-failed` (3), `clearreview-longname` (3).

## 2. Open questions

The first option of each is recommended and is what the frames show. The first four matter most.

**1. Is the red button on the review the confirmation?**

- A: Yes, one press on the review (recommended, drawn). The review already says what goes and that it can't be undone, and "step 2 is a review with the counts and the final confirm" (S872)
- B: One more dialog after it (drawn at the end of section 4)
- C: A tick box "I understand" on the review, as "Start fresh" has

**2. Where does "Clear records" open?**

- A: A full screen, also over the whole window on desktop (recommended, drawn). It is the same screen as the delete flow, and the editor waits under it
- B: Inside the editor's own sheet or pane, which means a second layout for both steps
- C: A dialog on desktop, a sheet over the editor's sheet on the phone

**3. Can the user leave while it deletes?**

- A: Yes: Back closes the flow and the delete runs to its end (recommended, drawn). S948 (integrator's choice, for the owner to review) already plans the message for a failure after leaving
- B: No: Back is off until it ends

**4. The records are deleted but the logs are not, and people were kept. Where is the user?**

- A: The flow closes as after any delete, and the toast shows over What is stored (recommended, drawn). The review would list records that are already gone
- B: The user stays on the review, which now shows Logs only. This is closer to the plan's words, "the review shows the message"

**5. Is there a message when it worked?**

- A: A toast, "Data deleted" or "Records cleared", when the user is back on the screen they came from; none on onboarding (recommended, drawn). If the user left while it ran, the same toast tells it there
- B: The same toast on onboarding too
- C: No message; the new counts say it

**6. "Clear records" is pressed while the editor has unsaved changes.**

- A: The flow opens, and the typed changes are still there after it (recommended). Clearing does not touch the name, colour, shape or "Who is this?"
- B: Ask "Discard changes?" first
- C: The button is off until the changes are saved

**7. Three lines the plan does not have. Keep them?**

- A: Keep all three (recommended, drawn): "Flaremap starts over, as on first use." under People; "Treatments you keep no longer name an illness."; and on a computer "A backup of this computer may still hold the data." An iPhone would say the same about its backup
- B: Keep the first only
- C: None of them

**8. Two exact cases of the Settings line.**

- A: With nobody hidden the line is "App lock turns off."; and if the log was off, a second line says "The app's log turns on again." (recommended, drawn). That the log turns on is S883, integrator's choice, for the owner to review. The plan shows the full sentence also when nobody is hidden, which would not be true
- B: The full sentence always, and nothing about the log

**9. What happens to the other ticks when People or Illnesses is unticked?**

- A: They stay ticked and can now be changed (recommended, drawn)
- B: They go back to what the user had ticked before
- C: They are unticked too

**10. To delete one kind only, the user unticks up to seven rows. Add a shortcut?**

- A: No (recommended, drawn). Everything ticked at first is your wish, and this is done rarely
- B: A button "Untick all"

**11. The new checkbox row.**

- A: A plain row with Material's checkbox at the start and the count at the end (recommended, drawn), 64dp high, 52dp on desktop
- B: Onboarding's tinted template row with a check at the end, which has no place for a count or a locked state

**12. An Error toast covers the button at the bottom until it is closed.**

- A: Leave it (recommended, drawn). It is the rule for every screen, and the toast has "Try again" itself
- B: Toasts stand above a bottom bar, on every screen that has one. This changes the design system

**13. The name of the button and the flow.**

- A: "Delete data" (recommended, drawn)
- B: "Delete everything", the first design's words
- C: "Delete stored data"

**14. The other texts, English and Arabic.**

- A: Approve as drafts, with a last look in the previews (recommended), as you did for onboarding (S908)
- B: Send corrections by frame name

## 3. What changed since the last revision

First revision.

## 4. Deviations from the design system, the plan and approved frames

- **Plan, "After it":** the plan says the review shows "Logs were not deleted". The draft closes the flow and shows it
  over What is stored, or over onboarding when the people are gone, because the records are already deleted
  (question 4).
- **Plan, the lock line:** with the lock on and nobody hidden, the plan's sentence says "hidden people show again",
  which is not true then. The draft says "App lock turns off." (question 8).
- **Settings hand-off, a1 to a3:** one dialog "Delete everything" became two steps (owner, S872), and the button is
  called "Delete data" (question 13).
- **Design system:** it has no checkbox row and no count row with a second line. Their sizes are borrowed from its list
  rows (question 11).
- **Design system, disabled controls:** a locked row greys only its box and keeps the colours of its name and count.
- **Settings hand-off, the button's place:** it stood above the line about the export file and now stands under it.
- **Drafting guide, the frame ids:** `-end` is added for a frame scrolled to its end.

## 5. Not checked

- The app itself: nothing was built or run, and TalkBack, VoiceOver and Narrator were not tried.
- The Arabic of the new texts is a draft translation, not read by a native speaker. The words the app already has are
  its own.
- Checked in headless Chrome only. Compose may wrap a line at another word.
- At 200% on desktop, "Appearance" and "Privacy and lock" in the Settings list break inside a word. This follows from
  how the built row gives its value room first. It was not confirmed in the app, and this draft does not change it.
- Tablet and iPhone have no frames; the page says why, with the other states that are not drawn.

Checked: every frame looked at; no text or control outside its frame, pane, button or row; the
eight embedded fonts load; no network request; contrast of the pairs listed in the page's
section 11.
