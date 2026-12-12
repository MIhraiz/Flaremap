# Plan: design briefs for the P1 screens

- Date: 2026-11-30.
- Requested by the owner, 2026-11-29 ("lets tell it to design the feature screens"), for the
  hosted design tool used for screen drafts (PROC-07); the owner runs each brief and approves the
  results (UI-13).
- Type: documentation only. No code, no build files.

## Scope

One self-contained brief per P1 feature area, which the owner pastes into the design tool, plus a
README for the set. Each brief restates the product context, the screens and all their states, the
layout rules, the tokens and components, motion with its reduced-motion form, the icons it owns,
what not to design, its open questions, and the deliverables and acceptance. The design-system
reference block is copied into every brief.

Out of scope: Coach and every later-phase feature; answering the open questions (they go to the
owner); producing the designs.

## The set

In `docs/designs/briefs/`, in run order:

1. `2026-11-29-icons.md`: the starter icon set and the icon file rules (written separately).
2. `2026-11-29-foundation.md`: tokens and shared components.
3. `2026-11-29-app-shell.md`: navigation, Today top bar, person switcher (C3), date range (C4).
4. `2026-11-29-illness-profiles.md`: A2, all metric inputs, E1 region input, E7 capture.
5. `2026-11-29-context-trackers.md`: B4.
6. `2026-11-29-check-in.md`: B1, E2 create and stop.
7. `2026-11-29-onboarding-people.md`: A3, A1.
8. `2026-11-29-meals.md`: B2.
9. `2026-11-29-sleep.md`: B3.
10. `2026-11-29-treatments.md`: B5.
11. `2026-11-29-flare-mode.md`: B6, D3, D8 threshold.
12. `2026-11-29-today.md`: C1, D2 top suspect, D10 insight line.
13. `2026-11-29-illness-detail.md`: C2, D8, E7 Photos tab.
14. `2026-11-29-analytics.md`: D1.
15. `2026-11-29-reminders.md`: B10.
16. `2026-11-29-settings.md`: H4, I1, I3, crash reporting.
17. `2026-11-30-toasts.md`: the toast (snackbar) library for the whole app. Added 2026-11-30 at the
    owner's request (a further step for the design service to generate a toast library); detailed
    requirements follow later, so the brief asks the designer to flag open decisions. It owns the
    toast: the foundation draws only a basic placeholder snackbar, which this step replaces, and
    earlier briefs that use a snackbar (for example the check-in) reuse the placeholder and are
    updated from this step's result.
18. `2026-11-29-gap-demo.md`: optional, the temporary demo screen (C27). Moved from 17 to 18 so the
    optional step stays last.
19. Desktop density: a second, Compact density for pointer input (owner, 2026-12-02). Its result is
    in `docs/designs/desktop-density/`.
20. Proof slice: the temporary proof slice (a list and a detail, every phase, two
    panes on wide windows, Compact density on desktop) and a debug-only error banner shown over
    any screen when an unhandled crash is recorded (owner, 2026-12-02). Developer-only designs, no
    product feature. Out of scope, designed later: the developer settings screen and its hidden
    entry, the "something is still running and will be cancelled" dialog, and the toasts (17).
    The brief lives in the design pack, not in `docs/designs/briefs/`. Its result is in
    `docs/designs/proof-slice/`.
21. Proof slice on the desktop (owner, 2026-12-03: "we need desktop sizes and whenever you ask for
    designs include it"). It redraws step 20's 1280 x 800 Compact frames with the owner's answers to
    the step 20 review (no "Debug" label, a specific message and action for each failure, UI-16),
    and adds narrow and 1440 x 900 windows, the failure states and the toasts. Desktop sizes are
    built from its results; step 20's desktop frames exist but are superseded by step 21 for
    building. The brief lives in the design pack (`21-proof-slice-desktop`); its result goes into
    `docs/designs/proof-slice/` beside step 20's.

22. Follow-up screens F1 to F11 (owner, 2026-12-12: "Add what you need to the folder where the
    designer work so I can work with it on them and continue on other screens"). One brief for the
    eleven screens whose behaviour is decided but have no frame (`docs/designs/FOLLOW-UPS.md`), each with
    its frames, states, the earlier result it extends and its open points for the owner. Desktop
    Compact-density, right-to-left and 200% frames are included. The source is
    `docs/designs/briefs/2026-12-12-follow-ups.md`; the pack folder is `22-follow-ups`. Its result goes
    into `docs/designs/follow-ups/`.

H3, J3 and J4 are written into every brief. Every screen brief written from 2026-12-03 includes
desktop Compact-density frames (`DESIGN_SYSTEM.md` section 6.1) beside the phone and tablet frames
(owner, 2026-12-03), and asks for a specific message and a fitting action for each failure it shows
(UI-16). Each shared component and icon has one owning brief, and owners run before the briefs that
reuse them.

## Where results go

Each design export goes in `docs/designs/<area>/` (the icon set in `docs/designs/icons/`): frames
named `<screen>-<state>-<theme>[-rtl|-200]`, `icons/svg/` and `icons/xml/` with a preview sheet, a
deviation list, a question list, and the spoken labels and chart summaries.

## Approval

Requested by the owner, 2026-11-29 ("lets tell it to design the feature screens"); the owner runs
each brief and approves the results (UI-13). The owner answers each export's questions. The approved export in `docs/designs/<area>/` is the reference the screen is built against, and its deviation
list moves into that feature's plan. Questions that change behaviour are recorded as owner answers
(PROC-01) before the screen is built.

## Design check

None needed: documentation only, no code structure is introduced.
