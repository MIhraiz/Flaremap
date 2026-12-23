# 0014: Onboarding and the app's start

- Status: Accepted (owner, 2026-12-19). Stages 2 and 3 of the build order, the data and the navigator (ADR 0004,
  amendment of 2026-12-20), are built. Stage 4, the start, is on `main`; its details are the last section. What it says
  about the start error was replaced by ADR 0015 (built on 2026-12-23): see "The start error since ADR 0015". Amended on
  2026-12-19: the start is one read, and any record that names an illness stops its removal. The owner answered Q1 to Q4
  and Q7 on 2026-12-19 and the text follows those answers; Q5, Q6 and the other integrator's choices listed below are
  for the owner to review; Q8 stays open until the check-in is built.
- Date: 2026-12-19
- Rules: PROC-01 to PROC-04, ARCH-01, ARCH-03, MVI-01, MVI-02, MVI-06, MVI-10, MVI-11, MVI-13, NAV-01 to NAV-06,
  MOD-01, KT-06, DATA-03, DATA-04, UI-12, UI-13, UI-16.
- Inputs (owner, 2026-12-19; not up for change here): six steps, one question each: name with "who is it" ("Me" or
  "Someone I care for"), illnesses, metrics (skipped when no illness is picked), trackers, work or school days,
  reminder. Closed halfway, the app continues where the person stopped, and each step is saved as it is finished.
  The name of an "Other" illness is typed in onboarding; at the end the illness editor opens with that name filled in
  and after Save the person lands on Today. The reminder step is shown, with no note, although notifications are not
  built. On the work days step "Next" always works and no day chosen means every day is free. Today with a basic top
  bar (avatar and Settings) replaces the demo list as the start screen, and the check-in sheet opens by itself once
  it is built. After onboarding ships, a delete flow can delete all people, which leads to onboarding, also after a
  restart; it can also reset the settings and keep the people, which must not reopen onboarding.

## Context

What the code gives today (`main` at `a3a0104b`; paths under `composeApp/src/commonMain/kotlin/com/raddware/flaremap`
are written `composeApp/.../`, those under `core/data/src/commonMain/kotlin/com/raddware/flaremap/core/data` are
written `core/data/.../`):

- The start route is a constant, the demo list (`composeApp/.../AppNavigator.kt:18`). The navigator builds on it:
  its first stack (`:36`), `switchTo` (`:119-132`), `restore`, which puts the start stack under any other root
  (`:162-172`), and Back at another root, which returns to it (`:240-247`). The class has 11 functions, detekt's limit
  (`:146-147`; `build-logic/detekt.yml:11-13`).
- The root waits for four settings behind the logo, and a failed read counts as read (`composeApp/.../
  StartupSettings.kt:17-22`, `:78-91`). Android holds its launch screen until the root has composed content
  (`StartupSettings.kt:46-50`, `StartupGate.kt:31-33`).
- Saved state returns only on Android; iOS and desktop start cold (`composeApp/.../SavedBackStack.kt:102`). A Store's
  State is never saved (ADR 0010, decision 1, "Process death"); only routes and a field's own text are
  (`core/ui/.../DebouncedTextField.kt:139`).
- `OnboardingRoute` is one data object with a blank entry and an empty navigation interface
  (`feature/onboarding/api/.../OnboardingRoute.kt:10`, `OnboardingNavigation.kt:4`,
  `feature/onboarding/impl/.../OnboardingEntries.kt:11-18`). `LockRoute` is the same, and the plan says the root shows
  it above the host, never pushed (`feature/lock/api/.../LockRoute.kt:7-10`; P1 plan, line 109).
- The shell has an `Onboarding` hide reason that nothing sends (`composeApp/.../ShellContract.kt:15-16`, `:69-73`). Its
  bar is drawn only for one of the three destinations (`ShellNavigation.kt:77-78`), but its shortcuts are stopped only
  by a hide reason (`ShellProcessor.kt:40-42`).
- Data that exists: `SettingsStore` over `SettingKey` (`core/data/.../SettingsStore.kt:7-16`, `SettingKey.kt:7-35`);
  people with `create`, `update`, `saveAsMe` and a `delete` that refuses the last person
  (`core/data/.../people/PersonRepository.kt:24`, `:31`, `:39`, `:48-51`); `observeVisible`, which is everyone today
  (`RoomPersonRepository.kt:29`) and by contract leaves hidden people out while locked (`PersonRepository.kt:11-15`);
  the active person, the selected one or else the first (`PersonRules.kt:15-16`); illnesses with `create` (with
  metrics and a template key), `saveEdits`, `archive` and `restore`, and no delete (`core/data/.../illnesses/
  IllnessRepository.kt:9`, `:27-32`, `:45`, `:48`, `:54`); `TrackerRepository.replaceEnabled`, written for onboarding
  (`core/data/.../trackers/Tracker.kt:47-51`); `WorkDaysRepository.set`, which takes any set, none included
  (`core/data/.../sleep/WorkDaysRepository.kt:15-16`); the per-person `person_setting` table, which goes with its
  person (`core/data/.../people/PersonSettingEntity.kt:7-27`).
- Data that does not exist: anything for reminders (no reminder type in `core:data`; `feature/reminders/impl` holds
  only its entries and module), and a public or observed read that says whether anyone exists, hidden people
  included (the DAO has a one-shot `count()`, `core/data/.../people/PersonDao.kt:22-23`).
- No person is created silently: the only production calls that create one are the person editor's
  (`feature/people/impl/.../editor/PersonEditorProcessor.kt:128`, `:150`). SPEC A1's "'Me' is created silently at
  first launch" was never built, so a first install has nobody.
- `PersonDetails` and `IllnessDetails` each need an accent and a shape, and a template carries neither
  (`core/data/.../people/Person.kt:23`, `illnesses/Illness.kt:27`, `illnesses/IllnessTemplate.kt:9`).
