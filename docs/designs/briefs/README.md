# Design briefs for the P1 screens

One brief per feature area, written to be pasted into the hosted design tool the owner uses for
screen drafts (allowed by PROC-07: sample data only, never real health data or secrets). The tool
does not see this repository, so every brief is self-contained: product context, screens and
states, layout, motion, icons, deliverables, and the full design-system reference at the end. The
plan for the set is `docs/plans/2026-11-30-design-briefs.md`.

The reference block is the same in every brief. Its tables and the motion rules are copied
unchanged from `docs/DESIGN_SYSTEM.md` revision 2 (2026-11-23, with the owner's changes of
2026-11-29: light Mustard, the loading indicator, `ic_retry` and `ic_offline`), and its headings
carry the same numbers (`DS 3.4` is section 3.4). If that document changes, re-copy the affected
parts into the reference block of every brief before the next run: section 3.1 (roles and fixed
roles), 3.2 to 3.7 (including the contrast statement in the document's header), 4.1, 4.2, 5.1, 6,
7, 8.2, 8.6, 9.1, 9.3, 10 and 11.

## Grouping

The areas follow the P1 features in `docs/SPEC.md`. Features that only exist to serve a screen are
grouped with that screen; parts pulled into P1 from later features (v1.2 notes) go with the
feature that needs them.

| Order | Brief | P1 features covered |
|---|---|---|
| 1 | `2026-11-29-icons.md` | The starter icon set, the icon file rules and their acceptance checks |
| 2 | `2026-11-29-foundation.md` | Tokens and components; H4 severity shapes and morph; J3, J4 basics |
| 3 | `2026-11-29-app-shell.md` | Navigation shell, Today top bar, C3 person switcher, C4 range and go-to-date |
| 4 | `2026-11-29-illness-profiles.md` | A2 illnesses and all eight metric types, E1 region input, E7 photo capture |
| 5 | `2026-11-29-context-trackers.md` | B4 core trackers and their input styles |
| 6 | `2026-11-29-check-in.md` | B1 quick check-in, E2 create and stop a product |
| 7 | `2026-11-29-onboarding-people.md` | A3 onboarding, A1 people, crash-reporting choice |
| 8 | `2026-11-29-meals.md` | B2 meals and drinks, meal photo, Diet snapshot card |
| 9 | `2026-11-29-sleep.md` | B3 sleep, Sleep card |
| 10 | `2026-11-29-treatments.md` | B5 treatments, Next med card, med reminders |
| 11 | `2026-11-29-flare-mode.md` | B6 flare mode, D3 episodes, D8 threshold |
| 12 | `2026-11-29-today.md` | C1 Today, D2 top suspect and evidence, D10 insight line |
| 13 | `2026-11-29-illness-detail.md` | C2 illness detail, D8 baseline delta, E7 Photos tab |
| 14 | `2026-11-29-analytics.md` | D1 analytics (Insights destination) |
| 15 | `2026-11-29-reminders.md` | B10 smart reminders |
| 16 | `2026-11-29-settings.md` | H4 theme and haptics, I1 privacy and lock, I3 what is stored, crash reporting |
| 17 | `2026-11-30-toasts.md` | The toast (snackbar) library every screen uses: kinds, undo, dismiss, timing, queueing, placement |
| 18 | `2026-11-29-gap-demo.md` | Optional: the temporary Store-gap demo screen (infrastructure plan, C27) |
| 22 | `2026-12-12-follow-ups.md` | The follow-up frames F1 to F11 (`FOLLOW-UPS.md`): Motion setting, logs screen, lock-off dialog, "Rough day", Undo after "Not a flare", moon tap, Duration "Other", treatment "For" row, as-needed card, due dose on the flare screen, fourth identity shape |

H3 (gap-friendly design), J3 (accessibility) and J4 (right-to-left) are cross-cutting: their rules
are in part 2 and in the reference block of every brief.

Token style names such as `severity.fill.3`, `sleep.fill.2` and `accent.olive.container` are
proposed by these briefs for the design tool; the design system names only `severity.stroke`. The
values are the design system's.

## Why this order

Each shared component and each icon has one owning brief; later briefs reuse it and never redraw
it, so the set stays consistent. The icon brief owns the starter inventory and the icon file
rules. The foundation owns the tokens, the components and the few icons those components need
(`ic_remove`, the sleep moons, and the `_filled` navigation variants: reuse the `_filled` destination
variants from the icon run; draw them here only if that run did not produce them). The illness profiles brief owns
the metric inputs, which the check-in uses; the trackers brief owns the tracker inputs, also used by
the check-in. The meals, sleep and treatments briefs own the cards that Today places, so Today comes
after them. Every feature brief owns the new icons it lists. The toasts brief comes after the screens because it
reuses their icons and components, and it owns the toast. The foundation draws only a basic placeholder snackbar; step 17
replaces it, and the earlier briefs that use a snackbar (for example the check-in) reuse the
placeholder and are updated from step 17's result. It is step 17 and the optional gap demo, which is a temporary developer screen and not a
product feature, stays last as step 18. The owner will add detailed toast requirements later, so the
brief says so at the top and asks the designer to flag open decisions; its design-system block was
copied from the design system as of 2026-11-30 (which now includes the motion setting, the filled
navigation icons and the approved 42-icon set), so the other briefs' blocks are older and need the
re-copy described above before their next run.

## How to run a brief

1. Run the icon brief, then the foundation brief, in the project where the other briefs will run.
2. Paste one brief whole. Attach, where the brief needs them:
   - The brand masters from `docs/brand/svg/` (`mark.svg`, `horizontal.svg` and their `-dark`
     versions) if a brief proposes a logo. The usage rules are in `docs/brand/README.md`.
   - The fonts Bricolage Grotesque, Inter, Alexandria and IBM Plex Sans Arabic (all under the SIL
     Open Font License), if the tool needs them supplied.
3. Answer the brief's open questions where you can before running it, or let the designer propose
   answers and decide on the result. Every question is also listed at the end of each brief.
4. Use sample data only.

## What to send back

For each brief, put the export in `docs/designs/<area>/`, for example `docs/designs/check-in/`
(the icon brief's export goes in `docs/designs/icons/`):

- the frames, named `<screen>-<state>-<theme>[-rtl|-200]`;
- `icons/svg/ic_<name>.svg` and `icons/xml/ic_<name>.xml` for each icon the brief owns and the
  frames use, and the preview sheet at the top of `icons/`, the same layout as the icon brief;
- the deviation list and the question list, as a Markdown file;
- the spoken labels and chart summaries.

Each icon is checked as the icon brief describes: the project's drawable check for the XML, and
review of the SVG against the rules. An approved design is the reference the screen is built
against (UI-13); its deviations go into the feature's plan.

## Not covered

Coach, and every later-phase feature, is out of scope. Each brief lists what not to design.
