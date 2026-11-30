# Flaremap icons: hand-off (brief 1 of 17)

Date: 2026-11-30. Sample labels only; no health data.

## 0. Summary

- 42 icons, each as an SVG master (`icons/svg/ic_<name>.svg`) and a vector drawable
  (`icons/xml/ic_<name>.xml`) with the same path data.
- `icons/preview.png` (true size) and `icons/preview@2x.png`: every icon at 24 and 48px, on the light
  and dark surface, in the default and the active colour, mirrored icons also flipped.
- The XML files go to `core/designsystem/src/commonMain/composeResources/drawable/`.
- Six component icons (`ic_remove`, `ic_sleep_quality_1` to `5`) come from brief 2, not this one.

## 1. Icons

| Group | Names |
|---|---|
| First set (11) | `ic_back`, `ic_forward`, `ic_close`, `ic_check`, `ic_add`, `ic_more`, `ic_settings`, `ic_info`, `ic_warning`, `ic_retry`, `ic_offline` |
| Starter inventory (27) | `ic_today`, `ic_illnesses`, `ic_insights`, `ic_coach`, `ic_edit`, `ic_delete`, `ic_calendar`, `ic_date_range`, `ic_person`, `ic_people`, `ic_meal`, `ic_drink`, `ic_sleep`, `ic_medication`, `ic_flare`, `ic_stress`, `ic_exercise`, `ic_caffeine`, `ic_alcohol`, `ic_water`, `ic_note`, `ic_reminder`, `ic_lock`, `ic_export`, `ic_archive`, `ic_camera`, `ic_filter` |
| Filled, active navigation item (4) | `ic_today_filled`, `ic_illnesses_filled`, `ic_insights_filled`, `ic_coach_filled` |

Mirrored in right-to-left, in code: `ic_back`, `ic_forward`, `ic_coach`, `ic_coach_filled`,
`ic_exercise`. No file has `android:autoMirrored`.

## 2. Checked by script, all 42 pass

- SVG: `viewBox="0 0 24 24"`, width and height 24, `path` elements only, one colour `#000000`,
  presentation attributes only, at most two decimals, no forbidden element.
- XML: root `<vector>`, 24dp, viewport 24; `pathData` identical to the SVG `d`, in the same order;
  colours `#FF000000`; no value starts with `@` or `?`; no `autoMirrored`, `tint`, `<group>` or
  `<clip-path>`.
- Painted artwork inside the central 20 x 20, measured from a render.
- Stroke 2px, round caps and joins. Filled variants use fill plus the same stroke;
  `ic_coach_filled` has one even-odd path (`android:fillType="evenOdd"`) for its knocked-out lines.

## 3. Decisions to confirm

| Icon | Drawn as | Why |
|---|---|---|
| `ic_back` | Arrow with a shaft | Material 3 top-bar convention; the earlier screens used a chevron |
| `ic_settings` | Gear | Sliders would read as `ic_filter` |
| `ic_filter` | Three shortening lines | Distinct from the gear |
| `ic_flare` | Flame | Star shapes are reserved for severity |
| `ic_stress` | Zigzag line | Calm, not clinical |
| `ic_exercise` | Shoe, toe in the reading direction | Mirrors cleanly |
| `ic_today`, `ic_illnesses`, `ic_insights` | Sun, heart, bars | As on the earlier screens |
| `ic_offline` | Cloud with a slash; the cloud is cut away on one side of the slash | No masks in vector drawables |

## 4. Open

- Active colour: the preview uses `primary` teal, as briefed. The owner finds the dark teal weak and
  is weighing an orange (see brief 2, question 11). The icon files do not change either way; they
  are tinted in code.
- `ic_retry` and `ic_offline` are new to DS 8.6; `ic_warning` gains the error-state use.

## 5. Not verified

- No file was loaded in Android Studio or Compose, and `checkDrawables` was not run. The XML was
  written by script from the same path strings, not by Vector Asset Studio.
- The dots in `ic_info` and `ic_warning` are 0.01-long lines with round caps; check them on a device.
- The `_filled` variants and right-to-left mirroring have not been seen in the app.
