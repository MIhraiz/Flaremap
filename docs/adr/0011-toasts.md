# 0011: Toasts: the module, the store above the screens and the card

- Status: Accepted by the owner on 2026-12-07; the decisions it records were taken by the owner (below).
- Date: 2026-12-06
- Rules: UI-02, UI-03, UI-09, UI-11, UI-17, MVI-03, MVI-10, MOD-01, MOD-03, KT-05, KT-06, A11Y-02, A11Y-03, A11Y-06,
  PROC-01, PROC-02, PROC-03.
- Amends: ADR 0001 (new module `core:toast`).
- Amended by: ADR 0012 (the text types of `Toast` and `ToastAction`), below; the three amendments of 2026-12-13,
  below. `ToastHandle.awaitEnded()` adds to decision 1 and replaces the earlier amendment's "`ToastHandle` does not
  change". The toast layer replaces the last sentence of decision 4. The stack replaces the queue rules of decision 3
  (one plain and one action toast, displacement, S17 and S19). The owner decided S537 (above the scrim), S600 (the
  stack), S601 (the keyboard over a dialog), S608 (undo offers and Errors wait at the front) and S604 (room, with the
  keyboard counted; 2026-12-14). The `awaitEnded` and stack amendments are accepted (owner, 2026-12-13/14); how the
  layer is built was spiked on 2026-12-17 and accepted by the owner the same day as option A′ ("Accepted: option A′",
  in the layer amendment; S656 to S659), which also changes stack rules 10, 13 and 15 (Escape no longer closes a
  toast).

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
   `ToastStatus`, `ToastEnd` (added by the `awaitEnded` amendment), `PlainToastTimeout` (the time of a plain toast, which the app's exit window shares), the
   `ToastModule` and the host composable. The queue (`ToastQueue` and its steps), the store
   (`ToastCenter`'s host-facing functions `shown`, `pause`, `resume`, `expire`, `close`, `act`) and `ToastPause` are
   `internal` (MOD-03). A feature sees only `Toaster`.
2. **`ToastCenter` is the one store above the screens and owns the undo offer** (UI-11, DS 11). It is a Koin
   single, so the offer outlives a screen change, rotation and resizing; a screen sends a message and never draws a
   toast. The offer is State: a pure, immutable `ToastQueue` held in a `StateFlow`, changed only by one step at a time,
   so it is safe from any thread. It ends only on Undo, its close button (Escape too until 2026-12-17, S658), a person switch
   (`endUndoOffer()`, reported by the app module), a newer undo offer, or the end of the process.
3. **The queue is pure.** Every rule (one plain toast and one action toast visible, three waiting, repeats, a newer
   action toast displacing the older, drops) is a step `(queue, event, time) -> queue` with times as offsets from one
   injected monotonic origin (KT-05), so every rule is tested without a screen or a clock. Rules recorded with the
   owner's small decisions: S17 (an Error stays, so it takes the action place), S18 (a full queue drops the oldest
   waiting plain toast only; a toast that stays, an undo offer or a toast pushed aside is never dropped), S19 (an undo
   offer pushed aside waits and returns; only a newer undo offer ends it), S21 (a newer undo offer is always a new
   toast with its own handle). A toast that changes place (an action added or removed) is a new toast, not a repeat.
   (The rules on what is visible are replaced: owner, 2026-12-13, S600; see "Amendment: toasts stack". The queue
   stays pure.)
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
  strings (L10N-05). The repeat rule (same kind, message and place; superseded by stack rule 6, S626) therefore
  keeps working by value equality; a lambda would break it.
- The module's own five texts (Undo, Dismiss and the three spoken kinds) are `ToastStrings`, an English and an
  Arabic object.
- `Toaster`, `ToastHandle`, the queue and the timing do not change. `core:toast` may depend on `core:localization`.
  (True of this amendment only: the next one adds a member to `ToastHandle`.)

## Amendment: `ToastHandle` tells when its toast has ended (accepted, owner, 2026-12-13/14)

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
  (The stack amendment below removes this state: a shown toast never goes back to waiting.)
- Ids are never reused, so "ended" is final.

Decision:

1. `ToastHandle` gains `public suspend fun awaitEnded(): ToastEnd`. It returns when the toast has ended, with the
   reason. `ToastEnd` is a public enum of `core:toast`:

   | Value | The toast ended because |
   |---|---|
   | `Acted` | its action or Undo was pressed |
   | `Closed` | the user closed it: the close button or a swipe (Escape until 2026-12-17, S658) |
   | `TimedOut` | its time on screen was up |
   | `Dismissed` | a holder of its handle called `dismiss()` |
   | `Removed` | the library took it away: a newer undo offer, a person switch, or a full queue (a toast dropped from a full queue was never shown) |

   `status` and `dismiss()` do not change. Decision 1's contract list gains `ToastEnd`.
2. **The end happens once and its answer never changes.** A call made after the end returns at once with the same
   reason, however late. Any number of callers may wait on one handle and all get the same reason. It is safe from
   any thread and throws nothing but `CancellationException`.
3. **Waiting is not an end.** The call stays suspended while the toast waits for a place in the stack and while it
   shows. A waiting toast can end without having been shown (`Dismissed` or `Removed`).
4. **A repeat is not an end, and the handles of a repeat share one end.** The first sender and the repeat's sender
   wait on the same toast and get the same reason at the same moment. A repeat takes the newer callbacks (the rule
   since 17-b6), so `Acted` means the newest sender's action ran, not every sender's. Senders whose toasts can
   repeat each other must therefore share one action.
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

Settled on 2026-12-13, after the questions this amendment first returned:

- A toast that waits. With the stack amendment below nothing is pushed aside any more; a toast waits only while
  three are already visible. The settings control keeps the user's choice while its Error toast waits, until the
  toast really ends, as this contract gives it (integrator's choice, S602; for the owner to review).
- Two settings failing. Settings messages name the setting and the value ("Motion did not change to Reduced":
  `docs/designs/follow-ups/HANDOFF.md`, the failures table, row F1; the owner confirmed it on 2026-12-13 with "Theme
  did not change to Dark"), so two failing settings are two toasts, each with its own "Try again" and its own end,
  and both are
  visible in the stack. Decision 4 is then about one setting failing twice with the same value: one toast, and the
  newest "Try again", which is the same retry.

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

Built in lane `toast`, 2026-12-14. Every step that removes a toast goes through one removal that records the reason
and ignores an id that is not in the queue, so the first reason stands. Planted and reverted, each caught by
`ToastQueueTest` or `ToastCenterTest`: a timed-out toast recorded as closed, `dismiss()` recorded as closed, a toast
dropped from a full queue with no reason, a later end overwriting the first reason, and `awaitEnded()` answering at once
instead of waiting.

## Amendment: toasts draw above a sheet's or dialog's scrim (owner, 2026-12-13, S537 and S601; the mechanism proposed, spiked 2026-12-17)

- Status: Accepted by the owner on 2026-12-17 as option A′ ("Accepted: option A′", at the end of this amendment),
  which replaces decisions 1 to 7 below. The decisions, spikes and options before it are kept as the record.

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
   stack of toasts and no larger, at the window's bottom, the inset plus 16dp, in a medium window too (the hand-off's
   row for a dialog, not its 24dp for wider windows; integrator's choice, S603). The dialog's layer is only as large
   as the dialog, so the window's bottom is outside it; the popup is the one thing of Compose's that is above the
   dialog and outside its bounds. The space for the keyboard and the system bars is measured in the dialog's layer
   and passed to the popup, not read inside it.
4. **The toast keeps its state when the host moves.** The queue, the timers and "shown" live in `ToastCenter`
   (decision 2 of this ADR), so a toast open when a modal opens or closes stays open, moves to its new place without
   its entry animation, its timer runs on, and a pause the leaving host reported (hover, press, focus) is released.
5. **Touch.** A tap, press or swipe on a toast is the toast's: it does not reach the scrim, so it does not close
   the modal, and it does not reach the sheet's content or the screen behind. Everything outside the toasts stays
   the modal's, the scrim tap included.
6. **Focus.** A toast never takes focus when it appears or when the host moves (17-b10, DR8), and the card stays a
   polite live region. Over a sheet the toasts are in the sheet's focus order, after the sheet's own controls, so the
   keyboard reaches "Undo", "Try again" and Close, and Escape closes the toast while focus is in it, as without a
   modal. Over a dialog a pointer or a finger can use every control of a toast, but its layer takes no keys: a
   keyboard-only user cannot Tab to a toast while the dialog is open, and Escape closes the dialog; when it closes,
   the toasts are in the Tab order as today. The owner accepted this for now (2026-12-13, S601). Undo and Error
   toasts stay until closed, so they are still there after the dialog; a timed toast with an action can time out
   unreached. A key that moves focus to the toasts and back was the alternative; it is not built.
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
  row ("under the scrim (proof slice d21 replaces 17-b10)") stated the old rule for toasts. Both were updated in
  this lane with this amendment: toasts are above the scrim (S537), and the banner stays under it.
- DR8 can now be run as written. New rows in `UNVERIFIED.md` list what only a device or a window can show.

Design check (PROC-03):

- Patterns: a slot (Compose's own idiom) for "the top layer's content", filled by the app; no Gang of Four pattern
  is needed. Mediator was considered for "which modal is on top" and is not needed: a list of open containers held
  by the window's provider is enough.
- SOLID: dependency inversion is under pressure, because the modals must draw toasts without knowing them; the slot
  answers it. Single responsibility: `core:designsystem` owns layers, `core:toast` owns the queue and the timing.
- Clean Architecture: no domain type or use case. The boundary that matters is the module one (`core:toast` to
  `core:designsystem`, never back), and it holds.

### Spike result (lane `toast`, 2026-12-17; Proposed)

What ran, on the JVM only (`:core:designsystem:jvmTest` and `:core:toast:jvmTest`, all passing):
`ModalToastLayerSpikeTest` (`core:designsystem` `commonTest`, 16 tests, 4 of them for option C below) puts real `AppToast` cards, placed by hand,
into the real `ModalSheetContainer` and `ModalDialogContainer`; `ToastHostMoveSpikeTest` (`core:toast` `commonTest`,
2 tests) moves the real `ToastHost` with the real `ToastCenter` between two parents. No production code changed. Test
input goes through the scene's own input handler (`RootNodeOwner.skiko.kt`, `ComposeSceneInputHandler`), so taps and
keys are routed across layers as in a window; a test has no window, so desktop's window-level Escape fallback is not
in it. A JVM run proves the canvas-layers scene only, which is what desktop uses by default (no `compose.layers.type`
is set in the app). **Android and iOS were read in the sources only; nothing ran on them.** Each finding is graded
**T** (proven by a test here, on desktop's scene), **S** (read in the source of the version the build names) or **D**
(needs a device or a window; listed in `UNVERIFIED.md`).

Findings:

1. **A popup composed inside the dialog's content is above the dialog and its scrim, and a tap on it does not close
   the dialog** (T). The popup sat at the window's bottom, outside the dialog's own bounds. Undo and Close each acted
   once, the dialog was not dismissed, the dialog's own control still took its tap, and a tap outside both still
   closed the dialog. Why, in the source: layers are hit-tested from the last attached, a press inside a layer's
   bounds goes to it and stops there, and the dialog dismisses only on a release outside it that no layer above took
   (`CanvasLayersComposeScene.skiko.kt` `processPress` and `processRelease`; `Dialog.skiko.kt`, whose outside
   listener acts on `Release` only). iOS (S): each layer is a view added above the last; a view returns itself from
   `hitTest` only inside its bounds, so the popup's view takes the touch and the dialog's never sees it
   (`UIKitComposeSceneLayerView.ios.kt`, `InputViews.ios.kt`). Android (S): the popup is a
   `TYPE_APPLICATION_SUB_PANEL` window whose token is `composeView.applicationWindowToken` (`AndroidPopup.android.kt`),
   which for a view in a dialog window is that dialog window's own token, so the popup is a child window above the
   dialog; it is `FLAG_NOT_FOCUSABLE`, so a touch outside it goes on to the dialog, whose `onTouchEvent` dismisses on a
   touch outside its content (`AndroidDialog.android.kt`). D: touch on a phone.
2. **The control: a popup composed in the window before the dialog is under its scrim** (T). The same toast, in the
   window's content as the app draws it today, did not get the tap; the scrim did, and the dialog closed. This is the
   rejected option "a popup composed in the window's content", now shown, and it proves the tests can tell the two
   apart.
3. **A popup must be as large as the stack and no larger** (T). A popup that fills the window takes every tap inside
   it: the dialog's control under it got nothing and the scrim saw nothing. `AppToastHost` fills its parent
   (`fillMaxSize`), so over a dialog its stack goes into the popup alone, and the room report gets the window's height
   and insets from outside the popup.
4. **The host as it is stretches a sheet** (T). Laid over a sheet's form, `ToastHostLayout` (which fills its parent)
   pulled the sheet up to its 40dp top stop; without it the sheet was as tall as its form. It did report room there,
   because the sheet gives it a bounded height. Over a sheet the host must take the form's size, not the sheet's
   largest (stack rule 11: the stack never pushes content).
5. **Over a dialog, keys stay with the dialog, but a tap leaves focus in the popup** (T). Tab moved between the
   dialog's two controls and wrapped inside the dialog; Enter sent to the toast's node went to the dialog's focused
   layer, and the toast's action did not run (S601 as accepted). The popup has its own focus owner, and a tap on a
   toast's control focused that control there while the dialog's control stayed focused. Every control of a toast
   ends it when used, so the tapped toast leaves; read in the code (`handOffFocus` in `AppToastHost.kt`, not run with
   a stack in a popup), focus would then pass to the toast below, whose focus report (17-b4) would pause its timer
   until the dialog closes. Wrapping the popup's content in focus properties that refuse focus kept the tap working
   and left nothing focused (T).
6. **Over a sheet, the toast is part of the sheet** (T). Undo and Close each acted once and the sheet stayed open, and
   Tab went from the sheet's last control to the toast's Undo (decision 6 as written). Being part of the sheet, a drag
   down that starts on a toast drags the sheet, which closed (T; the card's own swipe is sideways).
7. **Escape on a focused toast closes the form or the screen behind it as well** (T for the press being unused, S for
   what a window does with it). The card closes on the key's release (`closeOnEscape`, `KeyUp`) and does not use the
   press. Inside the modal scenes' Escape box (`AppModalSceneStrategy`, ADR 0004) the press became a back and the sheet
   closed with the toast (T). Beside the box the test's sheet stayed open, but the press reached the top of the sheet's
   content unused (T), and desktop's window turns an unused Escape press into a back (`ComposeSceneMediator.desktop.kt`:
   `navigationEventInput.onKeyEvent` after `scene.sendKeyEvent`; S), which a sheet and a dialog take as a dismissal
   (`Dialog.skiko.kt` registers a back handler). So in a window the sheet would close too, and with no modal open
   Escape on a focused toast would go back one screen. Where the host sits does not fix this; only the card using the
   press does, which changes behaviour (open question 1).
8. **One host at a time: a sketch of the slot** (T). A test-only list of open modals, each container registering
   while composed (a `DisposableEffect`) and drawing the slot only while last, the window drawing it while the list is
   empty. Through a sheet, a dialog over it, and both closing, frame by frame, there were never two hosts. Opening a
   modal left no frame without a host; closing one left exactly one frame with none, because the closing modal's host
   leaves with it before the modal below reads that it is now on top. Planted: a slot that always draws ended with two
   hosts and failed.
9. **The timer and a pause survive the move** (T). With the real `ToastCenter`, a plain toast moved from one parent
   to another after 3 seconds left at 4 seconds, not 7; an action toast paused by focus, then moved, timed out after
   the move. Planted: a card that never releases its pause on leaving the screen failed the second test.
10. **Insets inside an Android dialog read as zero** (S). `ModalDialogContainer` passes
    `DialogProperties(usePlatformDefaultWidth = false)`, and the Android dialog's `decorFitsSystemWindows` defaults to
    `true` (`AndroidDialog.android.kt`), so its decor view takes the system bars and the keyboard and Compose's
    `WindowInsets` inside it are empty. Decision 3's "measured in the dialog's layer" cannot give rule 10 (S604) its
    keyboard on Android. The sheet's window sets `decorFitsSystemWindows` to `false` (`ModalBottomSheet.android.kt`),
    so insets inside a sheet are real. Whether the activity's window still sees the keyboard while a dialog's window
    has focus is D.
11. **Where an Android popup lands over a dialog** (S, then D). For a popup that is not nested in another popup,
    Android gives the position provider the parent's bounds relative to the dialog's own window and applies the
    result relative to that window, but the window size it passes is the visible display frame
    (`AndroidPopup.android.kt`, `updatePosition` and `getDisplayBounds`). The dialog's window is as tall as the dialog
    and centred, so "the window's height less the stack" measured from the dialog window's top is not the screen's
    bottom. The JVM placed the popup correctly because a desktop layer's coordinates are the window's. How to place it
    on Android (from the parent's bounds, or from the dialog window's offset) is D, for the plan's first device step.

Not shown here, all D: touch on Android and iOS; screen readers announcing a toast again when the host changes window;
whether a popup over an Android dialog sits above or under the keyboard's window; where it lands (finding 11).

Options for the mechanism (the brief's two candidates are the first two):

- **A. One host, moved by a slot to the topmost modal** (decisions 1 to 7, corrected below). Over a sheet, in the
  sheet's content at the form's size; over a dialog, in a popup composed in the dialog's content, as large as the
  stack. "A host inside each modal fed from the same `ToastCenter`, with only the topmost drawing" is this option: in
  Compose the slot is how each container draws the one host. Evidence: findings 1 to 6, 8 and 9 (T on desktop's scene,
  S on Android and iOS). Cost: the slot, two placements of `AppToastHost`, the corrections below. No dependency.
- **B. A separate popup layer for the toasts.** Composed from the window's content it is attached before any modal
  and stays under its scrim (finding 2); to be above, it must be composed inside the top modal, which is A over a
  dialog. Used over a sheet as well, it puts the toasts outside the sheet, where the design does not (hand-off 2.3),
  and takes the keyboard away there (finding 5). Rejected as the whole mechanism; it is A's dialog placement.
- **C. Platform layers**: Android's `WindowManager` with the top window's token, or desktop's `compose.layers.type`
  set to windows. No dependency, more platform code, and on desktop it changes how every dialog and popup is drawn.
  Not needed by the evidence; kept as the fallback if a device check of A fails.
- **D. The dialog drawn as large as the window, with the host in its content.** The keyboard would reach the toast
  (S601 gone) and finding 11 would go, but it gives up the platform dialog's size, scrim and motion (d30), which
  presses on UI-17. Kept as a fallback.
- **E. Leave toasts under the scrim** on a platform that fails, against S537.

Recommendation: **A**, with these corrections to the decisions above, for the plan to build once the owner accepts:

- Decision 2, corrected (S653): over a sheet the host is laid over the form at the form's own size and never makes
  the sheet taller (finding 4).
- Decision 3, corrected (S651): the popup over a dialog holds the stack only (finding 3). The space for the system
  bars and the keyboard is read at the window root, as the host reads it today, and passed through the slot, not
  measured in the dialog's layer (finding 10). Its position on Android is the plan's first device step (finding 11).
- Decision 6, corrected (S652): over a dialog the toasts take no focus in their popup, so a tap leaves no focus that
  pauses a timer (finding 5); taps work as before and the keyboard still does not reach them (S601).
- New for the plan: a test row that no frame passes without the host when a modal closes; finding 8 shows one with
  the sketch. If the plan cannot remove it, it goes back to the owner with what it looks like on a device.

The spike's tests stay as library-behaviour tests (S650) until the plan replaces them with tests of the real slot.

Open for the owner (PROC-01):

1. Escape on a focused toast (finding 7): today the card closes on the key's release and leaves the press, which a
   desktop window turns into a back: with a sheet or dialog open it closes the modal too (a changed form asks first),
   and with none it goes back one screen. This is against stack rule 15 ("Escape closes the toast that has focus") and
   decision 6 ("Escape closes the toast, not the sheet"). Recommended: the card uses the press as well, so Escape only
   closes the toast; checked by the owner on desktop, where it was read in the source and not seen.
2. Over a sheet the toasts are part of the sheet (finding 6): they move with it when it is dragged, a drag down that
   starts on a toast drags the sheet and can close it, and when the sheet closes they slide down with it before the
   window draws them again. Recommended: accept, as the hand-off puts them inside the sheet.

Design check (PROC-03), the corrections:

- Patterns: none new; the slot is still Compose's own idiom, and a popup is the platform's layer for "above this
  modal". The corrections narrow the popup and the sheet overlay and move a read; they add no type.
- SOLID: single responsibility holds better with the insets read once at the window root and handed down, not read
  again per layer. Dependency inversion unchanged: the modals draw a slot, not toasts.
- Clean Architecture: unchanged; everything stays in `core:designsystem` and `:composeApp`, with `core:toast`'s
  contract as it is.

### Option C spiked: a toast layer on the platform window (owner's request, 2026-12-17; Proposed)

The owner asked for option C to be spiked before choosing: one host attached to the platform window, above every
sheet and dialog, as the owner has built before (on Android, a window on the main activity). Graded as above (T, S,
D). No production code; no dependency (Robolectric is not in the catalogue, so Android was read, not run).

What each platform offers:

- **Desktop** (T). By default Compose draws every dialog and popup as a layer on the window's one canvas, hit-tested
  from the last attached (finding 1). A top layer for the toasts is a popup composed in the window's content; it is
  above a modal only if it is attached after it. Attached again each time a modal opens or closes (a key on the list
  of open modals), it took its taps over a dialog and over a sheet, a tap outside it still closed the dialog, and
  frame by frame through a sheet, a dialog over it and both closing there was always exactly one host and no frame
  without one. Planted: the same layer not attached again went under the scrim and failed. The `compose.layers.type`
  setting only changes what each layer is drawn on (`OnSameCanvas`, `OnComponent`, `OnWindow`;
  `ComposeFeatureFlags.desktop.kt`); layers still stack in the order they are attached, so it does not help (S). A
  separate undecorated, always-on-top window owned by the main window would be above the one canvas without being
  attached again, but whether its clear pixels pass clicks through, and whether it keeps focus away, differs by
  operating system, and it must follow the main window's moves and size (D; a test has no window).
- **Android** (S, then D). The documented window types allow three things without a permission. A sub-window
  (`TYPE_APPLICATION_PANEL` and the like) is "kept next to its attached window in Z-order"
  (`WindowManager.java`): attached to the activity's window it is under every dialog window, and attached to the top
  dialog's window it is option A's popup. A second application window (`TYPE_APPLICATION`) with the activity's token
  is ordered among the activity's windows, dialogs included; by the order they were added, as far as the public
  sources say (the window manager's own ordering code is not in the SDK, so D). So a toast window added after a
  dialog is above it, and a dialog opened after it covers it: the window must be removed and added again whenever a
  sheet or dialog opens, which needs the same list of open modals as A, and its Compose content must outlive that
  (the view-tree owners set by hand and a composition strategy that does not dispose on detach). `TYPE_TOAST` is
  deprecated for apps and `TYPE_APPLICATION_OVERLAY` needs a permission (rejected above). The window would be
  `FLAG_NOT_FOCUSABLE` (which brings `FLAG_NOT_TOUCH_MODAL`, so touches outside it go to the window below) and as
  large as the stack. A window that is not focusable is "Z-ordered on top of the input method" and can cover the
  keyboard unless `FLAG_ALT_FOCUSABLE_IM` is set (`WindowManager.java`), so placing it above an open keyboard needs
  its own insets read (D). A window added when a toast is shown is above any modal already open, which fits the
  owner's earlier build; a toast already open when a modal opens is the case that needs adding it again.
- **iOS** (S, then D). Compose puts its dialog and popup layers in a full-screen view inside the app's own window
  (`ComposeLayersViewController.ios.kt`, `layersContainerView`), so a second `UIWindow` in the same scene at a higher
  `windowLevel` is above them all without being added again. It needs a second `ComposeUIViewController` (a second
  Compose scene, so the theme, language and density are provided again), a `UIWindow` subclass that returns no view
  from `hitTest` outside the toasts (Compose's own pass-through, `transparentForTouches`, is internal), and never
  being made key, so focus stays in the app's window. The keyboard's window is above it, so the toasts must sit
  above the keyboard from their own insets (D). Whether VoiceOver offers a second window while a Compose dialog is
  open is D.

Shared by C on every platform (T on desktop): the layer takes no keys. With no modal open, Tab from the window's
content never reached a toast in it, where today's host is in the Tab order (stack rule 15). So C keeps the keyboard
only as a hybrid: the host in the window's content while no modal is open, and in the top layer while one is, which
moves the host as A does (finding 9 covers the timer and pause for both). Over a sheet the top layer sits at the
window's bottom and covered the sheet's bottom row, where the hand-off puts the buttons (T); keeping the hand-off's
place (8dp above the button row) means the sheet reporting its footer's position to the top layer.

A against C (C as the hybrid above):

| Point | A: the top modal draws the host | C: a layer on the platform window |
|---|---|---|
| One stack, room (S604, keyboard) | One host. Over a sheet room is the sheet's content above the button row, as rule 10 says; over a dialog the window's, from insets read at the window root (S651) | One host. Room is always the window's; rule 10's "over a sheet" changes unless the sheet reports its size. Android and iOS read the keyboard in their own window (D) |
| Timers, focus (S601) | Timer and pause survive the move (T). Over a sheet the keyboard reaches toasts; over a dialog not (S601), toasts take no focus (S652) | The same move. Over any modal the keyboard never reaches toasts: S601 widens to sheets |
| Touch | A tap on a toast is the toast's, outside goes to the modal (T desktop, S Android and iOS) | The same (T desktop); Android by `FLAG_NOT_TOUCH_MODAL` (S); iOS by a `hitTest` override (S) |
| Sheet dragged or closed | Toasts ride with the sheet; a drag down from a toast drags the sheet (T; open question 2) | Toasts stay put at the window's bottom, over the sheet's footer, unless the footer's place is passed up |
| Escape (rule 15) | Over a sheet Escape reaches a focused toast; the unused press still closes the modal in a desktop window (open question 1) | Toasts are never focused under a modal, so Escape always goes to the modal; open question 1 still applies with no modal |
| Accessibility | Over a sheet the toasts are in the sheet's order; over a dialog a popup layer or window (D) | Always a separate window or layer while a modal is open; TalkBack and VoiceOver reaching it is D |
| Platform code | None: common code in `core:designsystem` (the slot, two placements) | Android: a window, its view-tree owners and adding it again; iOS: a second window and Compose scene and a `UIWindow` subclass; desktop: the re-attached layer (common) or an owned window. Plus the list of open modals, as in A |
| Frames | One frame without a host when a modal closes (sketch, T) | None on desktop (T); adding an Android window again may blink (D) |
| Risk | Android popup position over a dialog (finding 11) and insets (finding 10) | Android window ordering is not in the public sources, and a dialog opened while the window is not added again covers the toasts; iOS's second scene and VoiceOver; three platform builds to keep working |

Recommendation: **A**, unchanged. C buys toasts that stay put while a sheet moves and, on iOS, a layer above
Compose's whatever the order. It costs code on every platform, still needs A's list of open modals, and either moves
the host as A does or drops the keyboard's reach of toasts altogether. Over a sheet it also covers the buttons the
hand-off keeps clear, unless the sheet reports its footer. Choose C if the owner prefers toasts that stay put while
the sheet moves, or if A's Android device checks fail. On Android, C's window is then the fallback for a dialog only.

Device checks still open:

- A: Android, where the popup lands over a dialog (finding 11) and whether the keyboard's inset is seen while a
  dialog has focus (finding 10); touch on Android and iOS; a screen reader on each platform, a toast not announced
  again when the host moves; the frame without a host when a modal closes.
- C: Android, that a `TYPE_APPLICATION` window added after a dialog is above it and one added before is under it, that
  adding it again does not blink, and where it sits with the keyboard open; iOS, a second window above a Compose
  dialog, touches passing through it, the keyboard and VoiceOver; desktop, if an owned window is used, click pass-
  through and focus on Windows, macOS and Linux.

### Option A′ spiked: one app-level stack that never moves (owner's request, 2026-12-17; Proposed)

The owner's words: toasts are "top app level, not screen level... like the main activity or the composeApp", and "the
user shouldn't see the toasts moving, it should be the same toasts". A toast shown on a screen stays when a dialog
opens over it, one sent while the dialog is open stays when it closes, and nothing moves, jumps, enters again or
blinks when a modal opens or closes or while a sheet is dragged.

A′: the state stays where it is, in `ToastCenter` at the app's root (decision 2 of this ADR). Every open surface (the
window, each sheet and each dialog) composes the same stack in a popup that takes no focus, as large as the stack and
pinned to the same window coordinates (the window's bottom, from the insets read at the root, S651). Only the topmost
surface shows it, and that choice is made when drawing, not when composing: the surface below keeps its copy composed
but hidden, so when the top surface closes, the one below draws in that same frame. Sheets get the popup too, not
their content, so the toasts do not ride with a dragged sheet.

What ran: `AppLevelToastSpikeTest` (`core:designsystem` `commonTest`, 5 tests, JVM, all passing), with real
`ModalSheetContainer`, `ModalDialogContainer` and `AppToast`, and a test-only list of open surfaces. Graded as above.

1. **The same place throughout** (T). The toast shown by the top surface had the same window bounds on the window,
   over a sheet, over a dialog over the sheet, and after each closed.
2. **A dragged sheet leaves it where it is** (T). With a finger down on the sheet and moved 150 pixels, the sheet
   moved and the toast's bounds did not.
3. **Every frame shows it exactly once** (T). Frame by frame through the sheet opening, the dialog opening, the dialog
   closing and the sheet closing, each redrawn frame drew the toast in exactly one surface, never none and never two,
   handed on in one frame each time (window, sheet, dialog, sheet, window): the surface that registered on top in a
   frame's apply step already drew in that frame's draw, and the one below drew in the frame the top one left.
   Planted: the same sketch choosing the surface when composing (option A's way) showed frames drawing the toast
   nowhere, on opening as on closing, and failed.
4. **Taps** (T). A tap on Undo in the sheet's popup acted once and the sheet stayed open; over a dialog this is
   finding 1. The hidden copies sit in surfaces below the top modal's layer, so they get no taps.
5. **Room** (T). Content inside a surface's popup is given the window's height, so room (S604) is measured against
   the window, with the keyboard from the root (S651), the same on every surface.
6. **Timers** (S, from tests above). Nothing moves, so nothing restarts: `shown` is idempotent in `ToastCenter`, so
   the copies a surface composes when it opens do not restart a timer, and a copy composed while toasts are already
   visible draws them in place without their entry motion (S625). A press or hover can only reach the shown copy;
   the popups take no focus (S652), so there is no focus pause.
7. **Keyboard** (T for the layer, finding 5 and C's Tab test). The popups take no keys. With no modal open the
   window's surface can be the window's own content, at the same coordinates, so Tab and Escape reach the toasts as
   today; with any modal open they do not: S601 ("over a dialog") widens to sheets.
8. **Android** (S, then D). Over a sheet: the sheet's dialog window is full-screen with `decorFitsSystemWindows`
   off (`ModalBottomSheet.android.kt`), so a popup placed from the window size it is given lands where the
   activity's would. Over a dialog: Android places a popup relative to the dialog's own window, which is as tall as
   the dialog and centred, while the size it gives is the display's (finding 11), so the same formula lands lower by
   the dialog window's offset. The popup must add that offset (read from the view's place on screen, platform code
   behind an interface, KMP-02), or the dialog's window be made full-screen. That it then lands on the same pixels
   is D.
9. **iOS** (S). Compose's layers are in one full-screen view inside the app's window
   (`ComposeLayersViewController.ios.kt`), so a popup's window coordinates are the same on every surface. D: seen on
   a device.
10. **What the hidden copies cost** (S; for the plan). Each surface below the top keeps a composed copy, so the
    plan must keep those copies out of the semantics tree (else a screen reader finds two or three stacks and each
    live region may speak), out of room reports (only the shown copy reports) and out of the timer's expiry (the
    store ignores a second expiry, so only cost). With at most two modals open, that is at most three copies of at
    most three toasts.

The trade-off: over a sheet the stack sits at the window's bottom, where the sheet's button row is (T, C's sheet
test), so a toast can cover "Save". Options for the owner:

- **(a) Accept it.** Toasts are short and can be closed; Error and Undo stay until closed, so they can sit on "Save"
  until the user closes them.
- **(b) The sheet makes room.** While a sheet is on top and toasts are shown, the sheet adds space under its button
  row as tall as the stack, so the buttons sit above the toasts. The toasts never move; the sheet grows and shrinks
  with the stack (an exception to stack rule 11, "the stack never pushes content", for sheets only).
- **(c) Toasts at the top of the window, app-wide.** No modal footer, pill or keyboard is in the way and nothing
  ever moves; it changes the hand-off's placement (toasts at the bottom, 17-b10) for every screen.
- **(d) Lift the stack above the sheet's footer while a sheet is open.** Keeps the buttons clear, but the toasts move
  when a sheet opens and closes, against the owner's rule.

A, A′ and C:

| Point | A: the top modal draws the host | A′: every surface draws one pinned stack, the top shows it | C: a layer on the platform window |
|---|---|---|---|
| Moves or blinks | Moves into the sheet and rides with it; one frame without toasts on close | Never moves; no frame without or with two (T) | Never moves on iOS; desktop no frame lost (T); Android re-adding may blink (D) |
| One stack, room (S604) | Over a sheet against the sheet | Always against the window, keyboard from the root (T) | Always against the window |
| Timers, focus (S601) | Carry over (T); keyboard reaches toasts over a sheet | Nothing moves (S); keyboard reaches toasts with no modal, not over a sheet or dialog | As A′ if hybrid; none at all if pure C |
| Touch | T desktop, S Android and iOS | Same (T desktop) | T desktop; Android and iOS S |
| Sheet dragged or closed | Rides with it | Stays put (T) | Stays put |
| Sheet's buttons | Toasts above the button row, as the hand-off | Covered unless (b) or (c) | Covered unless the sheet reports its footer |
| Escape (rule 15) | Open question 1 | Open question 1; under a modal Escape goes to the modal | As A′ |
| Accessibility | One copy | Hidden copies must leave the semantics tree (plan); a separate layer under a modal (D) | A separate window under a modal (D) |
| Platform code | None | None, but Android's dialog offset (finding 8) | On every platform |
| Risk | Android dialog placement and insets | Android dialog offset; hidden copies' semantics | Android ordering not public; iOS second scene |

Recommendation: **A′**. It is what the owner described: one app-level stack whose toasts stay the same toasts in the
same place whatever opens or closes over them, proven frame by frame on desktop, in common code, with one platform
read (Android's dialog offset). It replaces A (decisions 1, 2 and 6 of this amendment: the host no longer moves into
the sheet's content, and the keyboard no longer reaches toasts over a sheet) and makes C unnecessary. The corrections
S651 and S652 stand; S653 (the host at the form's size inside the sheet) is not needed under A′.

Device checks for A′: Android, that the popup over a dialog with the offset lands on the same pixels as the window's
toasts, and over a sheet without it; that a hidden copy is never seen or heard (TalkBack, VoiceOver, a desktop
screen reader); touch over a sheet and a dialog on Android and iOS; the keyboard's inset over a dialog on Android
(finding 10).

Open for the owner (PROC-01), in place of the questions above:

1. Escape on a focused toast (finding 7), unchanged.
2. The sheet's buttons under the toasts: (a), (b), (c) or (d) above. Recommended: (b).
3. Under A′ the keyboard cannot reach toasts while a sheet is open either (S601 covered dialogs only). Recommended:
   accept, as for dialogs.

### Accepted: option A′ (owner, 2026-12-17)

The owner accepted A′ and answered the three questions (S656 to S659). These decisions replace decisions 1 to 7 of
this amendment, its corrections S653 and the open questions above; the rest above stays as the record of how the
choice was made. S651 (insets read at the window root) and S652 (no focus over a modal; how, S664) stand.

1. **One store, one stack, drawn by every surface, shown by the top one** (S656). `ToastCenter` stays the one store
   above the screens (decision 2 of this ADR) and `ToastHost` the one host, in the window. The window draws the stack
   in its own content, as before; each open sheet and dialog also draws it, in a popup that takes no focus and is as
   large as the stack. Only the topmost open surface shows it, and that is decided when drawing, so the hand-off
   from one surface to the next leaves no frame without the toasts (A′ finding 3; S660). "Topmost" is by nesting:
   each sheet's and dialog's content reads the layer one level deeper, so a dialog opened in a sheet is above it even
   when both are composed in the same pass (PROC-08); of surfaces as deep, the last opened is on top. The
   copies of the surfaces below are hidden: they draw nothing, they are cleared from the semantics tree, they take no
   pointer (they sit under the top modal's layer) and they report no room.
2. **The same place on every surface.** The window's copy keeps today's placement (stack rules 11 and 12: the pill,
   the rail, the keyboard, the window size). Each popup copy takes the place and width the window's copy has on the
   screen and is placed from its anchor: the anchor's place in its own window plus the window's stack's place less
   the anchor's place on the screen (S665), so on Android a popup in a dialog's window lands where the window's
   stack is (A′ finding 8). This is common code (`onScreen` and `toastPopupOffset` in `AppToastLayer.kt`), with no
   platform code.
   The toasts never move when a sheet or dialog opens or closes, or while a sheet is dragged.
3. **Room** (S604) is measured by the window's copy only, against the window, with the keyboard read at the root
   (stack rule 10, changed below).
4. **Sheets' buttons** (owner, S657). Toasts may cover a sheet's button row. Owner: they only would with three
   toasts, and any toast that closes makes room. Nothing pads or lifts.
5. **Escape** (owner, S658). Escape does not close a toast. A focused toast leaves the key to what is around it: the
   sheet, the dialog, or the back. Stack rule 15 is changed below; `ToastEnd.Closed` is the close button or a swipe.
6. **The keyboard** (owner, S659). While a sheet or dialog is open, Tab does not reach the toasts; a pointer or a
   finger does. S601 is widened from dialogs to sheets. With nothing open, the window's toasts are in the Tab order as
   before.
7. **Where the code goes.** `core:designsystem` owns the layer: `AppToastLayer`, put around the window's content by
   `:composeApp`, holds the list of open surfaces and the window copy's stack and place; `AppToastHost` publishes them;
   `ModalSheetContainer` and `ModalDialogContainer` draw the popup copy. `core:designsystem` still does not know
   `core:toast`, and `core:toast`'s public contract does not change. The new composition local joins detekt's
   allowlist (ADR 0009).

How it was built (lane `toast`, 2026-12-17; integrator's choices S660 to S665): a surface shows the toasts from the
first frame its copy has drawn (S660); a closing dialog's exit dims them briefly (S661); focus left in the window's
hidden toasts is cleared so their time runs again (S662); a copy made mid-motion draws the toasts as they are (S663);
the popup's not being focusable is what keeps the keyboard out (S664, in place of S652's `canFocus = false`); and the
popup is placed from its anchor (S665).

Design check (PROC-03):

- Patterns: one source of state drawn by several views (Observer through snapshot state); the window's host
  publishes, each surface's copy is a projection of it. No Mediator object: the layer is a plain holder in a local.
- SOLID: `AppToastLayer` and the containers know nothing of `core:toast`, which still sees only `AppToastHost`
  (dependency inversion); the layer does one thing, which copy shows and where (single responsibility).
- Clean Architecture: UI only, all in `core:designsystem` and the app's root; no store, rule or platform code changes.

Device checks are in `UNVERIFIED.md`.

### Accepted: a menu is a surface of the layer (ADR 0004, amendment of 2026-12-17; owner, 2026-12-17)

Accepted by the owner with that amendment; built in lane `app` on 2026-12-17 (ADR 0004, "As built"). The design and its tests are in ADR 0004. A menu (`ModalMenuContainer`, Material's `DropdownMenu`) draws
the copy and nests the layer as a sheet and a dialog do: depth 1 for the person switcher's menu, one deeper for a
menu opened inside a sheet or dialog. It has no scrim, but its popup takes every press outside it, so without the
copy a press on a toast would only close the menu. Decision 6 (S659) reaches menus too (owner, 2026-12-17, S720):
while one is open, Tab does not reach the toasts. On Android the copy is a popup inside
the menu's popup, which finding 11 does not cover, and whether a touch on it also closes the menu is not known: both
are device checks listed there.

## Amendment: toasts stack (owner, 2026-12-13, S600; accepted, owner, 2026-12-13/14)

Sources: the owner's answer of 2026-12-13 (S600): "Several toasts are shown at once, like an array: the first one
sits at the bottom and newer ones stack on top of it. At most 3 are visible. A 4th or later toast waits and appears
when a visible one ends." It replaces the one-at-a-time and pushed-aside behaviour of decision 3 and of 17-b6.
UI-11 and 17-b3 (the undo offer) are not changed by it. The rest below is the architect's working out; S602, S603,
S605, S606, S609 and S626 are logged for the owner's review in `docs/DECISIONS-TO-REVIEW.md`; S604 and S608 are the
owner's.

Decision, the queue (it stays pure and total, decision 3; every rule is a row of its table test):

1. **Two lists.** `visible`, at most three, in the order the toasts were shown; and `waiting`, in the order they
   were sent. The two places (plain and action), a newer action toast taking the place, and the pushed-aside state
   are gone: a toast that has been shown never goes back to waiting. `ToastSlot` and the step that makes an entry
   unseen are removed. S17 (an Error takes the action place) and S19 (an undo offer pushed aside waits and returns)
   no longer apply.
2. **Sending, and the order of waiting** (owner, 2026-12-13, S608, replacing S607). A new toast joins the waiting
   list, and rule 3 then brings it forward at once when it can show. The waiting list has two groups: undo offers
   and Error toasts first, every other toast after them, each group in send order. So an undo offer or an Error sent
   while the stack is full is the next to show, after any undo offer or Error already waiting. It does not push a
   visible toast out. "Every other toast" includes an Info, Warning or Offline toast with an action: the owner named
   undo offers and Errors.
3. **Coming forward: one rule, run after every step.** After every change of the queue (a toast sent, a repeat, an
   end of any kind, a person switch, the host's report on room): while fewer than three are visible and the stack
   has room (rule 10), or while none is visible, the toast at the front of the waiting list comes forward, as the
   newest, at the top. Nothing else makes a toast visible. A toast that comes forward changes the stack, which makes
   room unknown until the host reports on that stack (rule 10), and unknown is not room, so a step brings at most
   one toast forward: the stack is measured with the new toast before the next one may come. An empty stack always
   admits one, whatever is known about room.
   The host's report, such as "room returned" when the keyboard closes, is a step like any other, so the same rule
   runs and the next waiting toast follows. Within one step the order is: the change, then coming forward, then the
   waiting list's limit (rule 9), so a toast that can show at once is never counted as waiting.
4. **Ending.** A toast that ends leaves its list; the others keep their order and close up, wherever in the stack
   it was. In the stack the order is the order shown, so a toast that waited at the front can sit above toasts sent
   after it.
5. **Timers are per toast** (integrator's choice, S605). Each visible toast's time starts when the host has put it
   on screen (decision 5 of this ADR) and runs, pauses and ends by itself; a press, hover or focus pauses that toast
   only. A waiting toast has no timer. Error and Undo stay until closed, so three of them hold the stack until the
   user closes one.
6. **A repeat stays one toast, in its place.** Same kind, same message and the same "has an action or not": a
   repeat of a visible toast restarts its timer and takes the newer callbacks without moving it in the stack; a
   repeat of a waiting toast leaves it where it waits. Both senders hold the one handle (`awaitEnded` decision 4).
   With no places left, "has an action or not" replaces "place", and that is a change (integrator's choice, S626):
   under S17 an Error without an action took the action place, so `Error(msg)` then `Error(msg, retry)` was one
   toast; now it is two.
7. **One undo offer, as before; replacing it is one step** (UI-11, 17-b3, S21; the step is an integrator's choice,
   S609). A newer undo offer ends the older one, visible or waiting, with `Removed`; its removal stands, and the
   stack closes up. In the same step the new offer, a new toast with its own handle, enters as any new undo offer
   does (rule 2): it joins the back of the waiting list's first group, and rule 3 then runs once, for the whole step.
   So it goes on top of the stack when there is a place, room and no undo offer or Error waiting before it (S600:
   newer toasts on top), and otherwise it waits behind them (S608: send order in the group). Nothing comes forward
   between the older offer's end and the new one's entry. At most one undo offer exists, so there is never more
   than one to replace.
8. **Person switch, as before.** `endUndoOffer()` ends the undo offer, visible or waiting, with `Removed`; the
   other toasts stay and close up, and rule 3 runs.
9. **The waiting list's limit** (S18, with what the stack changes). At most three wait. When a step leaves more
   than three waiting, the oldest waiting toast, by send order, that has no action and hides by itself is dropped
   with `Removed`, and again until three wait or none of that kind is left. A toast that stays, an undo offer or a
   toast with an action is never dropped, so more than three may wait when only those wait. Any new toast can cause
   the drop, whatever its kind: an undo offer or an Error that joins the front can drop a plain toast sent before
   it. The new toast can also be the one dropped, when it is the only waiting toast that can be: it then ends
   `Removed` without having been shown, and its handle says `Ended`. The front group is never dropped from, because
   an undo offer and an Error stay until closed. `ToastEnd` keeps its five values and `ToastStatus` its three;
   `Waiting` now only means "not shown yet".
10. **Room** (owner, 2026-12-14, S604). Three is the most, not a promise. Room is one
    of three values in the queue: yes, no or unknown. It is known only for the stack it was measured on. The queue
    keeps a counter that goes up on every change of the visible list (a toast comes forward, a toast ends), and
    every such change makes room unknown. The host reports yes or no each time it has laid the stack out, with the
    counter of the stack it measured, as it already tells the store when a toast is on screen; a report whose
    counter is not the queue's current one is for an old stack and is ignored. There is room while the stack is no
    taller than half of the space left once the top inset and the bottom inset are taken away; the bottom inset
    includes the open keyboard (owner, 2026-12-14). Over a sheet or dialog it is the window's too (A′, owner, 2026-12-17).
    When the keyboard opens or closes, the host reports again, with the counter as before, so a toast that waited
    for the keyboard to close comes forward. Only yes lets a toast come forward beside others, and that yes was
    measured with every visible toast in it. The stack can therefore pass half by one toast, the one let in on that
    yes, and never by more; a visible toast is never sent back when room is lost.
    Rows for `ToastQueueTest`: an empty stack admits one with room unknown and with no room; a second toast does not
    come forward until the host reports yes for the current stack; one report of yes brings one toast forward, not
    two; a report for an old stack is ignored (yes for two toasts, arriving after a third came forward, brings no
    fourth); an end makes room unknown, and nothing comes forward beside others until the report for the new
    stack; a report of yes with nothing waiting changes nothing but the value.

Decision, the layout (`core:designsystem`; `DESIGN_SYSTEM.md` section 11 is updated):

11. **Geometry.** A column that grows upwards. The oldest toast is at the bottom, nearest the pill, the keyboard or
    the inset, at the place the single toast has today; each newer one is 8dp above the one before (the gap the
    two toasts had). Every toast keeps its own width rule and its own height. The stack never pushes content.
12. **200% text on a phone, and Compact density.** No toast gets a fixed height or a cut message (A11Y-05). Large
    text makes each toast taller, so rule 10 shows two or one instead of three and the rest wait. At Compact density
    the toasts are 44dp at least and three fit in any window the app supports; every toast has its close button
    there (owner, 2026-12-07), and the stack is centred beside the rail, 24dp from the bottom.
13. **Over a sheet and a dialog** (the layer amendment, as accepted: A′, owner, 2026-12-17). The stack stays where
    it is without them, drawn above the scrim by the top sheet or dialog; it may cover the lower part of a tall
    dialog or a sheet's button row (S657).
14. **Motion.** A toast that ends leaves as today (16dp slide and fade); the toasts above it move down to close the
    gap with the design system's spatial motion; a toast that becomes visible enters at the top as today. With
    reduced motion the leaving and entering toasts only fade and the others take their new place at once
    (A11Y-06). All of it goes through the `core:designsystem` motion wrapper.
15. **Screen readers and focus** (integrator's choice, S606). Each toast is its own polite live region and is
    announced once, when it
    becomes visible, so toasts are announced in the order they are shown; a waiting toast is silent, and closing up
    announces nothing. Tab and a screen reader's own order go through the stack as it is drawn, from the top (newest)
    to the bottom (oldest), and inside a toast as today (the action, then Close). Escape does not close a toast
    (owner, 2026-12-17, S658): it goes to the sheet, the dialog or the back. When the focused toast ends, focus goes to the toast below it, else the one above, else it
    leaves the stack as today. No toast takes focus by appearing.
16. **Material 3** (UI-17). Material has no stack of cards; the stack is layout only, a column of the same
    `AppToast` cards (`OutlinedCard`). Nothing Material provides is rebuilt.

Options rejected:

- The current model, one plain and one action toast with displacement: the owner replaced it (S600). It also needed
  two places, a step that sends a shown toast back to waiting, and a handle that could show twice.
- A stack without a limit: on a phone it covers the screen.
- A newer undo offer stacked beside the older one: against UI-11 ("a newer undoable action replaces it"); it is the
  owner's rule and S600 does not mention it.
- Places kept inside the stack (staying toasts below, timed ones above): the owner asked for shown order, and a toast
  that moves when another kind arrives is harder to hit.
- One timer for the stack, or only the top toast timing: a toast under others would never time out, or the whole
  stack would leave at once.
- Three always, whatever the text size: at 200% three toasts with a keyboard open cover the form (rule 10).

Consequences:

- `ToastQueue`, its steps and `ToastQueueTest` are rewritten around the two lists; `ToastCenter`'s functions keep
  their names and gain the room report. `AppToastHost` draws a list where it had two slots. No feature changes:
  `Toaster`, `Toast` and `ToastHandle` are as the `awaitEnded` amendment leaves them.
- A toast that stays can keep later toasts waiting unseen. An undo offer or an Error waits at the front (S608), so
  it shows as soon as a place frees; it is not lost meanwhile (UI-11).
- The stack's rows in `UNVERIFIED.md` list what a JVM test cannot show.

Answered by the owner on 2026-12-13: the order of waiting (rule 2, S608). The first draft had every kind wait in
send order (S607).

Open for the owner (PROC-01):

- None left on the stack. Rule 10 was answered by the owner on 2026-12-14 (S604): yes to the half-height rule, and
  the keyboard counts, as rule 10 now says. Before that answer the measure left the keyboard out (S620's first
  version).

Design check (PROC-03), the stack against the single-toast model:

- Patterns: still State as a pure immutable value changed by steps. The stack is one ordered list with a limit, a
  plain queue; the old model was two fixed places with displacement, close to a small state machine per place. No
  Gang of Four pattern is needed, and one fewer state exists (pushed aside).
- SOLID: single responsibility is under pressure because "does it fit" is a layout fact the queue needs; the host
  reports it as one event and the rule stays in the pure step, as "shown" already does. Open/closed: a new kind of
  toast no longer needs a place assigned to it.
- Clean Architecture: no domain type or use case, as before. The module boundary holds: `core:designsystem` draws a
  list and measures, `core:toast` decides what is in it.

Built in lane `toast`, 2026-12-14, all but rule 13 (over a sheet or dialog), which waits for the layer amendment. The
queue's count of the visible list is `ToastQueue.stack`; `AppToastStack` carries the list and that count to
`AppToastHost`, which gives the count back with each report (it replaces `AppToastSlot`). The integrator's choices made
while building it are S620 to S626. Planted and reverted, each caught by a test: in the queue, the limit run before
coming forward, room ignored, a report for an old stack taken, undo offers and Errors waiting at the back, a step
between the older offer's end and the new one's entry, an end that leaves room known, toasts with an action dropped,
a repeat that ignores the action, a newer offer that leaves a waiting older one, an empty stack that admits nothing,
four visible, and a toast coming forward that leaves room known (`ToastQueueTest`); in the host, no room report, a
room test without the half, the leaving toast not closing its height, a shrink under reduced motion, focus not handed
on, focus handed above first, focus handed to the oldest instead of the nearest below, the stack drawn oldest on top,
toasts without their keys, toasts already visible entering again when the host is first drawn, (after the owner's
answer on S604) room that leaves the bottom inset and the keyboard out, and (after review) an entering toast that
slides under reduced motion, room that always fits (caught by the 200% text row), the close button left out at
Compact density, and Escape closing every toast in the stack (`ToastHostTest` in `core:designsystem` and
`core:toast`). The stack's own list of toasts is kept only once a composition is applied, so a composition that is
thrown away leaves it as it was; no test throws a composition away. Most plants ran one at a time; some ran in batches of two to four that each
failed different named tests.

## Design check

- Patterns: State as a pure immutable queue changed by steps (a reducer in spirit, without the screen Store, because
  it is one app-wide holder); Facade: `Toaster` is all a feature sees; one store above the screens through DI, not a
  global object.
- SOLID: features depend on `Toaster` only (dependency inversion), so the implementation behind it is replaceable;
  host-only operations are internal (interface segregation); each step is one rule (single responsibility).
- Clean Architecture: no domain layer, because the toast has no business rule beyond its own queue; the dependency
  points from `core:toast` to `core:designsystem`, never back.
