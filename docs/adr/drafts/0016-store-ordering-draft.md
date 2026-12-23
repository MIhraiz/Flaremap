# 0016 (draft): what `dispatch` promises about State

- Status: **Proposed, not accepted.** A draft for the owner; nothing here is a rule until it is accepted.
- Date: 2026-12-23
- Scope: the Store's contract in `core:mvi` only. Nothing about wording, data or what a screen offers.
- Amends, once accepted: ADR 0003 (`core:mvi` as built in C29), ADR 0004 (amendment of 2026-12-20, "Typing", and the
  addendum of 2026-12-22, "Typing at once"), ADR 0015 ("The Reducer decides whether the copy or the delete begins"),
  and the texts of MVI-07, MVI-09 and MVI-12 in `docs/standards.md`.

## Context

An intent's Processor can read State that does not yet hold a change the user made before it. Three reviews on
2026-12-23 found it, and the code now carries five local answers to the one fault:

| Where | Local answer | What it rests on |
|---|---|---|
| Check-in, `lane/checkin-duration` (13819dbf, not merged) | `yield()` before Save reads State | Every change taking exactly as many turns as Save, and first in, first out |
| Start error, `StartErrorProcessor.kt` (main) | `reduced()` (a `yield()`), a positive check of State, the question's intents `Concurrent` | First in, first out for "Cancel wins" (`UNVERIFIED.md`, SE9); the positive check holds in any order |
| Text fields, `core/ui` `InputSync` | Save is off, and checked again at the tap, while text is on its way | Nothing in the Store. Text only |
| Three editors' ViewModels (`reportedPending` in the illness, metric and person editors) | The ViewModel keeps the field's report itself, beside State | A second copy of one State field, for text only (ADR 0004, addendum of 2026-12-22) |
| Policies (`checkInPolicy`, `illnessEditorPolicy`, `startErrorPolicy`) | Form changes are `Concurrent`, not `Ordered`, "so that none is still waiting when it counts" | A turn count, written into each screen's comment |

## Diagnosis

Read from `Store.kt` at 4a2e6b42. The turn counts are read from the code, not run, and assume the main dispatcher runs
its work first in, first out. "Turn" is one block the main dispatcher runs.

`dispatch` does the policy's bookkeeping at once and then `work.launch`es the Processor, which the plain main dispatcher
posts. A partial is sent into the `outputs` channel; the reduce loop is a second coroutine that the send wakes, which is
posted again.

| Policy | Processor's first line runs | A partial it emits without suspending is in State |
|---|---|---|
| `Concurrent`, `Once`, `Latest` | turn 1 | turn 2 |
| `Ordered`, no unfinished earlier one | turn 2 (an inner `launch`) | turn 4 (inner results, then `outputs`, then the loop) |
| `Ordered` behind an unfinished one | turn 2 | after the earlier one ended, plus two turns |

What a later intent's Processor sees: it reads State in its own turn 1 (turn 2 for `Ordered`). So it never sees the
change of an intent dispatched in the same turn before it, and it does not see an `Ordered` change dispatched up to
three turns earlier. The reduce loop takes everything that is waiting in one turn, so the order of reductions is the
order of sends; that part is sound.

Two more facts from the code:

- `Once` takes its key inside `dispatch` and frees it when the Processor's flow ends, which is the turn before its last
  partial is reduced.
- Several events do land in one turn or ahead of posted work. On desktop each input event is its own turn, but work
  posted while handling one goes behind the input events that are already queued. On Android and iOS a late main thread
  handles the input that piled up before it returns to posted work (not verified on a device).

The check-in author's four claims were checked against the code and hold. Read for it: the Processor and Reducer on
main, the lane's change to the Processor, and in the lane's Reducer that `DurationChanged` and `DurationRestored` go
through the same "only while the form is editable" gate as the other changes:

1. Every check-in change is `Concurrent`, one partial, reduced in turn 2; Save reads in turn 1, so a change dispatched
   in the same turn is missing. With the lane's `yield()` both take two turns and the change wins by queue order only.
2. Save is `Once("save")`; the key is taken in `dispatch`, so a second tap starts no second save.
3. The `yield()` opens a second hole. An edit dispatched after Save but before Save's first turn is reduced before
   `Saving` (it is sent first), so the form takes it, while Save has read State without it. On success the sheet closes
   and the edit is gone. Without the `yield()` `Saving` is reduced first and `CheckInReducer` refuses the edit.