- The illness editor's route carries an illness id or a template key, and no name
  (`feature/illnesses/api/.../IllnessesRoutes.kt:16`).

From the parallel lanes, read at their tips and subject to change: `lane/settings-stored` at `c7079cb3` plans the
delete (its S870 to S892 and plan row D10b). Its "settings" category deletes every row of `setting` except
`active_person` and `starter_tags_seeded`; only its delete can leave nobody; it expects the navigator to gain a "start
over". `lane/metric-editor` shows the illness editor as a full screen, recorded in ADR 0004's amendment of 2026-12-19.

## Decision 1: an "unfinished" marker, and one rule for the start

**Stored.** One new `SettingKey`, `OnboardingStep` (`onboarding_step`). It exists only while onboarding is unfinished
and holds the stable key of the step the person is on: `name`, `illnesses`, `metrics`, `trackers`, `work_days` or
`reminder`. A key, not a number, because the metrics step can be skipped. There is no "done" value: done is the row
being absent.

**Rule.** The start is worked out from two reads, whether anyone exists and the marker:

| Anyone exists | Marker | Start |
|---|---|---|
| read failed | read failed | the start error (below, and ADR 0015), never onboarding |
| no | any | onboarding, at the name step |
| yes | a step | onboarding, at that step |
| yes | a key this build does not know | onboarding, at the name step, with what is stored filled in |
| yes | none | the app |

The cases:

| Case | Reads | Result |
|---|---|---|
| First install | nobody, no marker | Onboarding, name step |
| An install that already has people (builds before onboarding) | people, no marker | The app, with no backfill. Those people never see the tracker and work days steps; Settings has both |
| Closed midway | a person, marker at a step | Onboarding at that step, the earlier answers stored |
| All people deleted | nobody | Onboarding, name step, also after a restart, whatever the marker says |
| Settings reset, people kept | people, no marker (absent before, absent after) | The app |
| Someone hidden while locked | the existence read counts hidden people | As without the lock |
| A read fails | failure | The start error with "Try again" (ADR 0015: with the actions of its cause) |

