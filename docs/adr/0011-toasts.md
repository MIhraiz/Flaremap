# 0011: Toasts: the module, the store above the screens and the card

- Status: Accepted by the owner on 2026-12-07; the decisions it records were taken by the owner (below).
- Date: 2026-12-06
- Rules: UI-02, UI-03, UI-09, UI-11, UI-17, MVI-03, MOD-01, MOD-03, KT-05, A11Y-02, A11Y-03, A11Y-06, PROC-02,
  PROC-03.
- Amends: ADR 0001 (new module `core:toast`).
- Amended by: ADR 0012 (the text types of `Toast` and `ToastAction`), below.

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
   content, never in a popup, so a Material sheet or dialog covers it with its scrim (proof slice d21).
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

## Design check

- Patterns: State as a pure immutable queue changed by steps (a reducer in spirit, without the screen Store, because
  it is one app-wide holder); Facade: `Toaster` is all a feature sees; one store above the screens through DI, not a
  global object.
- SOLID: features depend on `Toaster` only (dependency inversion), so the implementation behind it is replaceable;
  host-only operations are internal (interface segregation); each step is one rule (single responsibility).
- Clean Architecture: no domain layer, because the toast has no business rule beyond its own queue; the dependency
  points from `core:toast` to `core:designsystem`, never back.