4. So two things are needed: what was dispatched before Save is in what it stores, and what comes after it is refused.

The other forms on main are exposed in the same way, and worse where they use `Ordered`:

- Person editor: accent, shape and relation are `Ordered(FORM_KEY)` (turn 4); Save is `Once(WRITE_KEY)` and reads in
  turn 1.
- Metric editor: type, direction and required are `Ordered(FORM_KEY)`; Save is `Once(ANSWER_KEY)`.
- Illness editor: colour, shape, a metric moved and required are `Concurrent` (turn 2); Save reads in turn 1.

A `yield()` in those Saves would not help the first two: the change needs three turns more, not one.

The main dispatchers, read in the kotlinx-coroutines 1.11.0 sources in the Gradle cache: Android posts with
`Handler.post` on an async handler, desktop with `SwingUtilities.invokeLater`, iOS with
`dispatch_async(dispatch_get_main_queue())`. Each queue is first in, first out as far as its platform says; no test of
ours shows it. On iOS a `delay` resumes from a run-loop timer and not through that queue, so on iOS the order of a
resumed delay against queued work is not the queue's order at all. Counting turns is therefore not a contract any of
the three gives.

## Decision

The Store gives the guarantee, for every screen, with no change to a feature's code:

> When `dispatch(intent)` returns, State holds every partial the intent's Processor emitted before it first suspended.
> A Processor's read of State and the reduction of a partial it emits right after are one stretch of the main thread
> with nothing between them.

From that the wanted property follows without any queue order: a Processor, at any line and in any turn, reads a State
that has the synchronous part of every intent dispatched before that line ran.

The parts:

1. **A partial is reduced when it is emitted.** The Store calls the Reducer in the collector of the Processor's flow,
   on the main thread, and no longer passes partials through a channel to a second coroutine. Effects keep their
   channel (MVI-10). The Reducer stays the only writer (MVI-05). The stretch rests on one invariant of the Store: its
   collector never suspends (the Reducer is synchronous and the effects channel is unlimited).
2. **`dispatch` starts the Processor in place.** It runs on the caller's stack to its first suspension
   (`CoroutineStart.UNDISPATCHED`, a stable API; no dependency is added). What it does after a suspension runs on the
   main dispatcher as now.
3. **`Ordered`** with no unfinished earlier intent of its key applies inside `dispatch` like the others. Behind an
   unfinished one its partials wait, as its policy says; this is the one stated exception to the guarantee. A form's
   change intents must therefore never share an `Ordered` key with work that suspends.
4. **`Once`** keeps its key at least as long as it does today. An intent that ends inside its own `dispatch` would free
   the key at once, and "taps in the same event act once" (more than ten screens and their tests) would break. So a key
   whose intent ended inside `dispatch` is freed in a later turn of the main dispatcher; one that ended later is freed
   when it ends. This is the only place a turn still counts, and it only ever ignores a repeated tap for longer, which
   is the safe side.
5. **`Latest`** means what it meant. Its bookkeeping must be complete before the new Processor's first line runs. Two
   dispatches of one key in one event now run the first one's start before cancelling it, as two dispatches a turn apart
   always did.
