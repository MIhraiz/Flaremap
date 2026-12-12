# Illness templates: draft

Draft, owner reviews in QA (P1 plan, Q8). The lists below are proposals by an agent, not medical advice and not
sourced from a clinician; each ships in the data file with the flag `draft`. The data file holds keys only (ADR 0012,
L10N-06); the names below are the English and Arabic texts of `DataStrings` (`EnglishDataStrings.kt` and
`ArabicDataStrings.kt` in `core:data`), and every Arabic text is a draft too (S221 to S246, S292 to S294). When an
illness is made from a template, its names and unit are copied in the app language of that moment and stay as created
(ADR 0012, Q5). A unit is copied as its form for several.

Blank is not in the file: it is an illness made with no template and no metrics, saved straight away.

Types are the eight of SPEC A2. A scale is always 0 to 10 and has no range of its own. Direction says which way is
better for charts (lower or higher) and applies to scale, count and duration; the other types have none. Only a count
has a unit. "Required" means the metric is asked in the quick check-in; the file leaves `required` out when it is false.

The data file is `core/data/src/commonMain/kotlin/com/raddware/flaremap/core/data/illnesses/BuiltInTemplates.kt`.
The key of each metric is in brackets.

## Eczema / الإكزيما (`eczema`)

| # | Metric | Arabic | Type | Required | Direction | Unit |
|---|---|---|---|---|---|---|
| 1 | Itch (`itch`) | الحكة | Scale 0 to 10 | yes | lower |  |
| 2 | Affected areas (`affected_areas`) | المناطق المصابة | Body area | yes | none |  |
| 3 | Skin soreness (`skin_soreness`) | ألم الجلد | Scale 0 to 10 | no | lower |  |
| 4 | Sleep disturbed by itching (`sleep_disturbed_by_itching`) | نوم متقطع بسبب الحكة | Yes or no | no | none |  |
| 5 | Skin photo (`skin_photo`) | صورة الجلد | Photo | no | none |  |
| 6 | Notes (`notes`) | ملاحظات | Note | no | none |  |

## IBS / القولون العصبي (`ibs`)

| # | Metric | Arabic | Type | Required | Direction | Unit |
|---|---|---|---|---|---|---|
| 1 | Abdominal pain (`abdominal_pain`) | ألم البطن | Scale 0 to 10 | yes | lower |  |
| 2 | Bloating (`bloating`) | الانتفاخ | Scale 0 to 10 | no | lower |  |
| 3 | Stool type (`stool_type`) | نوع البراز | Bristol stool type | yes | none |  |
| 4 | Bowel movements (`bowel_movements`) | مرات التبرز | Count | no | lower | movements / مرات |
| 5 | Urgency (`urgency`) | إلحاح التبرز | Yes or no | no | none |  |
| 6 | Notes (`notes`) | ملاحظات | Note | no | none |  |

## Migraine / الصداع النصفي (`migraine`)

| # | Metric | Arabic | Type | Required | Direction | Unit |
|---|---|---|---|---|---|---|
| 1 | Headache intensity (`headache_intensity`) | شدة الصداع | Scale 0 to 10 | yes | lower |  |
| 2 | Headache duration (`headache_duration`) | مدة الصداع | Duration | no | lower |  |
| 3 | Nausea (`nausea`) | الغثيان | Yes or no | no | none |  |
| 4 | Light or sound sensitivity (`light_or_sound_sensitivity`) | الحساسية للضوء أو الصوت | Yes or no | no | none |  |
| 5 | Aura (`aura`) | الهالة | Yes or no | no | none |  |
| 6 | Notes (`notes`) | ملاحظات | Note | no | none |  |

## Asthma / الربو (`asthma`)

| # | Metric | Arabic | Type | Required | Direction | Unit |
|---|---|---|---|---|---|---|
| 1 | Breathlessness (`breathlessness`) | ضيق التنفس | Scale 0 to 10 | yes | lower |  |
| 2 | Cough (`cough`) | السعال | Scale 0 to 10 | no | lower |  |
| 3 | Night-time symptoms (`night_time_symptoms`) | أعراض ليلية | Yes or no | no | none |  |
| 4 | Rescue inhaler use (`rescue_inhaler_use`) | استخدام بخاخ الإسعاف | Count | yes | lower | puffs / بخات |
| 5 | Notes (`notes`) | ملاحظات | Note | no | none |  |

## Acne / حب الشباب (`acne`)

| # | Metric | Arabic | Type | Required | Direction | Unit |
|---|---|---|---|---|---|---|
| 1 | New breakouts (`new_breakouts`) | حبوب جديدة | Count | no | lower | spots / حبات |
| 2 | Skin soreness (`skin_soreness`) | ألم الجلد | Scale 0 to 10 | no | lower |  |
| 3 | Affected areas (`affected_areas`) | المناطق المصابة | Body area | yes | none |  |
| 4 | Skin photo (`skin_photo`) | صورة الجلد | Photo | no | none |  |
| 5 | Notes (`notes`) | ملاحظات | Note | no | none |  |
