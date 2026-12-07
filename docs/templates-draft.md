# Illness templates: draft

Draft, owner reviews in QA (P1 plan, Q8). The lists below are proposals by an agent, not medical advice and not
sourced from a clinician; each ships in the data file with the flag `draft`. They are written in English only: the
template and metric names are stored as the user's own text when an illness is made, so there is no Arabic copy yet
(see `docs/UNVERIFIED.md`).

Blank is not in the file: it is an illness made with no template and no metrics, saved straight away.

Types are the eight of SPEC A2. A scale is always 0 to 10 and has no range of its own. Direction says which way is
better for charts (lower or higher) and applies to scale, count and duration; the other types have none. Only a count
has a unit. "Required" means the metric is asked in the quick check-in; the file leaves `required` out when it is false.

The data file is `core/data/src/commonMain/kotlin/com/raddware/flaremap/core/data/illnesses/BuiltInTemplates.kt`.

## Eczema (`eczema`)

| # | Metric | Type | Required | Direction | Unit |
|---|---|---|---|---|---|
| 1 | Itch | Scale 0 to 10 | yes | lower |  |
| 2 | Affected areas | Body area | yes | none |  |
| 3 | Skin soreness | Scale 0 to 10 | no | lower |  |
| 4 | Sleep disturbed by itching | Yes or no | no | none |  |
| 5 | Skin photo | Photo | no | none |  |
| 6 | Notes | Note | no | none |  |

## IBS (`ibs`)

| # | Metric | Type | Required | Direction | Unit |
|---|---|---|---|---|---|
| 1 | Abdominal pain | Scale 0 to 10 | yes | lower |  |
| 2 | Bloating | Scale 0 to 10 | no | lower |  |
| 3 | Stool type | Bristol stool type | yes | none |  |
| 4 | Bowel movements | Count | no | lower | movements |
| 5 | Urgency | Yes or no | no | none |  |
| 6 | Notes | Note | no | none |  |

## Migraine (`migraine`)

| # | Metric | Type | Required | Direction | Unit |
|---|---|---|---|---|---|
| 1 | Headache intensity | Scale 0 to 10 | yes | lower |  |
| 2 | Headache duration | Duration | no | lower |  |
| 3 | Nausea | Yes or no | no | none |  |
| 4 | Light or sound sensitivity | Yes or no | no | none |  |
| 5 | Aura | Yes or no | no | none |  |
| 6 | Notes | Note | no | none |  |

## Asthma (`asthma`)

| # | Metric | Type | Required | Direction | Unit |
|---|---|---|---|---|---|
| 1 | Breathlessness | Scale 0 to 10 | yes | lower |  |
| 2 | Cough | Scale 0 to 10 | no | lower |  |
| 3 | Night-time symptoms | Yes or no | no | none |  |
| 4 | Rescue inhaler use | Count | yes | lower | puffs |
| 5 | Notes | Note | no | none |  |

## Acne (`acne`)

| # | Metric | Type | Required | Direction | Unit |
|---|---|---|---|---|---|
| 1 | New breakouts | Count | no | lower | spots |
| 2 | Skin soreness | Scale 0 to 10 | no | lower |  |
| 3 | Affected areas | Body area | yes | none |  |
| 4 | Skin photo | Photo | no | none |  |
| 5 | Notes | Note | no | none |  |
