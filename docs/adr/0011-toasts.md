# 0011: Toasts: the module, the store above the screens and the card

- Status: Accepted by the owner on 2026-12-07; the decisions it records were taken by the owner (below).
- Date: 2026-12-06
- Rules: UI-02, UI-03, UI-09, UI-11, UI-17, MVI-03, MVI-10, MOD-01, MOD-03, KT-05, KT-06, A11Y-02, A11Y-03, A11Y-06,
  PROC-01, PROC-02, PROC-03.
- Amends: ADR 0001 (new module `core:toast`).
- Amended by: ADR 0012 (the text types of `Toast` and `ToastAction`), below; the two amendments of 2026-12-13, below
  (`ToastHandle.awaitEnded()` adds to decision 1 and replaces the earlier amendment's "`ToastHandle` does not
  change"; the toast layer replaces the last sentence of decision 4). Both are proposed and wait for the owner.

## Context

The toast design (`docs/designs/toasts/`, decisions 17-b1 to 17-b12, with proof slice 21-n7, 21-n8 and d21) is
reviewed and the owner decided every open point. What the design left to the architect (`REVIEW.md` section 7): which
store above the screens holds the undo offer (UI-11, DS 11), and how the card is built on Material 3 (UI-17).

Owner, 2026-12-05: "build it as a piece that can be easily changed". The toast library's own technical details are
still to come from the owner, so everything behind the small public interface must be replaceable without touching a
feature.

## Decision

1. **Module `core:toast`** (`flaremap.kmp.compose`, `flaremap.koin`), which may depend on `core:designsystem`. Its
   public contract is `Toast` (a sealed type, one subtype per kind), `ToastAction`, `UndoIcon`, `Toaster`, `ToastHandle`,
   `ToastStatus`, `PlainToastTimeout` (the time of a plain toast, which the app's exit window shares), the
   `ToastModule` and the host composable. The queue (`ToastQueue` and its steps), the store
   (`ToastCenter`'s host-facing functions `shown`, `pause`, `resume`, `expire`, `close`, `act`) and `ToastPause` are
   `internal` (MOD-03). A feature sees only `Toaster`.
2. **`ToastCenter` is the one store above the screens and owns the undo offer** (UI-11, DS 11). It is a Koin
   single, so the offer outlives a screen change, rotation and resizing; a screen sends a message and never draws a
   toast. The offer is State: a pure, immutable `ToastQueue` held in a `StateFlow`, changed only by one step at a time,
   so it is safe from any thread. It ends only on Undo, its close button or Escape, a person switch
   (`endUndoOffer()`, reported by the app module), a newer undo offer, or the end of the process.
3. **The queue is pure.** Every rule (one plain toast and one action toast visible, three waiting, repeats, a newer
   action toast displacing the older, drops) is a step `(queue, event, time) -> queue` with times as offsets from one
   injected monotonic origin (KT-05), so every rule is tested without a screen or a clock. Rules recorded with the
   owner's small decisions: S17 (an Error stays, so it takes the action place), S18 (a full queue drops the oldest
   waiting plain toast only; a toast that stays, an undo offer or a toast pushed aside is never dropped), S19 (an undo
   offer pushed aside waits and returns; only a newer undo offer ends it), S21 (a newer undo offer is always a new
   toast with its own handle). A toast that changes place (an action added or removed) is a new toast, not a repeat.
4. **The card is Material 3's `OutlinedCard`** (S20, UI-17), not `Snackbar`, whose fixed 6dp shadow and paddings break
   the reviewed values. It is built in `core:designsystem` (`AppToast`, a host wrapper and a text button) because only
   that module may import Material (UI-02), read the density (UI-09) or write a size (UI-01). `core:toast` owns the
   queue, the timing and the placement decisions and calls those components. The host is drawn in the window's own
   content, never in a popup, so a Material sheet or dialog covers it with its scrim (proof slice d21). (This last
   sentence is replaced: owner, 2026-12-13, S537; see "Amendment: toasts draw above a sheet's or dialog's scrim".)
5. **Timing lives in the host**: it tells the store when a toast is on screen, so a toast never times out unseen; the
   timeout is the base time or the platform's recommended accessibility time, whichever is longer (17-b4).

## Options rejected

- Material's `Snackbar` and `SnackbarHost`: the shadow and paddings are fixed; one host with a single visible snackbar
  also cannot show a plain toast above an action toast.
- The undo offer as a field of each screen's `UiState` (the design's wording): it would be lost on a screen change,
  against UI-11 and 17-b3.
- A toast drawn by each screen: every screen would repeat placement, queueing and the offer's lifetime.

## Consequences

- A later toast library replaces everything behind `Toaster` and the host; no feature changes.
- `:composeApp` includes `ToastModule`, creates the one host per window, and calls `endUndoOffer()` on a person
  switch; the shell passes the space the floating pill takes at the bottom (lane S, step S3, passes `clearance`).
- The toast row of `UNVERIFIED.md` lists what common tests cannot show (iOS runs, screen readers, real pointers).

## Amendment: toast text is resolved at draw time (ADR 0012, owner, 2026-12-10)

- `Toast.message` and `ToastAction.label` are `LocalizedText` (`core:localization`) instead of `StringResource`.
  Owner, Q10: the sender passes a `LocalizedText` and the host resolves it when it draws, with the language the app
  shows, so a toast on screen follows a language change.
- A sender declares its messages as an object, an enum or data classes that resolve through its own module's
  strings (L10N-05). The repeat rule (same kind, message and place) therefore keeps working by value equality; a
  lambda would break it.
- The module's own five texts (Undo, Dismiss and the three spoken kinds) are `ToastStrings`, an English and an
  Arabic object.
- `Toaster`, `ToastHandle`, the queue and the timing do not change. `core:toast` may depend on `core:localization`.
  (True of this amendment only: the next one adds a member to `ToastHandle`.)

## Amendment: `ToastHandle` tells when its toast has ended (proposed, 2026-12-13; for the owner to accept)

Sources: owner decision S520 (`docs/DECISIONS-TO-REVIEW.md`); `core/toast` as it is at `192a19a`; ADR 0003 (the
intent policies); KT-06, MVI-10.

Need. S520: when saving a setting fails, the control keeps the user's choice while the Error toast (with "Try again")
is open, then shows the stored value. The settings lane reads `ToastHandle.status` every 100 ms from a composition
scope, which stops on rotation and when the entry is covered, so the control can keep a choice that was never stored.
The handle has no way to say "ended" except being asked.

What the code does today, which the contract below keeps:

- A toast leaves the queue on seven paths: its time is up (`expire`), the user closes it (close button, Escape,
  swipe), its action or Undo is pressed (`act`), a holder of the handle calls `dismiss()`, a newer undo offer ends an
  older one (S21), a person switch ends the undo offer (`endUndoOffer()`), and a full queue drops the oldest waiting
  plain toast (S18). The close button and `dismiss()` both run the same step, and a removed id leaves no trace, so
  the queue cannot say today why a toast ended.
- A repeat (same kind, message and place) is not an end: the toast keeps its id, takes the newer toast's callbacks,
  and both senders hold a handle to that one toast.
- An action toast pushed aside by a newer one goes back to waiting and returns later. That is not an end either.
- Ids are never reused, so "ended" is final.

Decision:

1. `ToastHandle` gains `public suspend fun awaitEnded(): ToastEnd`. It returns when the toast has ended, with the
   reason. `ToastEnd` is a public enum of `core:toast`:

   | Value | The toast ended because |
   |---|---|
   | `Acted` | its action or Undo was pressed |
   | `Closed` | the user closed it: the close button, Escape or a swipe |
   | `TimedOut` | its time on screen was up |
   | `Dismissed` | a holder of its handle called `dismiss()` |
   | `Removed` | the library took it away: a newer undo offer, a person switch, or a full queue (a toast dropped from a full queue was never shown) |

   `status` and `dismiss()` do not change. Decision 1's contract list gains `ToastEnd`.
2. **The end happens once and its answer never changes.** A call made after the end returns at once with the same
   reason, however late. Any number of callers may wait on one handle and all get the same reason. It is safe from
   any thread and throws nothing but `CancellationException`.
3. **Waiting and being pushed aside are not ends.** The call stays suspended while the toast waits, while it shows,
   and while it waits again after a newer action toast took its place. A waiting toast can end without having been
   shown (`Dismissed` or `Removed`).
4. **A repeat is not an end, and the handles of a repeat share one end.** The first sender and the repeat's sender
   wait on the same toast and get the same reason at the same moment. A repeat takes the newer callbacks (the rule
   since 17-b6), so `Acted` means the newest sender's action ran, not every sender's. Senders whose toasts can
   repeat each other must therefore share one action; the open point below is the settings case.
5. **Cancelling the wait only stops the wait.** The toast stays as it is; a caller that wants it gone calls
   `dismiss()`. The wait can be started again later.
6. **The reason comes with the end, not from the callback order.** On `Acted` the toast leaves the queue first and
   its action runs after (decision 2 of this ADR: "the toast ends, then its action runs once"), so a waiting caller
   may resume before or after its own `onAction`. A caller decides from the reason and never from which came first.
   This is why the method returns the reason: a plain "ended" would let settings show the stored value and then
   retry.
7. **Where the reason lives.** The step that removes a toast records the reason in the queue value, in the same
   atomic change (decision 3: the queue stays pure, and each rule is a row of the queue's table test). `CenterHandle`
   waits on the store's `StateFlow` for its id's reason; because the reason is part of the value and an end is final,
   a skipped value loses nothing. Nothing runs inside the store's update step, which may be retried. Cost, accepted:
   one id and one enum value kept per toast sent, for the life of the process. A cap is rejected because it would make
   a late call lie or hang.
8. **How a caller uses it** (MVI-10, KT-05). The wait runs on the Store's scope, never a composition scope: the
   Processor that sent the toast waits and turns the reason into a Partial, under an intent policy that does not hold
   back later intents (ADR 0003; the settings plan names it). The kept choice is State, never an Effect. When the
   entry leaves the back stack the Store's scope is cancelled and the wait with it; the screen dismisses its toasts
   as the lists already do (S408). For S520: `Acted` changes nothing (the retry is running and reports its own
   result); every other reason shows the stored value.

Open for the owner (PROC-01; not decided here, and returned as questions with this amendment):

- An Error toast pushed aside by a newer action toast is not on screen but has not ended. Recommended: the control
  keeps the user's choice until the toast really ends, because the toast returns with "Try again" still on it; this
  contract gives exactly that. The other answer, the stored value shown while the toast is pushed aside, needs a
  second signal on the handle and reopens this amendment.
- Two settings that fail with equal messages share one toast, and only the newest "Try again" runs (decision 4).
  With an action per setting, the first setting would get `Acted`, its own retry would never run, and by decision 8
  its control would keep a choice that is not stored. Recommended: one toast for the settings screen whose "Try
  again" retries every setting that failed, and every kept choice follows that one end. The other answer, a message
  that names the setting, gives one toast per setting; they push each other aside (the point above) and each has its
  own "Try again". The contract works with both.

Options rejected:

- A callback on `Toast` (`onEnded`): a repeat swaps in the newer callbacks, so the first sender would never hear of
  the end; and it would run on the thread that drew the toast, with the sending screen possibly gone.
- `StateFlow<ToastStatus>` or `Flow<ToastStatus>` on the handle: more than anyone needs, it shows Waiting and Showing
  moves no caller should act on, and a status has no reason. KT-06: a one-shot answer is a `suspend` function.
- `Deferred<ToastEnd>` as a property: it exposes `cancel()` on a value several callers share.
- `awaitEnded(): Unit`, with the caller's own `onAction` telling "acted": the order of the two is not fixed (6).
- An end reason "replaced by a repeat" for the first sender's handle: it would make two handles of one toast
  disagree about `status` and `dismiss()`, against "the handle is the existing one's" (`Toaster.show`), and the
  first sender would show the stored value while the same toast is still on screen.
- Keeping the 100 ms polling, moved to the Store's scope: it survives rotation but still has no reason, and it is a
  timer where the store already has the change.

Consequences:

- Every `ToastHandle` in tests needs the new member: the two `RecordingToaster` fakes (people, illnesses), the
  fake in `ToastShellMessagesTest`, and any in a lane not yet merged (settings).
- The queue's steps take the reason, so the close button and `dismiss()` become two rows of the table test.
- The settings lane replaces its polling with decision 8. No other feature changes.

Design check (PROC-03):

- Patterns: none new. Observer is what the store's `StateFlow` already is; the handle adds a suspending read of it
  (the Kotlin idiom for a one-shot result, KT-06). A callback (Observer on `Toast`) was rejected above.
- SOLID: interface segregation is under pressure, because every fake must add a member; one small member is the cost
  of not giving features the queue's flow. Dependency inversion holds: features still see `Toaster` and its handle.
- Clean Architecture: no new type beyond the enum, and no use case. The rule "what to do when the toast ends" is the
  feature's (its Processor and Reducer), not the library's.

## Amendment: toasts draw above a sheet's or dialog's scrim (proposed, 2026-12-13; for the owner to accept)

Sources: owner decision S537 and `DESIGN_SYSTEM.md` section 11 ("above the scrim of a sheet or dialog (without taking
its focus)"); the toast hand-off, section 2.3 (`docs/designs/toasts/HANDOFF.md`), accepted as drawn in review
17-b10; owner test DR8; UI-17 and proof slice `REVIEW.md` d21 (the sheet and the dialog stay Material 3's). Read in
the sources of the versions the build names: `org.jetbrains.compose.ui` 1.12.2 (common, Skiko, desktop and iOS) and
`org.jetbrains.compose.material3` 1.12.0-alpha03, whose Android artifacts require `androidx.compose.ui` 1.12.1 and
`androidx.compose.material3` 1.5.0-alpha22. Nothing here has run on a device or in a window; the rows are in
`UNVERIFIED.md`.

What the design asks (hand-off 2.3), unchanged by S537, which makes it buildable again:

- Over a bottom sheet: above the scrim, inside the sheet, 8dp above the sheet's button row, or the system inset plus
  16dp when it has none.
- Over a dialog: above the scrim, at the window's bottom, the system inset plus 16dp; the dialog keeps focus.

What the libraries do:

- Every modal of the app goes through two functions of `core:designsystem`: `ModalSheetContainer`
  (`ModalBottomSheet`) and `ModalDialogContainer` (`BasicAlertDialog`). `AppBottomSheet`, `AppDialog` and the two
  form scenes of `AppModalSceneStrategy` all call them.
- Android: the sheet is its own full-screen dialog window (`ModalBottomSheetDialogWrapper`, a `ComponentDialog`) and
  the dialog is a dialog window as wide as the screen and as tall as its content. Nothing drawn in the activity's
  window can be above either. A Compose `Popup` is a sub-panel window (`TYPE_APPLICATION_SUB_PANEL`) of the window it
  is composed in, so a popup composed inside the modal's content sits above that modal; one composed in the
  activity's content sits under it.
- Desktop (the default, layers on the same canvas), and iOS by its own layer list: `Dialog` and `Popup` are scene
  layers kept in the order they were attached, drawn and hit-tested in that order. The sheet is a `Dialog` layer
  here too. A popup attached before a dialog stays under its scrim; one attached after it, from inside its content,
  is above.
- A popup that is not focusable (the default) takes no focus and no keys. A press inside its bounds goes to it and
  stops there: the dialog's "pressed outside" listener, which is its scrim tap, is not called. A press outside its
  bounds goes on to the layer or window below (`consumePointerInputOutside` is false; on Android
  `FLAG_NOT_FOCUSABLE` brings `FLAG_NOT_TOUCH_MODAL`).

Decision:

1. **One host, drawn by the top modal while a modal is open.** With no modal open the host is drawn in the window's
   content, exactly as today. While a sheet or dialog is open, the same host is drawn instead by the topmost open
   modal container, in that modal's own layer. It is never drawn twice. With a dialog over a sheet, the dialog draws
   it; when the dialog closes, the sheet does.
2. **Over a sheet, the host is part of the sheet's content**: a layer of the sheet's own surface, above the form,
   8dp above the button row (the form's footer, which `AppModalForm` owns), or the inset plus 16dp without one. No
   popup is used. The sheet's own handling of the keyboard and the system bars applies to it.
3. **Over a dialog, the host is a `Popup` composed inside the dialog's content**, not focusable, as large as the
   toasts and no larger, at the window's bottom, the inset plus 16dp. The dialog's layer is only as large as the
   dialog, so the window's bottom is outside it; the popup is the one thing of Compose's that is above the dialog
   and outside its bounds. The space for the keyboard and the system bars is measured in the dialog's layer and
   passed to the popup, not read inside it.
4. **The toast keeps its state when the host moves.** The queue, the timers and "shown" live in `ToastCenter`
   (decision 2 of this ADR), so a toast open when a modal opens or closes stays open, moves to its new place without
   its entry animation, its timer runs on, and a pause the leaving host reported (hover, press, focus) is released.
5. **Touch.** A tap, press or swipe on a toast is the toast's: it does not reach the scrim, so it does not close
   the modal, and it does not reach the sheet's content or the screen behind. Everything outside the toasts stays
   the modal's, the scrim tap included.
6. **Focus.** A toast never takes focus when it appears or when the host moves (17-b10, DR8), and the card stays a
   polite live region. Over a sheet the toast is in the sheet's focus order, after the sheet's own controls, so the
   keyboard reaches "Undo", "Try again" and Close, and Escape closes the toast while focus is in it, as without a
   modal. Over a dialog a pointer or a finger can use every control of the toast, but its layer takes no keys; what
   the keyboard may do there is open for the owner, below.
7. **Where the code goes.** `core:designsystem` owns the layer: it knows which modal is on top and gives the window
   one slot for "what is drawn above the modals", which the two containers draw when they are on top.
   `:composeApp` puts `ToastHost` in that slot. `core:designsystem` still does not know `core:toast`, and the public
   contract of `core:toast` does not change. The names, and the detekt allowlist entry a new composition local needs
   (ADR 0009), belong to the plan.
8. **Limits.** A surface of the operating system (a share sheet, a permission or unlock prompt, a file picker) is
   above everything, a toast included. A menu or tooltip opened after the toast may cover it. The debug banner
   stays under the scrim (d21); S537 is about toasts only.
9. **No new dependency** is needed on any platform by the sources read. Because none of it has run, the first step
   of the plan is a spike on the three platforms: a toast that stays, opened before and after a sheet, a dialog, and
   a dialog over a sheet; a tap on the toast; Tab and Escape; a screen reader. If a platform fails the spike, the
   options are below and the owner chooses; none is chosen here.

If a platform cannot do it this way, the options, none chosen:

- Over a dialog, draw the host inside the dialog's own content, with the dialog made as large as the window. No
  dependency, and the keyboard reaches the toast. It gives up the platform dialog's size, scrim and motion (d30), so
  it presses on UI-17.
- Android only: add the host's view to the top window with the platform's `WindowManager`, in `:composeApp`'s
  Android source set. No dependency; platform code that follows which window is on top.
- Desktop only: the `compose.layers.type` setting (layers as components or windows). No dependency. It changes how
  every dialog and popup of the app is drawn.
- A sheet and dialog drawn in the window's content, by the project or by a library. The project's own is ruled out
  by the owner (d21, UI-17). A library is a new dependency (PROC-04); none is proposed.
- Leave toasts under the scrim on that platform, against S537.

Open for the owner (PROC-01; returned as a question with this amendment):

- Keyboard reach over a dialog. With decision 3 a keyboard-only user cannot Tab to "Undo", "Try again" or Close
  while a dialog is open, and Escape closes the dialog; when it closes, the toast is in the Tab order as today.
  Dialogs are what a medium window shows for forms, so this is mostly a desktop case. Recommended: accept it for now.
  Undo and Error toasts stay until closed, so they are still there after the dialog; only a timed toast with an
  action can time out unreached, and DR8 passes as written. The other answer is a key that moves focus to the toast
  and back, which makes the popup focusable while it is used; it is unproven on every platform and would be its own
  spike. A toast that takes focus by itself is against `DESIGN_SYSTEM.md` section 11.

Options rejected:

- A popup composed in the window's content, above everything: it is a sub-panel of the activity's window on Android
  and an earlier layer on desktop and iOS, so a modal opened later covers it.
- A popup over a sheet as well, at the toast's place in the window: it is not where the design puts it (inside the
  sheet, above the button row), it could cover the footer, and it would take the keyboard away there too.
- Two hosts, one in the window and one in the modal: the same toast would be on screen and spoken twice.
- A focusable popup: it takes the modal's focus and blocks every press outside it.
- An overlay window above the app (`TYPE_APPLICATION_OVERLAY`): it needs a permission the app must not ask for.

Consequences:

- `ModalSheetContainer`, `ModalDialogContainer` and `AppModalForm` gain the slot; `AppToastHost` gains the two
  placements. `App.kt` moves `ToastHost` into the slot. Their comments, which say "under the scrim", change with
  them.
- ADR 0007 (step 28: "the banner and toasts sit under an open sheet's or dialog's scrim") and the P1 plan's toast
  row ("under the scrim (proof slice d21 replaces 17-b10)") still state the old rule for toasts; this amendment and
  S537 replace it for toasts only.
- DR8 can now be run as written. New rows in `UNVERIFIED.md` list what only a device or a window can show.

Design check (PROC-03):

- Patterns: a slot (Compose's own idiom) for "the top layer's content", filled by the app; no Gang of Four pattern
  is needed. Mediator was considered for "which modal is on top" and is not needed: a list of open containers held
  by the window's provider is enough.
- SOLID: dependency inversion is under pressure, because the modals must draw toasts without knowing them; the slot
  answers it. Single responsibility: `core:designsystem` owns layers, `core:toast` owns the queue and the timing.
- Clean Architecture: no domain type or use case. The boundary that matters is the module one (`core:toast` to
  `core:designsystem`, never back), and it holds.

## Design check

- Patterns: State as a pure immutable queue changed by steps (a reducer in spirit, without the screen Store, because
  it is one app-wide holder); Facade: `Toaster` is all a feature sees; one store above the screens through DI, not a
  global object.
- SOLID: features depend on `Toaster` only (dependency inversion), so the implementation behind it is replaceable;
  host-only operations are internal (interface segregation); each step is one rule (single responsibility).
- Clean Architecture: no domain layer, because the toast has no business rule beyond its own queue; the dependency
  points from `core:toast` to `core:designsystem`, never back.
