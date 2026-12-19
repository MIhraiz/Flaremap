# Flaremap

Illness and diet tracker. Kotlin Multiplatform and Compose Multiplatform: Android, iOS and
desktop (JVM), developed together.

Read before working:

1. `docs/standards.md`: the rules. Reviews cite its rule IDs.
2. `docs/SPEC.md`: what the app does.
3. `docs/DESIGN_SYSTEM.md`: how it looks and behaves.
4. `docs/ARCHITECTURE_REFERENCES.md`: the target architecture and reference repositories.
5. `docs/DRAFTING_SCREENS.md`, before drafting a screen: how a draft is drawn, checked and handed over.

Decisions are recorded in `docs/adr/`, plans in `docs/plans/`, and anything not yet verified in
`docs/UNVERIFIED.md`. Create each when it is first needed.

If two documents disagree, or behaviour is unclear, stop and ask the owner. New project rules go
in `docs/standards.md`.

## Git hooks

Enable the project's hooks once per clone (the setting is shared by its worktrees):

```sh
git config core.hooksPath .githooks
```

`pre-commit` runs `scripts/check-staged.sh` on the staged files and `commit-msg` checks the message: Conventional
Commits and no AI attribution. The script also takes file paths (`scripts/check-staged.sh FILE...`, each relative to the
directory it is run from, or absolute) and checks them as they are on disk, so an editor or another tool can run the
same checks. The rules they check carry an **H** in `docs/standards.md`.
