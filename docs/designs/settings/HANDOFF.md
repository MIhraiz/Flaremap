# Flaremap settings, privacy and stored data: hand-off (brief 16 of 17)

Date: 2026-11-30. Frames are on the "16 Settings" page of the design canvas and, as static HTML,
in `frames/`. Sample data only. Built on briefs 1 to 15.

## 0. Summary

- Drawn: the Settings list, Appearance, Privacy and lock, the lock screen, What is stored with
  export and delete everything, Crash reporting and a short About screen, in every state the brief
  lists, plus list and detail on a larger window, right-to-left and 200% font.
- Seven new icons in `icons/`: `ic_theme`, `ic_haptics`, `ic_privacy`, `ic_hidden`, `ic_mask`,
  `ic_storage`, `ic_biometric`.
- No screen has a filled button except the lock screen ("Unlock") and the dialogs.
- Everything in section 3 is a proposal until the owner answers it.

## 1. Frames

| Sheet (`frames/<name>.html`) | Frames on it |
|---|---|
| `settings-phone-light`, `-dark` | `settings-content`, `-loading`, `-error`; `appearance-system`, `-light`, `-dark`; `about-content`; `privacy-off`, `-on`, `-enrolling`, `-unavailable`; `lock-waiting`, `-prompt`, `-failed`, `-masked`; `stored-content`, `-loading`, `-exporting`, `-done`, `-failed`, `-confirm`, `-deleting`, `-deleted`, `stored-content-<theme>-ios`; `crash-off`, `-on`, `-preview`, `-nolog` |
| `settings-wide-rtl-200-light` | `stored-content-light-expanded`, `settings-content-light-rtl`, `stored-content-light-rtl`, `settings-content-light-200` |

## 2. Screens

| Part | Spec |
|---|---|
| Settings list | `ic_back`, "Settings". Rows of 64dp minimum: an icon in a 40dp `surfaceContainerHigh` disc, the name in `titleMedium`, the current value in `bodyMedium`, `ic_forward` at the end. Order: Appearance, Haptics, Reminders, Trackers, People, Privacy and lock, What is stored, Crash reporting, About |
| Haptics | A switch at the end of its row, no detail screen. The row is not shown on desktop |
| Appearance | Three radio rows: System ("Follows the phone's setting"), Light, Dark. Default System |
| Privacy and lock, off | "App lock" with `ic_lock` and a switch; "Mask the app preview" with `ic_mask` and a switch |
| Privacy and lock, on | Adds "Lock after" chips (At once, 1 min, 5 min, 15 min) and "Hidden people": one row per person with the avatar, the name, `ic_hidden` when hidden, and a switch |
| Enrolling | A scrim and a placeholder for the system prompt. The switch turns on only after the prompt succeeds |
| Not available | A `surfaceContainerHigh` note, "App lock is not available on this device.", in place of the switch |
| Lock screen | `ic_lock` at 48dp, "Flaremap" in `headlineLarge`, filled "Unlock" with `ic_biometric`. Failed adds "Not recognised. Try again." in `onSurfaceVariant`. The masked preview shows only the app name on `surface` |
| What is stored | One 56dp row per category: icon, name in `titleMedium`, count in `titleLarge` with tabular figures. Then the where-data-lives line in `bodySmall`, then tonal "Export everything" (`ic_export`) and tonal "Delete everything" (`ic_delete`), then "The export is one JSON file and a set of CSV files." |
| Exporting, deleting | A small progress indicator with "Exporting 804 of 2,100 records" or "Deleting everything". Both buttons disabled |
| Export done, failed | Done: a snackbar "Export saved" with "Open". Failed: a `surfaceContainerHigh` note, "The export didn't finish. Nothing was changed.", with "Try again" |
| Delete everything | Dialog: "Delete everything?" / "All people, illnesses, entries and photos on this device are deleted. Files you exported are not. This can't be undone." Confirm button "Delete everything" in `error` and `onError`; "Cancel" as text |
| Deleted | The app returns to the first onboarding screen (brief 7) |
| Crash reporting | "Send crash reports" with a switch, "Off unless you turn it on. No health data."; tonal "Report a problem" |
| Report a problem | "This is what would be shared. Names and values are removed.", the log in a `surfaceContainer` block in the monospace face, tonal "Open the issue page", "Cancel", and the line "Opens [ISSUE PAGE ADDRESS] in your browser." With no log: "There is no log to share yet." |
| About | "Flaremap", "Version [VERSION]", "Flaremap is a personal tracker. It is not medical advice and does not diagnose.", tonal "Open-source licences" |
| Larger windows | The list is a 320dp pane beside the rail; the selected row sits on `primaryContainer`; the detail fills the rest |