**Contract** (`core:data`, package `onboarding`; names are the implementer's to adjust):

```kotlin
public enum class OnboardingStep { Name, Illnesses, Metrics, Trackers, WorkDays, Reminder }

public sealed interface StartPoint {
    /** [nobody]: no person exists, so [resumeAt] is the name step; otherwise a person with an unfinished marker. */
    public data class Onboarding(val resumeAt: OnboardingStep, val nobody: Boolean) : StartPoint
    public data object App : StartPoint
}

public interface OnboardingProgress {
    /** The start now, then each change; a storage failure once, then the flow completes (ARCH-03). */
    public fun observeStart(): Flow<Outcome<StartPoint>>
    /** Stores [step] as the step the person is on; finishes even if the caller is cancelled (MVI-11). */
    public suspend fun moveTo(step: OnboardingStep): Outcome<Unit>
    /** Removes the marker: onboarding is done; finishes even if the caller is cancelled (MVI-11). */
    public suspend fun finish(): Outcome<Unit>
}
```

The rule itself is a pure function beside it, as `PersonRules` is, with a table test over the rows above. The
existence read is one observed query on `person` (`SELECT EXISTS(SELECT 1 FROM person)`) used only inside this
implementation, so no feature gets a read that goes around the hidden filter; it tells only that someone exists, which
a lock screen tells too.

**The start error.** `StartupSettings` lets a failed read pass as read. The start must not: a failure read as "nobody"
would show onboarding over a full database. So the app's root has a third state besides onboarding and the app. The
logo is held until the first answer of `observeStart` (no time limit, as for the settings). A failure shows its own
screen inside the gate's content, so Android's launch screen is released, in the stored language and theme, with its
own message and "Try again" (UI-16; wording drafted by the building lane), which collects again at once. The start is
followed with `followSetting`, as `LoggingSwitch` follows its setting: the flow ends after a failed read and is
collected again 5 seconds later, never in a tight loop (`composeApp/.../FollowSetting.kt:9-22`,
`LoggingSwitch.kt:25`). So the start error also leaves by itself once a read succeeds, and after a start has been
shown a later failure keeps the last start, is logged, and is read again after the same pause.

**The start error since ADR 0015** (built on 2026-12-22 and 2026-12-23). Where the paragraph above says otherwise, this
holds:

- The start error means that the data could not be opened. One explicit step, `DataOpening`, opens it before anything
  reads it, and the first start comes with the opened data, not from `observeStart`.
- There is one text and one set of actions per cause (a damaged file, a newer version, no free space and so on), not one
  message with "Try again". A damaged file and a newer version have no "Try again". Beside it there are "Save a copy",
  "Report a problem", "Update the app" (a placeholder) and "Start fresh".
- It is in the device's language and the System theme, because the stored ones are in the data that cannot be read
  (S1072).
- It still leaves by itself: the app tries again every 5 seconds, whatever the buttons are. It then stays a moment
  longer, until the stored language, theme, motion and display size are read (S1084).
- "Start fresh" deletes everything stored in the app and leads to onboarding at the name step, by the rule above: nobody
  exists.
- A read that fails after a start was shown still keeps that start, as above.

**Why this and not a "done" flag** (the plan's line 160). A done flag fails two of the cases unless more is built:
installs that have people have no flag and would be sent through onboarding, and the delete plan's settings reset
removes the flag and would reopen it. It also has to be cleared when everyone is deleted, or the app is stuck with
nobody. Every mistake with a done flag shows the wrong screen. With the marker, a missing, stale or wiped row can only
give the rows of the table: nobody always means the name step, and people with no marker always means the app.

Options rejected:

- A done flag in `setting`: above.
- The marker in `person_setting`: it would go with its person and survive a settings reset by itself, but it needs a
  query across people and a person before it can be written.
- Working the step out from the data (the first step with nothing stored): a skipped step stores nothing, and installs
  that have people have no work days, so they would be pulled into onboarding.
- Saved state only: it does not come back on iOS and desktop.

## Decision 2: each step reconciles the stored data, then moves the marker

Onboarding keeps no data of its own. A step shows what the app's repositories already hold for the person being set
up, and "Next" always makes the stored data match the answer, then stores the next step in the marker: the data
first, the marker second, with one exception, the first creation of the person (below). Both halves can be
repeated: a failure, or a process that ends between the two, leaves the same step with its answer stored, and "Next"
again changes nothing more. Only the "Skip" button leaves the stored data alone, except on the reminder step, where
it clears the stored time. The person being set up is the
active person (`ActivePerson`), who during onboarding is
the only one.

| Step | "Next" writes, in this order | "Skip" |
|---|---|---|
| Name and who it is | With nobody in the app: the marker `illnesses` first, then the person, `create`, or `saveAsMe` for "Me". With the person already there: `update`, or `saveAsMe` with the id, first, then the marker `illnesses` | None: a name is needed |
| Illnesses | For each ticked template: nothing if the person has it active, else `create` with the template's metrics and key. "Other": `create` with its name, no template and no metrics, or a rename of the one already there. An illness no longer ticked is removed (below). Then the marker `metrics`, or `trackers` when no stored illness has a metric | Writes nothing; the next step follows the stored illnesses |
| Metrics | `saveEdits` for each illness whose "Required" switches changed, then the marker `trackers` | Writes nothing |
| Trackers | `replaceEnabled` with the chosen keys, then the marker `work_days` | Writes nothing |
| Work or school days | `WorkDaysRepository.set` with the chosen days, the empty set when none, then the marker `reminder` | None (integrator's choice): "Next" always works (Q4) |
| Reminder | The evening time, with the person (decision 6). Then `finish()`, then the hand-over (decision 4) | Clears any stored time, then the same: the one "Skip" that writes |

- **The name step stores the marker first only while nobody exists.** If the process ends between the two writes
  there is a marker and nobody, which the rule reads as the name step. The other order would leave a person and no
  marker, which reads as the app and skips five steps. So no new transaction joining a person and a setting is needed
  (the one precedent is `RoomShowEveryone.kt:25-35`). Once the person exists (the step is shown again after Back, or
  after a process that ended) the order is the usual one: the person is updated first and the marker moves after it.
  Marker first there would lose an edited name: a process ending between the two would resume on the illnesses step
  with the old name stored. With the usual order it resumes on the name step, and the saved text is the field's own.
- **The marker is the step shown.** It is stored on every step change, Back included, so a closed app continues on
  the step the person was looking at, as the owner asked. Back writes nothing else: it shows the step before with what
  is stored, or as the person left it in this session. A Back whose marker write fails still goes back and is logged;
  the cost is a resume one step later.
- **The metrics step is skipped when there is nothing to confirm:** the person has no stored illness with a metric,
  which is no illness at all, or only "Other", which has no metrics yet. The owner's input covers the first; the
  second follows from it and is listed with the small choices.
- **"Next" always makes the stored data match the answer; only "Skip" leaves it alone, with one exception.** "Skip"
  on the reminder step clears any time stored on an earlier visit, so a skipped reminder is never sent later. A
  stored illness or tracker a person skips past is still theirs; a stored time they skip past would fire.
  On the illnesses step "Next"
  with nothing ticked removes what an earlier visit stored, under the guard below. "Skip" writes nothing, so on a
  first pass it is the SPEC's "leaves no illness" and "sets no reminder", and on a later visit the stored illnesses
  stay. The step after "Skip" follows what is stored, not the ticks on screen: the metrics step if a stored illness
  has a metric, else trackers.
- **A changed answer** is the same reconcile: a new name updates the same person, changed trackers and days replace
  the stored ones, an illness ticked again is created again, and a changed "Other" name renames the same illness.
- **An illness unticked after it was saved is removed (Q2; owner, 2026-12-19).** SPEC A2 says illnesses are archived,
  never deleted; archiving here would leave an "Archived" illness the person never had, in the list and in an export.
  The owner allows the removal, with a line in SPEC A2. The guard is the integrator's choice (2026-12-19, for the
  owner to review); the owner decided only that the illness is removed. It is in the data layer, not the screen: one
  new call
  in the `onboarding` package removes an illness only if it was created by this onboarding and has no entries. "Created
  by this onboarding" is checked as: the marker exists, and the illness belongs to the person being set up, who was
  created in this run because onboarding starts only with nobody. "No entries" is checked in the same transaction.
  Anything else is `AppError.Invalid` and nothing changes. `IllnessRepository` itself gets no delete, so every other
  screen can still only archive.
- **The "Other" illness is saved at the illnesses step (Q1; owner, 2026-12-19),** with its name, no template and no
  metrics, which the repository allows (`IllnessRepository.kt:22-23`). It is stored like every other answer, it
  survives the process ending with nothing extra, and the hand-over opens the editor on that illness by id, with the
  route as it is today. It stays, name only, if the editor is closed without Save. Unticking "Other" on a later visit
  removes it under the same guard.
- **Colour and shape (Q6; integrator's choice, for the owner to review; S913).** No step asks
  for them. The first person gets the first colour and the first shape, as S581. Every illness gets the first shape
  and a colour different from the other illnesses'. All are changed later in the editors.
- No step holds another step's data in memory only, so a resumed session and an unbroken one show the same.

Options rejected:

- Collecting every answer and writing once at the end: the owner chose a save per step, and a closed app would lose
  the answers.
- One transaction per step across repositories: the reconcile is safe to repeat, so a partly applied step is finished
  by the retry.
- Keeping the "Other" name aside until the editor's Save: a second stored value, a name on the editor's route, and
  a seventh state ("the editor is owed") that the start rule and the editor's close would both have to know.
- Archiving an unticked illness: above.
- Moving the marker only on "Next" and "Skip": one write fewer per Back, but a person who went back and closed the app
  would continue on a later step than the one they left, which is not "where they stopped".

## Decision 3: one `OnboardingRoute`, the step in State

`OnboardingRoute` stays the one route. One Store holds the step and every step's answers; the stack is
`[OnboardingRoute]` throughout.

- **Load** runs once for each Store: the first value of `observeStart` for the step, the person, the templates, the
  tracker definitions and what is stored for each step. If that first value is `App`, onboarding is already done and
  only the leave is missing (decision 4): Load reads nothing more and calls `OnboardingNavigation.finish()` with no
  illness, so the person lands on Today. All are local reads. `phase` is `Loading` until then, `Error` with its
  own message and "Try again" if it fails, and `Content` after, for every step: a step change is a field change, never
  a reload (MVI-01, MVI-02). The start step and the start intents are constructor parameters (MVI-13).
- **Next, Skip and Back** are pure functions of the step and whether a stored illness has a metric, with a table test:
  the skipped metrics step, the first step and the last are rows of that table. They are called by the Processor, not
  the Reducer (amendment of 2026-12-22).
- **The progress count follows the steps shown (Q7; owner, 2026-12-19):** five when the metrics step is skipped, six
  otherwise, with no jump in the numbers. It is a pure function of the same State, in the same table test. The label
  reads "of 6" until the illnesses step is finished, then "of 5" if the metrics step is skipped (integrator's choice,
  2026-12-19, for the owner to review; it matches the drafts, S927).
- **Back inside onboarding** is `AppBackInterceptor`, enabled on every step but the first, sending the Back intent
  (ADR 0004, amendment of 2026-12-14). As for a form that asks (S631), a back gesture previews nothing. The stack
  has one entry, so the host's `NavDisplay` takes no Back; the interception host's own handler does, whenever the top
  entry has an enabled interceptor, whatever the stack's size (`core/designsystem/.../AppBackInterception.kt:55-59`,
  `:106-110`). It is composed after `ExitOnSecondBack`, which is composed before the host so that the host's handlers
  come first (`ExitOnSecondBack.kt:27-28`, `App.kt:66`), so on steps two to six Back goes one step back and shows no
  exit message. No test covers an interceptor on a lone root yet: see the tests and "Not verified".
- **The step change** is drawn by the screen, the progress and the buttons staying in place (the hand-off's slide,
  a cross-fade with reduced motion; S139).
- **A failed write** keeps the step and its input and is reported as the settings screens do, an Error toast with "Try
  again" sent by the Processor (MVI-02, MVI-10; ADR 0011, decision 8). It is not awaited (amendment of 2026-12-22).
- **Size.** One Processor for six steps would pass detekt's limits, so each step's reads and writes are one small
  class the Processor calls, and State holds one value per step. The screen file keeps the previews; each step's
  content is its own composable.
- **Restoration.** On Android the route is restored and the Store starts again at the marker's step, which is the
  step that was shown, with the stored answers; the typed text of that step returns through the field's own saved
  text (UI-12). On iOS and desktop the same Load runs from a cold start. There is one source for the step on every
  platform: the marker.
- `OnboardingNavigation` gets one member, `finish(otherIllnessId: String? = null)`, the one way out (NAV-02, NAV-06).

Options rejected:

- A route per step. It gives small Stores, the host's own slide and a previewed back gesture. But the back stack
  becomes a second record of which steps were walked: it must be rebuilt at a cold start, which needs to know whether
  the metrics step was skipped; on Android the restored stack and the marker can differ; "start over" must take a
  whole stack; and `OnboardingNavigation` grows a method per step and per Back. The steps share one progress row and
  one pair of buttons, and their order is one small state machine, which a Reducer tests in one table.
- One route with the step as its parameter: the same second record, in the route.

## Decision 4: onboarding is a root of the navigator, alone in it

Onboarding is shown by the host as the only stack, `[[OnboardingRoute]]`. It is not drawn above the host.

**Why not above the host, as the lock is planned.** Outside `NavDisplay` there is no entry: no entry-scoped ViewModel
(NAV-05), so a second run after "delete everything" would meet the first run's Store; no saved state holder for the
fields (UI-12); and `AppBackInterceptor` does nothing outside a host entry (`core/designsystem/.../
AppBackInterception.kt:64-70`). Each would be rebuilt by hand. The lock is different: it must keep the app's screens
alive under it. Onboarding has nothing under it worth keeping, and Today must not be composed under it, because its
check-in is to open by itself.

**The navigator** (`AppNavigator`; needs an amendment of ADR 0004):

- `StartRoute` becomes `TodayRoute`.
- One new member, the "start over": `startOver(root, from)` replaces every stack with `[root]` alone, if `from`
  accepts the shown root when the change runs. It is queued on the main dispatcher like every change (NAV-04) and
  judged then, as `navigateUnlessOnTop` is, so two calls give one change. Two extensions name its uses:
  `enterOnboarding()` (to `OnboardingRoute`, unless it is already shown) and `leaveOnboarding()` (to `StartRoute`,
  only while `OnboardingRoute` is shown).
- Room for it under the limit of 11: `navigateUnlessOnTop` becomes an extension over `navigateReplacing` with nothing
  replaced, which is what it already does (`AppNavigator.kt:69-97`). No behaviour changes; `AppNavigatorTest` stays.
- A root with no stack under it is its own start. `restore` keeps a saved stack whose root is `OnboardingRoute` alone
  and puts no start stack under it, and Back at a root with no stack under it changes nothing. Today both name
  `StartRoute` (`:162-172`, `:240-247`), so a restored onboarding would get Today under it and Back at the first step
  would open Today.

**Following the start** (a small class in `:composeApp`, started and followed from the root as `LoggingSwitch` and
`MaskingSwitch` are, `App.kt:61-63`):

- At start it waits for the first `StartPoint` and puts the navigator on the decided root if it is not there
  (`enterOnboarding()` or `leaveOnboarding()`). Both are queued changes, so the gate does not open when the call
  returns: it opens when the navigator's shown root (`activeDestination`, `AppNavigator.kt:45-46`) agrees with the
  start, onboarding shown exactly when the start is onboarding. Once open it stays open for the process, as `isReady`
  does. So Today's entry is never composed on a first install, and a restored stack is kept whenever its root already
  agrees: `[Today, Settings]` stays, `[OnboardingRoute]` stays with its saved text.
- After that it acts on one thing only: nobody exists. Whenever a value it reads is onboarding with `nobody` set, it
  calls `enterOnboarding()`. That holds for a change and also for the first value it reads after it is restarted with
  the root: a delete of everyone can finish while the activity is destroyed, and the restarted follower then sees no
  change, only "nobody" from the start. It does not act on an unfinished marker with a person: that state is reached
  only inside onboarding, and the gate handled it at the process's start. On a rotation it is harmless:
  `enterOnboarding()` changes nothing while `OnboardingRoute` is shown, which with nobody it already is, so the name
  step and its text stay. This is the delete flow's "start over": deleting everyone is the trigger, and the flow needs
  no navigation call of its own. It also covers a delete that finishes after its screen was left (MVI-11).
- After the gate has opened it never leaves onboarding by itself. Leaving is `OnboardingNavigation.finish`, so what
  opens next is queued with the leave. If the follower left when the marker went, the onboarding entry and its Store
  would be gone before the Processor could open the editor (NAV-05).
- **Onboarding shown with no marker** (integrator's choice, 2026-12-19; for the owner to review). The marker's
  `finish()` completes even if its caller is cancelled (MVI-11), but the navigation after it is the Store's. If the
  Store is cancelled between the two (the activity destroyed while the process lives, or the process ended) the
  navigator, which lives as long as the process, or the restored stack, still shows `[OnboardingRoute]` and the start
  is the app. This is reconciled on each root start: after a new process by the follower, before the gate opens;
  after a destroyed root by the entry's new Store, whose Load sees `App` and leaves (decision 3). Either way the
  person lands on Today and the editor is not reopened: the "Other" illness is already saved and can be finished from
  Illnesses.
- **A rotation does not overtake the hand-over.** The follower is restarted with the root's composition, so a rule
  that left onboarding on every restart could run between `finish()` and the Processor's navigation and remove the
  entry before the editor is queued. So the follower's two-way reconcile runs only until the gate first opens, once
  for the process, and the later one belongs to Load, which runs only in a new Store. An entry's ViewModel is kept
  through a configuration change, so a rotation starts no new Store and the running Processor finishes the
  hand-over.

**The cases:**

- **Back at the first step.** The host's list has one entry and the step's interceptor is off, so nothing in the host
  takes Back and the platform does. On Android that is the existing "Press Back again to exit"
  (`ExitOnSecondBack.kt:40`), unchanged.
- **Android's restored stack.** Covered above. A restored `[Today, editor]` gets no second editor: nothing calls
  `finish` again, and the editor is opened with `navigateUnlessOnTop`.
- **Hiding the shell.** The bar is already not drawn for a root that is not a destination. The shortcuts are not
  stopped by that, so `ShellProcessor` sends `HiddenChanged(Onboarding, ...)` from the observation it already has: the
  shown root is `OnboardingRoute`. No second source.
- **The hand-over.** The last step awaits `finish()` on the marker, then calls `OnboardingNavigation.finish`.
  `AppOnboardingNavigation` queues `leaveOnboarding()` and then, with an "Other" illness, the editor for it over Today
  (`IllnessEditorRoute(illnessId)`). Save closes the editor onto
  Today (`AppIllnessesNavigation.kt:61-67`). If the process ends or the Store is cancelled between the two calls, the
  next root start is the app, on Today, and the editor is not reopened ("Onboarding shown with no marker", above). Once
  the check-in exists, the same method opens it when there is no editor;
  with an editor, (Q8).
- **The delete flow.** Its screen and Store are gone as soon as nobody is left, so a message it owes after that (its
  "Logs were not deleted") must not depend on that Store.

Options rejected:

- Above the host: above.
- Onboarding in place of the host, with no navigator: the same hand-built ViewModel scope and saved state, and a
  second place that decides what Back does.
- `startOver` as an extension over `restore`: `restore` is applied at once, not queued, so it would overtake changes
  already queued (NAV-04).
- The follower as the only way out of onboarding: the race with the Processor described above.

## Decision 5: the lock is above everything, onboarding included

The lock screen is drawn by the root above the host (P1 plan, line 109), so it is above onboarding too. The start is
read without waiting for an unlock (its existence read counts hidden people and tells nothing else), and the navigator
is put on its root under the lock. Onboarding never draws above the lock and the lock never asks about onboarding:
neither knows the other.

On a first install the lock is off, so onboarding comes first. The lock can be on during onboarding in one way: the
delete flow removed everyone and kept the settings. Then the unlock is asked first, and onboarding shows after it
(Q5; integrator's choice, for the owner to review). The lock's own screen and timing belong to the lock's lane.

Option rejected: no lock while nobody exists. The lock would have to read the start, and from the name step on there
is a person again, so the rule would change in the middle of onboarding.

## Decision 6: the reminder time is saved with the person now

Owner, 2026-12-19 (Q3): the time is saved with the person now and used when reminders ship. There is nothing to fire
it today, and no permission is asked until notifications exist.

- A small contract in `core:data` for the evening prompt of one person: set a minute of the day or none, and observe
  it. It is stored in `person_setting` under one new key. "Skip" sets none, removing a time stored on an earlier
  visit, which is the SPEC's "skipping sets no reminder".
- Per person, because reminders are per person (SPEC B10; 15-b1). In `person_setting`, so it goes with its person and a
  settings reset leaves it, as the delete plan leaves work days.
- The plan's `reminder` table (line 156) is the reminders data step's. When it lands it takes the value over behind
  the same contract. The schema is edited in place before the first release (DATA-03), so that costs no migration.
- The permission of SPEC A3 ("asked when Start is tapped with a reminder set") cannot be asked yet. People who finish
  onboarding before notifications exist have a time and no permission; the reminders lane decides when they are
  asked.

Option rejected: store nothing. A person who chose a time would have no reminder when reminders ship.

## Tests the implementation must have

- The start rule: every row of both tables of decision 1, as a table test; the Room implementation with a failing
  store; "settings rows deleted, people kept" gives the app; "everyone deleted" gives onboarding whatever the marker.
- The name step: with nobody, the marker is stored before the person, and a failed create leaves a marker, nobody,
  and the name step; with the person there, the person is updated before the marker moves, and a marker write that
  fails after an edited name leaves the new name stored and the name step.
- The illnesses step: "Next" with nothing ticked removes the stored illnesses; "Skip" leaves them and goes to the
  metrics step when one of them has a metric.
- Each step: "Next" twice stores what "Next" once stores; a failed write keeps the input (UI-12) and the step; Back
  stores the step it shows.
- The step table (`OnboardingStepsTest`; amendment of 2026-12-22): next, skip and back for each step, with no illness, with only "Other", and with a template; the
  progress count is five in the first two and six in the third.
- The removal: an illness with an entry, an illness of another person, and any illness once the marker is gone are
  each refused and left as they were; an unticked illness of this onboarding is gone, not archived.
- Back, in the app's host with `[OnboardingRoute]` alone: on a later step it goes one step back and sends no exit
  message; on the first step it reaches `ExitOnSecondBack`.
- The navigator: `startOver` judged when it runs (two calls, one change); `restore` of `[[OnboardingRoute]]` puts
  nothing under it; Back at a lone root changes nothing; `navigateUnlessOnTop` unchanged.
- No marker and onboarding shown: a new Store whose first start is `App` leaves to Today and opens no editor; a
  follower restarted after the gate opened (a rotation) does not leave onboarding, and the hand-over still opens the
  editor; a failed read is collected again after the pause.
- The follower: on a first install Today's entry is never composed; a restored `[Today, Settings]` is kept; nobody
  left mid-session shows onboarding with every other stack gone; the marker going does not leave onboarding by itself.
- The follower restarted after the gate opened, with Today shown and "nobody" as the first value it reads (everyone
  deleted while the root was gone): onboarding is shown with every other stack gone. Restarted with a person and an
  unfinished marker, or with nobody while the name step is shown: no change, and the typed name stays.
- The reminder step: "Skip" after a time was stored leaves none stored; every other "Skip" writes nothing.
- The root: a failed first read shows the start error and releases the launch screen; "Try again" reads again.
- The shell: a destination shortcut and the quick-log shortcut do nothing while onboarding is shown.
- The hand-over: `finish` with and without an illness id, from a non-main dispatcher (NAV-04); twice gives one editor.

## Owner answers and open questions

Asked because each changes what the person sees or what is stored (PROC-01).

Owner, 2026-12-19:

- **Q1.** The "Other" illness is saved at the illnesses step with its name and no metrics, and stays if the editor is
  closed unsaved. Not chosen: saved only on the editor's Save.
- **Q2.** An illness unticked after its step was saved is removed, with a line in SPEC A2. Not chosen: archived.
- **Q3.** The reminder time is saved with the person now and used when reminders ship. Not chosen: not saved.
- **Q4.** On the work or school days step "Next" always works and no day chosen means every day is free.
- **Q7.** The step count follows when the metrics step is skipped: it counts five. Not chosen: "of 6" with a jump from
  2 to 4. This replaces what S529 did for the old step 3.

Integrator's choices, 2026-12-19, for the owner to review:

- **Q5.** With App lock on and nobody in the app (everyone deleted, settings kept), the unlock is asked first, then
  onboarding. The other way: onboarding at once.
- **Q6.** The app assigns colours and shapes (S913): the first person gets the first colour and
  shape, every illness the first shape and a different colour, all changeable in the editors. The other way: a step
  asks.
- **Q2's guard.** The removal applies only to an illness created by this onboarding that has no entries, checked in
  the data layer (decision 2). The owner decided the removal, not the guard.
- **Q4's "Skip".** The work or school days step has no "Skip", because "Next" with no day chosen already stores
  "every day is free" and a "Skip" would leave a third state, "not set". The owner decided only that "Next" always
  works.
- **Onboarding shown with no marker.** Reconciled on each root start, to Today, without reopening the editor
  (decision 4).
- **The count before the illnesses step.** "of 6" until the illnesses step is finished, then "of 5" if the metrics
  step is skipped (decision 3; S927).
- **Today's top bar with nobody in the app.** Until stages 4 and 5 of the build order are on `main`, a first install
  starts on Today with nobody in it; its top bar then shows Settings and no avatar.

Open:

- **Q8. The check-in after the "Other" editor.** Today's check-in is to open by itself after onboarding. With an
  "Other" illness the editor opens first. (a) The check-in opens once the editor is closed, saved or not
  (recommended). (b) It does not open in that case. It waits until the check-in is built.

Small choices taken here for the building lanes to log in `docs/DECISIONS-TO-REVIEW.md`: an install that already has
people goes straight to the app; "Skip" leaves what is stored, except the reminder time, which it clears; the
metrics step is also skipped when "Other" is the
only illness; Back at the first step on Android uses "Press Back again to exit"; the start error's wording is a draft.

## Not decided here

- The start error's causes, "Save a copy" and "Start fresh", and where the first start is read from: ADR 0015, in short
  under "The start error since ADR 0015" above.
- The screens and their wording (`lane/onboarding`).
- Marking a day on or off in the check-in (owner, 2026-12-19; the `checkin` lane).
- Whether adding a second person later walks through any of these steps.
- What the lock screen draws and when it locks (the `lock` lane; ADR 0013 leaves it open too).

## Not verified

- Nothing was built or run for this ADR. That `NavDisplay` takes no Back with one entry is from ADR 0004's
  measurement (amendment of 2026-12-05), not measured again with `OnboardingRoute` as the root.
- That the interception host's handler is asked before `ExitOnSecondBack` for a lone root entry is read from the two
  files and from ADR 0004's rule (handlers are asked last added first), not run. The Back test above proves it. If it
  fails, Back on a later step would show the exit message, and a route per step (decision 3) is the fallback.
- That toggling "Required" on a template metric is saved in place: `lane/metric-editor` is changing when an edit
  replaces a metric (`563cf8ca`). No entries exist during onboarding, so either way loses nothing.
- The illness editor as a full screen opened over Today, and its Save landing on Today: ADR 0004's amendment of
  2026-12-19 makes the editor a full screen at every window size, opened over the templates or the list. Opening it
  over Today is not built.
- The delete plan's rows (S870 to S892, D10b) are read from `lane/settings-stored` and are not on `main`.
- Whether the design system has a wrapper for the step change's motion (A11Y-06); only `AppMotion.kt` was seen.
- That an activity destroyed while the process lives clears the onboarding entry's ViewModel, so a new Store runs
  Load, and that a rotation keeps it: this is how the ViewModel-store decorator is understood, not run.
- Everything on iOS, and Android's process death, until run on a device (PROC-05).

## Edits other documents need

Not made here. `lane/onboarding` is making the SPEC and plan edits below as it records the owner's answers; the
others belong to the lane that owns the file.

- ADR 0004: an amendment for `startOver` and its two extensions, "a root with no stack under it is its own start" in
  `restore` and Back, `StartRoute` as `TodayRoute`, and `navigateUnlessOnTop` as an extension.
- P1 plan: line 160, "onboarding done" becomes the `onboarding_step` marker; S7's "follows onboarding-done"; S2's hide
  reason has its source; the `onboarding` rows 1 to 4 become the six steps, and row 3b loses "required, cannot be
  skipped, no default"; `today` row 1 is split so the basic top bar comes first; the reminders data row takes over the
  evening time; in the delete design, "people" also removes `onboarding_step`, "settings" leaves it, and "After it"
  needs no navigation call.
- SPEC: A1 "'Me' is created silently at first launch"; A3 "Four screens", the required work days screen and "Step 3";
  B3's work days sentence; A2 gets the line that onboarding removes an unticked illness of its own that has no
  entries (Q2).
- `docs/DECISIONS-TO-REVIEW.md`: the owner's answers of 2026-12-19, the small choices above, and S139's "N of 3".
  S529's note on the reminder step is replaced for now by today's "without a note"; whether desktop gets a note once
  notifications ship on the phones is the reminders lane's question.
- `docs/UNVERIFIED.md`: the items of "Not verified".
- Code comments that name the old rule: `WorkDaysRepository.kt:7-9`, `OnboardingRoute.kt:7`, `ShellContract.kt:69-73`.

## Build order

1. Today's basic top bar (avatar and Settings), and `StartRoute` as `TodayRoute`. With nobody in the app the bar
   shows Settings and no avatar, which a first install sees until stages 4 and 5 land.
2. Data: `OnboardingStep`, `StartPoint`, `OnboardingProgress`, the rule and the setting key, with the fake and tests;
   the guarded illness removal (Q2) and the evening time (Q3).
3. Navigator: the ADR 0004 amendment, then `startOver`, `restore` and Back. Steps 2 and 3 touch different modules and
   can run side by side.
4. The start: the follower, the gate's third state and the start error, the shell's hide reason. From here the app is
   never stuck with nobody.
5. Onboarding's Store and screens against approved drafts (UI-13), then the hand-over to the editor once
   `lane/metric-editor` is on `main`.

   Stages 4 and 5 must reach `main` together: with stage 4 alone a first install would land on the blank onboarding
   placeholder with no way out.
6. The delete flow (D10b and its screens), which relies on step 4.
7. Later, each in its own lane: the lock screen, reminders with the permission, the check-in opening by itself.

## Consequences

- No dependency is added.
- `core:data` gains one package with the guarded illness removal, one setting key and one `person_setting` key; the
  navigator gains one member and loses one to an extension.
- "Nobody means onboarding" is enforced in one place, so no feature can leave the app empty and stuck.
- The start costs two more local reads behind the logo, and every step change one small write.

## Design check

- Patterns: a State machine as an enum with pure next and previous functions, not State classes: six fixed steps and
  one skip rule. A Strategy per step for its reads and writes, to keep the Processor small. Observer (`Flow`) for the
  start. Memento was considered for the answers and rejected: the stored data is the memento. A Mediator stays what
  `:composeApp` already is.
- SOLID: single responsibility is under pressure in a six-step Store; the per-step classes and the pure step functions
  answer it. Interface segregation: `Navigator` does not widen (the start over is on the app's class), features see
  one `finish`, and the existence read is not offered to features. Open-closed: a seventh step is an enum entry and a
  step class; the compiler finds every `when`.
- Clean Architecture: one rule object and one small interface in `core:data`, where `PersonRules` and `ActivePerson`
  live, earn their cost because two modules need the same answer. No use-case layer and no domain module. Only
  `:composeApp` changes the stacks; onboarding and the lock do not know each other.

## Amendment, 2026-12-19: one read for the start, and a wider guard on the removal

Found while building stage 2. Where the text above says otherwise, this section holds.

- **The start is one read (integrator's choice, for the owner to review, S980).** Decision 1 says two reads, whether
  anyone exists and the marker, with the existence read as a query of its own; "Consequences" counts two local reads.
  Both are one SQL statement, observed as one flow. With two, a write between them could pair the new person with the old
  marker for a moment. The table of decision 1 is unchanged; its rows for one failed read now mean that the one read
  failed, which is the start error.
- **Any record that names the illness stops its removal (owner, 2026-12-19, S982).** Decision 2 and Q2's guard check
  only that it has no entries. The removal is also refused for flare mode, an episode, "Not a flare" days, a link to a
  treatment, and a night that gives the illness as the reason for waking. Changed flare settings refuse it
  too (integrator's choice, for the owner to review): they are stored only when someone changes them, which means real
  use. All are checked in the transaction of the delete. Only the illness's metrics are no bar and go with it. The other
  two conditions, the marker and the person being set up, stay as they are.

## Amendment, 2026-12-20: how the start is built (build step 4)

Details found while designing stage 4. They are the integrator's choice, for the owner to review (S1004 to S1006).
Since ADR 0015 (2026-12-23) `Failed` holds the cause, the gate opens at `Failed` or `Decided` whether or not the
settings are read (`Decided` waits for them), and the start error has one text and one set of actions per cause.

- **One class, `StartFollower`,** a Koin single in `:composeApp`. The root runs its `follow()` as it runs the logging
  switch's, so it starts again with the root, while its state lives as long as the process. The state is `Reading`,
  `Failed` or `Decided`, and `Decided` never ends.
- **The gate opens** when the settings are read and the state is not `Reading`. `Decided` is set only once
  `activeDestination` agrees with the start, so neither Today on a first install nor onboarding at an ordinary start is
  composed for a frame.
- **`followSetting` gets its pause as a parameter,** the five seconds by default. The follower's pause ends early when
  "Try again" is tapped. A tap while a read is running is kept for the pause after it, so none is lost and there is never
  a loop.
- **The start error** is a screen of `:composeApp`, the design system's error state over the whole window: "Couldn't load
  your data" and "Try again" (S1004; now the words for a cause that is not known). It stays until a read succeeds. The
  shell, the host and the toasts are not composed under it.
- **The start error hides the shell** (S1006): a fourth hide reason, `StartError`, which the root sends to the shell's
  Store as the error is shown and left, so the shell follows the same follower as the root. The bar is not drawn
  there anyway; this stops the desktop shortcuts, which would otherwise change the stacks behind the error.
- **Back on the start error leaves the app at once** on Android (S1005). "Press Back again to exit" is a toast, and no
  toast is drawn there. Back on the logo is as it was before.
- **The step to resume at is not handed to the entry.** The follower puts onboarding on screen; its Store reads the step
  from `observeStart` itself (decision 3). Until stage 5 the entry stays the blank placeholder.
- **What assumed that someone always exists, or that nobody can use the app:** the app's tests start with a person, and
  the test of Today with nobody (S930) is replaced by one that shows onboarding. Today keeps its bar without an avatar,
  because it shows that while the person loads and when the person does not load too (S971).
  `PersonRepository.delete` keeps refusing the last person, which is the delete flow's to change (stage 6).

Tests: `StartFollowerTest` (the rows of "The follower" and "No marker and onboarding shown" that need no Store, the
pause, "Try again") and `AppStartTest` (the app's own root: first install, unfinished, failed read, Back on
the start error, everyone gone). "Everyone gone" uses the fake: nothing in the app can delete the last person yet.

Options rejected:

- The start as a fifth read of `StartupSettings`: there a failed read counts as read, which is exactly what the start
  must not do, and it would have to know the navigator.
- A Store for the follower: it has no screen State beyond three values and no input but "Try again".
- Showing the logo again while "Try again" reads: the read is local and fast, so it would only flash.

Design check:

- Patterns: Observer, as decided; the three states are an enum, not a State machine class, since only one class moves
  them.
- SOLID: single responsibility, since the follower decides which root is shown and knows no step; the gate only knows
  "ready". Open-closed: `followSetting` takes the pause instead of a second loop beside it.
- Clean Architecture: the rule stays in `core:data`. `:composeApp` reads the start and moves the navigator; the
  onboarding feature and the follower do not know each other.

## Amendment, 2026-12-22: the step machine as built (build step 5)

Decision 3 is built with two changes, both found when the Store was built:

- **The step functions are called by the Processor, not the Reducer.** "Next" stores the step after before that step
  is shown (decision 2), so the Processor needs the step after before any Partial reaches the Reducer; it also needs
  it to choose between `moveTo` and `finish`, and, after the illnesses step, it has just read whether a stored illness
  has a metric. Computing it again in the Reducer would give two places that must agree. So the functions are pure
  ones in `OnboardingSteps`, with their own table test (`OnboardingStepsTest`), and the Processor sends the step it
  stored in `Shown`. The Reducer only copies what it is given, and it shows a stored metrics step with nothing to
  confirm as the trackers step (S1011). It has its own table test of every Partial in every kind of State (MVI-06).
- **The "could not save" toast is not awaited.** Awaiting it would keep the step intents' key held until the toast
  ends, so nothing on the step could be tapped meanwhile, and "Try again" would wait for its own toast. The toast's
  "Try again" sends the same intent again through `OnboardingToasts.retries`, which the ViewModel dispatches, so
  nothing is lost by not waiting. An intent that throws despite MVI-07 gets the same toast and keeps the step.
- **Taps during a write are dropped.** "Next", "Skip" and Back share one `Once` key, so whatever is tapped while one of
  them stores (Back included) is dropped, and two writes of the marker never cross (S1010, S1012). `Ordered` was tried
  so that a "Next" right after Back is kept: its results reach State only after the earlier intent's results are
  handed on, a step later than the next intent's guard reads State, so a Back queued behind "Next" went back from the
  step "Next" had left. A "Next" during Back's one small write needs a second tap.