6. **Start intents keep a posted start.** The Store is built inside a ViewModel's constructor, during composition, and
   one test resolves the real Store on the test's own thread (`UNVERIFIED.md`, the crash banner's Store). Their
   bookkeeping is done at once and in order as now; their Processors start in the Store's first turn. A `dispatch`
   made before that turn is queued behind them and started in it, in order, so the start intents still go first as
   they do today (the shell's `SideEffect` in `App.kt` dispatches in the first composition). For that one window
   `dispatch` returns before its partials are reduced; no form has content to edit or save in it.
7. **Steps do not nest.** A `dispatch` that arrives while the Store is starting an intent or reducing is queued and
   started as soon as that step returns, in the order it came. In the app this cannot happen, because nothing collects
   State or effects on an immediate or unconfined dispatcher, and the Store's scope stays on the plain main dispatcher.
   The eager Store tests do reach it.
8. **A Reducer failure never surfaces in the Processor's `emit`.** It is handled as now: reported, State unchanged
   (MVI-08); under fail fast the Store stops and the failure goes to the scope's uncaught-exception handling, not
   through a Processor's `catch`.
9. **A stopped or cancelled Store starts nothing.** An undispatched start runs even in a cancelled scope, so `dispatch`
   checks first (NAV-05; `dispatchAfterCancelDoesNothing`).
10. **`dispatch` is called on the main thread.** This is already the rule (`Store.kt`, ADR 0003). It now carries more:
    off the main thread the Processor's start and the Reducer would run there.

What the guarantee does not cover, and each stays as it is:

- What a Processor emits after it first suspended. That is in State when it is emitted, not earlier.
- An `Ordered` intent behind an unfinished one (part 3).
- A `dispatch` made before the Store's first turn (part 6) or while a step runs (part 7): it is applied when that
  ends, in order.
- A Processor whose flow puts a buffer or another coroutine between its `emit` and the Store: `flowOn`, `buffer`,
  `channelFlow`, `callbackFlow`, a `...Latest` operator, or `combine` and `merge` as the outermost step. Nothing of it
  is reduced in `dispatch`, and its read and its partial are not one stretch. A search of the 24 Processors finds
  these only in flows that follow data (`combine` in the check-in, the person editor, Appearance and the settings
  list; `switchLatest` in the as-needed list) and in the stored data's export (`channelFlow`); none is a form change
  or the step that accepts a save. They were found by search, not each read.
- A change that is not a dispatch: a value a Processor follows in a flow (the start error's cause) reaches State when
  its collector next runs.
- Input the platform has not handed to the app yet.
- Text still in a field's pause. It has not been dispatched; UI-12 and `InputSync` stay.

## Options

"Both halves" are the check-in author's point 4: earlier changes are in what Save stores, and later ones are refused.

| Option | First half | Second half | On Android, iOS, Swing | Rules and tests | Cost | What can break |
|---|---|---|---|---|---|---|
| **Chosen: reduce at emission, start in `dispatch`** | Yes, by construction | Yes: read and `Saving` are one stretch | Same on all three and on a test dispatcher; needs no queue order | MVI-05 kept. MVI-07, MVI-09, MVI-12 gain a sentence. Tests that count turns or expect nothing to run before the scheduler moves need a look | One file in `core:mvi`, its harness tests; no feature must change | Parts 4 to 10 above |
| (a) narrow: only declared "immediate" partials or an `Immediate` policy reduce in `dispatch` | Yes, for intents declared so | Only if partials are also reduced at emission; otherwise an immediate edit overtakes a `Saving` still in the channel and the hole of claim 3 opens again | As chosen, for declared intents; the rest still rest on queue order | A new policy value; every screen re-sorts its intents; a forgotten one fails silently | `core:mvi` plus every form | The same fault again on the next form that picks the wrong value. Three lanes already picked three answers |
| (b) `settled()` a Processor awaits | Yes, where it is called | No | Sound if counted in `dispatch` | The Processor's signature changes (MVI-09, every Processor and test). "First outputs" has no meaning for an intent that suspends before it emits, as the delete does on the unlock | High | Forgetting the call stores stale data, silently |
| (c) UI edge only | Text: yes. A chip or a step would need its own copy of State in the UI to compare with, against MVI-01 | No | Sound for text | UI-12 as it is | A copy per input, per screen | Does nothing for the delete after an unlock, or for a navigation judged from State |
| (d) `Dispatchers.Main.immediate` | Yes when `dispatch` is called from a plain event handler; a `dispatch` made from inside a coroutine that an immediate dispatcher is running is queued | Partly: `Saving` is reduced when Save first suspends, not when it is emitted. Whether a partial is in State at the Processor's next line depends on how the Processor was resumed, so the delete's check after the unlock is not settled by it | All three have it (read in the sources) | The guarantee would live in `CommonModule`, not in the Store; `StoreHarness` uses a standard test dispatcher, so the tests would run another order than the app | One line | Hidden, and different between app and tests. `Once` loses "taps in one event act once" as in part 4, with no place to fix it |
| The author's "Save takes State from the step that reduces `Saving`" | No: earlier partials must still be ahead of `Saving`, which is turn counts again | Yes | As today | The Reducer would hand a value back, a new shape for every form | Per form | Half a fix |

The answer is not "(c) only, with a rule in `docs/standards.md`". (c) stays for text, where it is the right tool.

## The irreversible case: the start error's delete

"A withdrawal given before the unlock answers wins" has three kinds of withdrawal.

- **Cancel and the unticked box.** Covered by the decision, with nothing added. Each is one partial emitted without
  suspending, so it is in State when its `dispatch` returns. When the unlock answers, the Processor's next lines are
  one stretch: it reads State, sends `DeletingStarted`, which the Reducer accepts only from an open and ticked
  question, and reads that it began. A withdrawal reduced before that stretch stops the delete; one that comes after
  is refused by the Reducer, visibly. There is no gap between the two, on any dispatcher, and "Cancel wins" no longer
  rests on first in, first out. `reduced()` goes; the positive check after `DeletingStarted` stays, because it is what
  ties the files to the Reducer's answer. A confirmation revision counted at dispatch is not needed: with a
  synchronous reduce, State is that count.
- **A tap the platform has not delivered** when the unlock's answer runs. No Store can order what the app has not
  received. On desktop, where the prompt stands beside the app, the tap and the answer are expected to arrive through
  the one AWT queue in the order they happened; that was not read or run (see "Not verified").
- **A cause change.** Not covered by any Store option: it comes through `follower.state.collect`, not through a
  dispatch, so State has it only once that collector ran. If it must win in any order, the Processor has to read the
  follower's own value after the unlock, not State's copy. Whether a new cause stops an accepted delete at all is
  already an open owner question (ADR 0015; plan, "Open questions about the start error", 3 and 4). It is listed below,
  not decided here.

## Rule texts to change on acceptance

Proposed, for the owner; `docs/standards.md` is not touched by this draft.

- MVI-07: add "A partial is reduced when the Processor emits it."
- MVI-09: add "A read and the partial emitted right after it, with no suspension between, are judged together; a
  Processor that must act on its own partial reads State again after emitting it."
- MVI-12: add "An intent's Processor starts inside `dispatch` and runs there to its first suspension, so State holds
  its first partials when `dispatch` returns. A form's change intents never share an `Ordered` key with work that
  suspends, and the branch of a change or of a step that accepts a write is a plain `flow { }` with no buffer or other
  coroutine before its `emit`. No Processor uses `yield()` or counts turns to wait for State."
- Checks for the three: T, the harness tests named in step 1 below; K, no `*Processor` imports
  `kotlinx.coroutines.yield`; R for the `Ordered` key and the plain flow.
- MVI-05, UI-12: unchanged.

## Migration order

`core:mvi` is a core contract: one writer, and nothing else builds on it meanwhile.

1. **The Store, first.** Parts 1 to 10 in `Store.kt`, with harness tests in `core:mvi` named for the guarantee: "a
   change dispatched before Save in the same turn is in what Save reads" for each policy, "a change dispatched after
   Save's accepting partial is refused", "an ordered intent with no unfinished earlier one applies in dispatch", "taps
   in one event act once when the first ends in dispatch", "dispatch after cancel starts nothing", "a reducer failure
   does not reach the processor's emit", "start intents do not run in the constructor", "a dispatch before the first
   turn runs after the start intents". Then every module's unit tests
   that use a Store, one build at a time.
2. **`lane/checkin-duration`** rebases on step 1, removes the `yield()` (Save is `save(state())` again, as on main),
   keeps its test of a digit and Save in one turn, and adds the edit-after-Save test. It does not merge with the
   `yield()`: that trades one silent loss for another (claim 3).
3. **`lane/start-error-screen`** builds on step 1: no `reduced()`, the positive check kept, no new reasoning about
   turns; the SE9 row in `UNVERIFIED.md` is rewritten to what still is unverified (the undelivered tap, the cause). If
   it must land before step 1, it keeps main's code as it is, which fails on the safe side.
4. **Later, each on its own, none needed for correctness:** remove `reportedPending` from the three editors'
   ViewModels, and the `pendingInput` carried in a `Back` intent where the field's report is already an intent of its
   own (it is in State when `dispatch` returns);
   correct the policy comments that argue with turn counts; amend ADR 0004 and ADR 0015; the person and metric editors
   may keep `Ordered(FORM_KEY)`.

Tests that encode turns and need a look in step 1, not a rewrite now: `StoreTest` (`dispatchAfterCancelDoesNothing`,
the two fail-fast Reducer tests), `StoreHarness`'s "runs when the scheduler is advanced", `IllnessEditorViewModelTest`
("judged two turns later"), `StartErrorProcessorTest` ("several taps in one turn"), `CheckInFlowTest` and the three
`*ViewModelTest`s on typing in the same event. 28 test files use `StoreHarness` and 45 use `runCurrent()`.

## Design check

- **Patterns.** Used: a run-to-completion step on one thread, the shape of the MVIKotlin executor the references name,
  with Kotlin's own undispatched start. Rejected: a barrier to await (`settled()`), a revision token per feature, an
  immediate dispatcher, a new policy value. None adds a type.
- **SOLID.** Single responsibility is under pressure: ordering had leaked into five places in features. The Store
  takes it back. Substitution: any injected dispatcher, the test ones included, gives the same order, which (d) would
  not.
- **Clean Architecture.** No new domain type, use case or boundary is worth its cost: the contract of `StateStore`
  and `Processor` keeps its signatures, and no feature API changes.

## Not verified

- Nothing was built or run. The turn counts and the trace of `runAfter` are read from the code.
- How many existing tests fail after step 1 is unknown; the list above is from a search, not a run.
- That no collector of a Store's State or effects runs on an immediate or unconfined dispatcher in the app (part 7) was
  reasoned from how Compose and lifecycle collect, not read in their sources.
- That each platform's main queue is first in, first out, and how each interleaves input with posted work, was not
  tested. The decision no longer needs it for the guarantee; part 4 and the undelivered tap still touch it.
- Start error on desktop: that a tap in the app's window and the unlock prompt's answer reach the AWT queue in the
  order they happened. This is the delete, on the platform where the prompt stands beside the app; it needs a run on
  Windows, macOS and Linux.
- Whether any Processor reads State right after its own `emit` and relied on the old value: the 24 Processors were not
  all read. Step 1 needs that pass.
- Onboarding, settings and the treatments screens were not read for the same exposure; the check-in, the start error
  and the person, metric and illness editors were.
- A field that keeps its own text (the duration fields) can show a digit the Reducer refused during a save; what it
  shows after a failed save was not checked in the lane.

## Open questions for the owner

1. An edit that arrives after Save was accepted is refused by the Reducer without a word (the check-in does this on
   main today; the decision only makes it certain). Is "refused, and the form shows State" the wanted behaviour for
   every form, or should such an edit be kept and shown as unsaved?
2. Start error: the question is cancelled, opened and ticked again while the first unlock prompt is still open, and
   then the prompt is confirmed. The delete runs, because State shows an open, ticked question. Should a withdrawal
   void the unlock that was asked before it? If yes, that is one more field of State set when the unlock is asked, not
   a Store matter.
3. Start error: must a cause change that arrives before the unlock answers stop the delete (ADR 0015, open question 5)?
   If yes, the Processor reads the follower's value after the unlock.
4. Acceptance of the three rule texts above, and of part 4 (`Once` may hold its key one turn longer).
5. (Trial) Should the person editor and onboarding refuse a change made after Save or "Next", as the other forms do?
   Answered provisionally on main, whatever becomes of this draft: they refuse (S1250, S1251; integrator's choice, for
   the owner to review). The reminder's time is the exception, because its boxes cannot be turned off (S1019).
6. (Trial) Is it acceptable that `Latest` starts the new work before the replaced work has cleaned up?
7. (Trial) Must a new illness's editor open with the focus on Close, however fast its form loads?

## Trial on 2026-12-23

The decision above was built and tested to learn facts. It is not merged and never will be; accepting this draft means
building it again. The trial lives on two branches that exist only locally, not on the remote: `spike/store-ordering`
(a6d35c60, from main 64f90875: the Store, its harness tests and tests of the forms) and
`spike/store-ordering-checkin` (ee345d23: the first branch, `lane/checkin-duration`, and Save without its `yield()`).
"Run" is a JVM test run; "read" is read in the code or a library's sources. Nothing was run on a device or on iOS.

**Verdict: viable with changes.** The guarantee holds for the four policies, and in every form tested a change made
just before Save is in what is saved (run). Four points come first:

1. `Latest` overlaps with the work it replaces (part 5 below, question 6).
2. A new illness's editor opens with the focus in a text field instead of on Close (question 7).
3. "An edit after Save is refused" is each Reducer's doing, not the Store's. Two Reducers did not refuse (question 5).
4. It lands after 171dd369 (on main since), or a click on Save in the check-in's dialog can miss.

### Facts

- **Existing tests (run).** With today's Store all of them pass. With the trial's, 8 fail in the 14 modules run:
  `core:mvi` 1, `composeApp` 1, `feature:checkin` 1, `feature:illnesses` 3, `feature:people` 2.
  - Six encode turns or timing: the four `typingIsInTheDraftAsSoonAsItIsReported` (check-in, illness, metric, person),
    which expect State not to have a change yet; `StoreTest.reducerThrowsWithFailFastStopsTheStoreAndIsRethrown`, whose
    Processor no longer runs to its end; and `PersonEditorProcessorTest.backWhileAWriteRunsIsIgnoredAndTheWriteStillEnds`,
    whose fake write ends inside Save's dispatch (the cause is read).
  - Two are real changes. `IllnessPanesTest.theEditorTakesTheFocusWhenItOpensBesideTheList`: the focus is on an empty
    text field, so a keyboard could open unasked. A new illness's load never suspends, so its form is probably there
    before the pane asks for the focus (read); why the field is then chosen over Close is not known.
    `TemplatesProcessorTest.aRetryEndsTheRunningLoadsSubscriptionAndTakesItsPlace`: two subscriptions at once.
- **State read after an own `emit` (read).** There are 23 Processors, not 24; the search had counted the interface.
  None relies on the old value. The start error's Processor and onboarding's read State after an emit; the first wants
  the new value and the second reads answers that the emit does not change.
- **The `Ordered` key of a form.** Nothing that suspends shares it in the person or the metric editor (read). A change
  and Save dispatched together: saved in the person, metric and illness editors; lost in all three with today's Store
  (run).
- **An edit right after Save.** Refused in the metric and illness editors, but their saves in the test end inside the
  dispatch, so the refusal during a write is read from their Reducers. In the check-in it is run. The person editor
  took the edit, with either Store, and lost it (run).
- **A dispatch inside a text edit (run).** With the duration fields on a real Store, each digit is in State when
  `onEvent` returns, and nothing is read, written or recomposed inside the edit. With a collector on an unconfined
  dispatcher State's copy is written inside the edit, and the fields still hold.
- **The check-in without `yield()` (run).** `aDigitTypedInTheSameTurnAsTheTapOnSaveIsSaved` and
  `saveCountsWhatWasTypedInTheSameTurn` pass, as do a chip and a severity step with Save in one turn; all fail with
  today's Store. An edit right after Save is refused and not stored, with either Store.
  `CheckInFlowTest.aDurationIsTypedAndSavedInTheDialog` failed, because the click on Save saved nothing; with 171dd369's
  code it passed.
- **Onboarding.** On main, "Who is this?" changed and then "Next", or a "Required" switch and then "Next", loses the
  change; the trial stores it (run). A ticked day is stored with either (run), because that step suspends before it
  reads State; illnesses, trackers and the reminder look the same (read). An answer right after "Next" was taken, not
  stored and still shown, with either Store (run).
- **Treatments.** The as-needed reason and Save in one turn: lost on main, stored by the trial (run). `InputSync` guards
  that text on the screen. The list has no form.
- **Settings (read).** Not exposed: no form with a Save, and each change carries its own value.
- **Collectors (read).** Nothing in the app collects a Store's State on an immediate or unconfined dispatcher:
  `collectAsState` runs on the composition's dispatcher, which posts on Android and desktop, and on iOS goes through
  `Dispatchers.Main`. `CollectEffects` uses the immediate one only to watch the lifecycle, and no screen uses it yet.
- **Size.** `Store.kt` grows from 158 to 218 lines. No public signature changes.

### Parts to restate

- **Part 5, `Latest`.** It does not mean what it meant. The old work is cancelled before the new starts, but its cleanup
  runs a turn later, so for that turn both are there. Either the text accepts the overlap, or a start that replaces
  unfinished work is posted, as one more stated exception (not tried).
- **Part 6, start intents.** Bookkeeping "at once" with a posted start needs a job made in advance. The trial queues the
  intents and does both in the first turn, so two start intents with one `Latest` key both start. The text should also
  say whether a Store with no start intents has the same window; the trial gave it one.
- **Part 7, steps do not nest.** To add: a dispatch made while a partial is reduced after a suspension starts before the
  outer Processor's `emit` returns.

### New questions for the owner

Added to "Open questions for the owner" as 5 to 7.

### Not checked

Host tests on Android, iOS, a device, and the database's real timing. All modules with the check-in branch: only its
own, the person editor's and a part of `composeApp` ran. The lifecycle sources were read at 2.10.0, and the app declares
2.11.0. Whether another user of `Latest` is harmed by the overlap.