## 3. Questions and proposals (brief part 9)

1. **Haptics setting.** Yes, one switch in the Settings list, on by default, hidden on desktop.
2. **Trackers and people.** Both are reachable from Settings; the rows open the screens from
   briefs 5 and 7. They stay reachable from where those briefs put them as well.
3. **About.** A short screen: version, the not-medical-advice line, licences.
4. **Lock timeout.** At once, 1 minute, 5 minutes, 15 minutes; default 1 minute.
5. **Hidden people.** A switch per person, shown only when the lock is on. A hidden person is left
   out of the people switcher, Today and notifications until the app is unlocked in that session;
   after unlock they appear as usual. Turning the lock off unhides everyone, after a confirmation.
6. **Desktop lock.** Not available in P1: the neutral note.
7. **Lock screen mark.** The app name in text and `ic_lock`, no logo. The brand masters in
   `16-settings/brand/` were not opened in this run, so the mark is not drawn here.
8. **Categories.** People, Illnesses, Check-ins, Meals, Sleep, Treatments, Photos. Tracker entries
   are counted inside Check-ins.
9. **Delete everything.** One dialog, no typed confirmation. The dialog says exported files are
   not deleted.
10. **Where data lives.** Wording per platform:
    - Android: "Stored only on this phone. It is not part of any cloud backup."
    - iOS: "Stored on this iPhone. It is included in your iCloud or computer backup if you use one."
    - Desktop: "Stored only on this computer."
    The phrase "nothing leaves the device" is not used anywhere in the app.
11. **Primary action.** None on What is stored: export and delete are both tonal. The filled
    button appears only in the dialog.
12. **Issue page.** Placeholder `[ISSUE PAGE ADDRESS]`.
13. **Import.** No import action in P1. The export format is documented so a later restore can
    read it; the screen does not promise a restore.

## 4. Deviations

| # | Where | This design | Reason |
|---|---|---|---|
| 1 | Appearance | Radio rows, not segmented tabs | The brief allows either; rows hold the "Follows the phone's setting" line |
| 2 | System prompt | A neutral placeholder card | No fake system chrome |
| 3 | Lock screen | The app name, no logo | Question 7 |
| 4 | Haptics | A switch in the list, no screen of its own | One setting |
| 5 | Right-to-left frames | Current values are left off the Settings rows; the JSON and CSV line is left off What is stored | Draft translation kept short |
| 6 | Larger window | Only What is stored is drawn as the detail | The other detail panes use the same layout |
| 7 | Crash reporting on desktop | Not drawn | Per the brief the switch is on phones only; desktop shows "Report a problem" alone |

## 5. Spoken labels and motion

| Control | Spoken label |
|---|---|
| Settings row | "Appearance, System"; "Privacy and lock, Lock off" |
| Switches | "Haptics", "App lock", "Mask the app preview", "Hide Noor", "Send crash reports" |
| Theme rows | A radio group "Theme"; each row is a radio button |
| Count row | "Check-ins, 412" |
| Lock screen | "Flaremap is locked. Unlock, button" |

Theme change cross-fades the whole screen, the same with reduced motion. Unlock fades to content.

## 6. Not verified

- The artboards were published without being opened or rendered.
- The seven icons pass the DS 8 script checks and were reviewed as a rendered preview
  (`icons/preview.png`); none was loaded in Android Studio or Compose.
- The Arabic is a machine draft.
- The iOS backup wording follows the brief's own statement of how backups behave; I did not check
  it against the platform documentation.
