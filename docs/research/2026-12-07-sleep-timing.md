# Sleep timing, day sleep and regularity: research for Flaremap

Date: 2026-12-07. Scope: what to compute from self-logged sleep start and end times, with no wearable.
Status: research only. Nothing here is decided. Owner questions are at the end.

Tags used below:

- **Well supported**: large cohorts, meta-analyses, lab experiments or consensus statements agree.
- **Limited**: small, cross-sectional or single studies.
- **Speculative**: no direct evidence, or a measure we would invent.
- **Unverified**: I could only read an abstract, a press summary or a secondary source. Check before relying on it.

---

## 1. Timing and health

### 1.1 Short answer

- Sleep timing matters on its own, apart from duration and regularity. But "earlier is better" is **not**
  supported as a straight line. The best-supported claims are:
  1. Sleep placed at the wrong circadian phase (for example, day sleep after a night shift) harms
     metabolism and raises inflammation markers.
  2. A mismatch between a person's body clock and their schedule (social jetlag) is linked to worse outcomes.
  3. Evening types have slightly worse outcomes on average, but part of this is the mismatch with early
     schedules, not lateness itself.
- The one large study of sleep onset clock time found a U shape, not "earlier is better".

### 1.2 Evidence

**Sleep onset time and heart disease.** In 88,026 UK Biobank adults with 7 days of accelerometry, sleep onset
at 22:00 to 22:59 had the lowest rate of cardiovascular disease over 5.7 years. Compared with it, onset before
22:00 had HR 1.24, 23:00 to 23:59 had HR 1.12, and midnight or later had HR 1.25. The authors say this does not
show causation. (Nikbakhtian et al., 2021, [Eur Heart J Digit Health](https://academic.oup.com/ehjdh/article/2/4/658/6423198).)
So very early sleep onset carried about the same risk as very late. **Limited** (one cohort, observational).

**Chronotype and mortality.** In 433,268 UK Biobank adults, "definite evening" types had slightly higher
all-cause mortality than "definite morning" types (HR 1.10, 95% CI 1.02 to 1.18), and more psychological
disorders and diabetes. (Knutson and von Schantz, 2018, [Chronobiol Int](https://doi.org/10.1080/07420528.2018.1454458).)
**Well supported as an association.** Chronotype here is one self-rated question, not measured timing.

**Is lateness causal?** A genetic (Mendelian randomization) study of 697,828 people found that being a morning
person is causally linked to better mental health, but **not** to BMI or type 2 diabetes.
(Jones et al., 2019, [Nat Commun](https://www.nature.com/articles/s41467-018-08259-7).) **Well supported** for
mental health; no causal support for metabolic harm from lateness alone.

**Mismatch, not lateness.** Lab studies that put sleep and meals out of phase with the body clock (simulated night shifts)
raised 24-hour IL-6, C-reactive protein, TNF-alpha and blood pressure in healthy adults.
(Morris et al., 2016, [PNAS](https://pubmed.ncbi.nlm.nih.gov/26858430/).) **Well supported** (controlled experiment).
Shift workers whose shifts were matched to their chronotype slept better and had less social jetlag.
(Vetter et al., 2015, [Curr Biol](https://doi.org/10.1016/j.cub.2015.01.064).) **Limited** (one field trial).

**Social jetlag.** Social jetlag is the gap between mid-sleep on free days and on work days. It was defined by
Wittmann et al. (2006, [Chronobiol Int](https://doi.org/10.1080/07420520500545979)) and linked to higher BMI
by Roenneberg et al. (2012, [Curr Biol](https://doi.org/10.1016/j.cub.2012.03.038)). **Well supported as an
association**, but it needs to know which days are free days.

**Regularity is a separate factor.** In 60,977 UK Biobank adults, higher SRI was linked to 20 to 48% lower
all-cause mortality, and SRI predicted mortality better than duration did.
(Windred et al., 2024, [Sleep](https://doi.org/10.1093/sleep/zsad253).) The National Sleep Foundation panel
concluded that regular sleep timing matters for health, safety and performance.
(Sletten et al., 2023, [Sleep Health](https://pubmed.ncbi.nlm.nih.gov/37684151/).) **Well supported.**
Irregular sleepers also had a later body clock (later melatonin onset) in a 30-day diary study.
(Phillips et al., 2017, [Sci Rep](https://doi.org/10.1038/s41598-017-03171-4).) So regularity and timing are
linked, but not the same thing.

**Inflammation and immunity in general.** A meta-analysis found that sleep disturbance and long sleep, more than
short sleep, were associated with higher CRP and IL-6. (Irwin et al., 2016,
[Biol Psychiatry](https://doi.org/10.1016/j.biopsych.2015.05.014).) A major review describes two-way links
between sleep, the circadian system and immune function. (Besedovsky et al., 2019,
[Physiol Rev](https://doi.org/10.1152/physrev.00010.2018).) **Well supported** for sleep loss and disturbance;
timing-specific evidence is mostly the misalignment work above.

**Gut (IBD).**

- In 115 IBD patients and 76 controls, later chronotype correlated with lower IBD quality of life (r = −0.21).
  Patients had more social jetlag (1.32 h vs 1.05 h). Social jetlag over 2 h was more common in complicated
  Crohn's disease (40% vs 16%). (Chakradeo et al., 2018, [Sleep Med](https://doi.org/10.1016/j.sleep.2018.08.002).)
  **Limited** (cross-sectional, questionnaires).
- In 42 inactive IBD patients with 14 days of actigraphy, an aggressive disease history went with lower
  interdaily stability (0.39 vs 0.51 vs 0.55 in controls). More fragmentation correlated with TNF-alpha and gut
  permeability. (Swanson et al., 2022, [Front Med](https://www.frontiersin.org/journals/medicine/articles/10.3389/fmed.2021.770491/full).)
  **Limited** (small, cross-sectional).
- Sleep disturbance (a questionnaire, not timing) predicted Crohn's flares at 6 months (adjusted OR 2.00), but
  not ulcerative colitis flares. (Ananthakrishnan et al., 2013,
  [Clin Gastroenterol Hepatol](https://pubmed.ncbi.nlm.nih.gov/23376797/).) **Limited** to quality, not timing.
- In 151,871 nurses, rotating night-shift work was **not** linked to new Crohn's disease or ulcerative colitis.
  Short (≤6 h) and long (≥9 h) sleep were linked to ulcerative colitis. (Ananthakrishnan et al., 2014,
  [Clin Gastroenterol Hepatol](https://doi.org/10.1016/j.cgh.2014.04.021).) **Well supported** (large prospective
  cohort). This is evidence **against** a strong timing effect on getting IBD.

**Skin (eczema, psoriasis).**

- Eczema itch and scratching worsen at night in a circadian pattern. (Fishbein et al., 2015,
  [J Allergy Clin Immunol](https://doi.org/10.1016/j.jaci.2015.08.028), review.)
- Children with severe atopic dermatitis had later sleep midpoints, later weekend wake times and less daytime
  light than controls. The authors say the disease may cause the pattern, not the other way round.
  (Arif et al., 2024, [Sleep](https://doi.org/10.1093/sleep/zsad276).) **Limited** (cross-sectional; I read the
  abstract and summaries only).
- Rotating night-shift work was linked to more new psoriasis in two nurse cohorts (HR about 1.2).
  (Li et al., 2013, [J Invest Dermatol](https://pmc.ncbi.nlm.nih.gov/articles/PMC3511636).) **Limited** (one
  study, confounding possible).

### 1.3 Is "earlier is better" supported?

- **In general, no, not as a straight line.** Very early onset was as risky as very late in the one large
  study of clock time (Nikbakhtian 2021). Genetic evidence does not support lateness itself causing metabolic
  harm (Jones 2019).
- **Relative to the body clock and to light, yes.** Sleeping at the wrong circadian phase raises inflammation
  (Morris 2016). Mismatch with the schedule (social jetlag) is the better-supported harm.
- The owner's view that average bedtime is not enough is supported: regularity (Windred 2024) and phase
  (Morris 2016) each carry information that an average hides.
- The owner's view that midday sleep differs from midnight sleep is supported (see section 2).

---

## 2. Day sleep, naps and shifted sleep

**Day sleep is physiologically different.** Forced-desynchrony experiments show that how well sleep holds
together depends on circadian phase: sleep placed in the biological day is shorter and more broken.
(Dijk and Czeisler, 1995, [J Neurosci](https://doi.org/10.1523/JNEUROSCI.15-05-03526.1995).) **Well supported.**
Day sleep after night shifts is shorter than night sleep. (Åkerstedt, 2003,
[Occup Med](https://doi.org/10.1093/occmed/kqg046).) **Well supported; exact hours unverified.**

**Night work is a recognised hazard.** IARC classed night-shift work as "probably carcinogenic" (Group 2A).
(IARC Monographs Working Group, 2019, [Lancet Oncol](https://doi.org/10.1016/S1470-2045(19)30455-3).)

**Naps.** Self-reported napping is linked to higher all-cause mortality in a 2024 meta-analysis (HR 1.28).
(Wang et al., 2024, [PLOS ONE](https://pmc.ncbi.nlm.nih.gov/articles/PMC11482734/).) In 116,632 adults (PURE),
naps were linked to more deaths and cardiovascular events only in people sleeping over 6 h at night.
(Wang et al., 2019, [Eur Heart J](https://doi.org/10.1093/eurheartj/ehy695).) Long naps often mark existing
illness, so cause is unclear. Yamada et al. (2015, [Sleep](https://doi.org/10.5665/sleep.5246)) report a
dose-response with nap length. **Limited and confounded; Yamada's exact curve unverified.**

**How researchers handle naps in metrics.** (Fischer, Klerman and Phillips, 2021,
[Sleep](https://doi.org/10.1093/sleep/zsab103).)

- SRI and interdaily stability use the full sleep/wake signal, so naps count automatically. Naps lowered both
  by up to about 10% of the scale.
- Midpoint-based measures (SD of midpoint, composite phase deviation, social jetlag) use only the main sleep.
  Nap variants exist but are not standard.

**How researchers define "night".** There is no single sleep-science definition. Two conventions exist:

- Ru-SATED "Timing": the middle of sleep falls between 02:00 and 04:00. (Buysse, 2014,
  [Sleep](https://doi.org/10.5665/sleep.3298); item wording in
  [Ru-SATED v4.0](https://sleep.pitt.edu/sites/default/files/assets/Ru-SATED%20v4.0_2024_06_04.pdf).) This is a
  judgment-based convention, not a validated clinical cut-off.
- The EU Working Time Directive defines "night time" as a period of at least 7 hours that includes 00:00 to
  05:00. ([Directive 2003/88/EC, Art. 2](https://eur-lex.europa.eu/eli/dir/2003/88/oj).) A legal definition,
  not a health one.

**Metrics that weight sleep by phase.**

| Metric | What it does | Needs |
|---|---|---|
| Sleep midpoint (clock) | Places main sleep on the 24 h clock | Start and end |
| MSFsc (Roenneberg et al., 2003, [J Biol Rhythms](https://doi.org/10.1177/0748730402239679)) | Free-day midpoint corrected for catch-up sleep: a chronotype estimate | Free-day labels |
| Social jetlag (Wittmann 2006) | Free-day minus work-day midpoint | Free-day labels |
| Composite Phase Deviation (Fischer et al., 2016, [Sci Rep](https://doi.org/10.1038/srep38601)) | Each day's distance from the chronotype midpoint and from yesterday's midpoint | Main sleep + a chronotype reference (MSFsc) |
| Interdaily stability, intradaily variability (Witting et al., 1990, [Biol Psychiatry](https://doi.org/10.1016/0006-3223(90)90523-5)) | How similar days are; how fragmented the day is | Built for hourly activity counts |
| Ru-SATED (Buysse 2014) | Six dimensions; "Timing" = midpoint in 02:00 to 04:00 | Questionnaire or diary |

My search found no validated metric that weights each minute of sleep by "how much night" it falls in.
Research measures this with the phase angle between melatonin onset and sleep, which needs saliva or blood
samples; that angle varies between people and with light history. (Wright et al., 2005,
[J Biol Rhythms](https://pubmed.ncbi.nlm.nih.gov/15834113/).) A clock-based night-overlap score would be
**speculative** (our own invention).

**Behaviour is only a rough proxy for the body clock.** People with the same MSFsc had dim-light melatonin onset
times spread over about 4 hours. (Kantermann et al., 2015, [J Biol Rhythms](https://pmc.ncbi.nlm.nih.gov/articles/PMC4580371).)
So any timing number from logs estimates the body clock loosely.

---

## 3. Measures computable from start and end times only

Notation: a sleep episode has start `S` and end `E` (instants with a time zone). Duration `D = E − S`.
Midpoint `M = S + D/2`, shown as local clock time. "Main sleep" is the main episode of a wake date; naps are
the others (SPEC B3 stores naps as separate entries).

**Midnight crossing.** Work on the continuous timeline (instants), never on clock times alone. For clock-time
averages (midpoint, onset, wake), use a circular mean: convert minutes `t` to an angle `θ = 2π·t/1440`, average
`sin θ` and `cos θ`, then `atan2` back. For spread, unwrap each value around that mean:
`d = ((t − mean + 720) mod 1440) − 720`, then take the ordinary SD of `d`.

| Measure | Formula | Minimum data | Naps and midnight | Validation | Easy to explain? |
|---|---|---|---|---|---|
| **SRI** (Phillips 2017) | `SRI = −100 + 200/(M(N−1)) · Σ_j Σ_i δ(s_i,j , s_i+1,j)`; M slots per day, N days, δ = 1 if the slot has the same state on consecutive days | Owner rule: ≥7 valid day pairs. SRI depends least on study length (Fischer 2021) | Naps included. Midnight is not special (fixed slot grid) | Strong: mortality (Windred 2024), DLMO (Phillips 2017), computed from diaries in Phillips 2017 | Medium: "how often you are in the same state at the same time on consecutive days" |
| **Mean midpoint** | Circular mean of main-sleep `M` | 7 nights is a common window (MCTQ uses a typical week) | Main sleep only; circular mean handles midnight | Strong as a timing marker (MCTQ family) | High: "middle of your sleep, on average" |
| **Mean onset / mean wake** | Circular mean of `S`, of `E` | 7 nights | Main sleep only | Onset: Nikbakhtian 2021 | High |
| **SD of midpoint** | SD of unwrapped `M` | >7 nights for an unbiased value (Fischer 2021) | Main sleep only | Moderate (Fischer 2021). This is the SPEC B3 "regularity" metric | High: "how much the middle of your sleep moves, in minutes" |
| **Social jetlag** | `mean M(free) − mean M(work)` | ≥1 free and ≥1 work night per week; better 2+ weeks | Main sleep only | Strong as association (Wittmann 2006; Roenneberg 2012). Sleep-corrected version (Jankowski, 2017, [Chronobiol Int](https://doi.org/10.1080/07420528.2017.1299162)) is disputed | Medium. **Needs free-day labels** |
| **MSFsc** | If `D_free ≤ D_work`: `MSF`. Else `MSF − (D_free − D_week)/2`, where `D_week` = weekly mean duration. Undefined if an alarm was used on free days. ([mctq package docs](https://docs.ropensci.org/mctq/reference/msf_sc.html), after Roenneberg 2003/2012) | Free and work days | Main sleep only | Strong for chronotype; ~4 h DLMO spread (Kantermann 2015) | Low to medium. **Needs free-day and alarm labels** |
| **Composite Phase Deviation** | `ΔCT_i = MSFsc − M_i`; `ΔDD_i = M_{i−1} − M_i`; `CPD_i = √(ΔCT_i² + ΔDD_i²)`; `CPD = mean CPD_i` (Fischer 2016) | Consecutive nights + MSFsc | Main sleep only | Moderate; designed for logs and shift work | Low. Needs MSFsc |
| **Interdaily stability** | `IS = N·Σ_h (x̄_h − x̄)² / (p·Σ_i (x_i − x̄)²)` on a 0/1 sleep series | >7 days (biased below that; Fischer 2021) | Naps included | Built for activity counts; overlaps with SRI | Low |
| **Intradaily variability** | `IV = N·Σ_{i≥2}(x_i − x_{i−1})² / ((N−1)·Σ_i (x_i − x̄)²)` | Several days | On a 0/1 series this mostly counts naps and transitions | Built for activity counts | Low |
| **Nap count and nap minutes** | Count and sum of non-main episodes per day | Any | Naps only | Napping evidence is confounded (section 2) | High |
| **Sleep in a fixed night window** | Minutes of sleep inside a window such as 00:00 to 05:00, or a yes/no for midpoint in 02:00 to 04:00 | Any | All episodes, or main only | 02:00 to 04:00 is a Ru-SATED convention; a minutes-in-window measure is **speculative** | High, but implies a target |

Data-quality notes:

- Diaries are standard in sleep research. The Consensus Sleep Diary records bedtime, sleep onset, wake time
  and naps. (Carney et al., 2012, [Sleep](https://pubmed.ncbi.nlm.nih.gov/22294820/).) It is designed for
  insomnia research and the authors call it a living document.
- Diaries cannot tell an unlogged nap from no nap. SRI will treat unlogged time as wake.

---

## 4. Solar time, light and location

**Evidence.**

- Across Germany, free-day mid-sleep tracked local sun time (east-west position), most clearly in small towns;
  city dwellers were later and less tied to the sun. (Roenneberg, Kumar and Merrow, 2007,
  [Curr Biol](https://doi.org/10.1016/j.cub.2006.12.011).) **Limited** (one country; I read press summaries only).
- A week of camping with only natural light moved melatonin onset earlier. (Wright et al., 2013,
  [Curr Biol](https://doi.org/10.1016/j.cub.2013.06.039).) **Limited** (n = 8; figures unverified).
- On the late-sunset side of US time-zone borders, people slept less, with health and economic costs.
  (Giuntella and Mazzonna, 2019, [J Health Econ](https://doi.org/10.1016/j.jhealeco.2019.03.007).) **Well
  supported design; cost figures unverified.**
- The AASM favours permanent standard time because it best matches circadian biology. (Rishi et al., 2020,
  [J Clin Sleep Med](https://pmc.ncbi.nlm.nih.gov/articles/PMC7954020); 2024 update
  [J Clin Sleep Med](https://pmc.ncbi.nlm.nih.gov/articles/PMC10758561).)

**So:** the body clock follows the sun more than the clock. The same 01:00 midpoint means a different solar phase
in western Spain and eastern Poland, or under daylight saving time.

**Feasibility offline with no location access (option only).**

- Sunrise, sunset and solar midnight can be computed offline from latitude, longitude and date with the public
  NOAA solar equations. No network is needed.
- The app already plans a **manually chosen city** for weather (SPEC E5 Environment, P2), with no location
  permission. That city could supply coordinates.
- Without a city, the device time zone gives only a rough guess: zones are wide and some (for example, China
  or Spain) are far from solar time. Error can be one to two hours or more.
- Risks: travel, a stale city, and daylight saving time changes. Within-person comparisons over a few weeks are
  barely affected; comparisons across seasons or moves are.
- **Recommendation: not in v1.** Keep clock time. If added later, show "midpoint relative to solar midnight"
  beside clock time, only when the person has picked a city.

---

## Recommendation

Numbers only, no judgment words. Each number is shown with how many nights it uses.

### A. Regularity: SRI (owner's choice)

- **Formula:** `SRI = −100 + 200 · (matching slots) / (compared slots)`, summed over all valid consecutive-day
  pairs. A slot matches when it has the same state (asleep or awake) on both days. With 48 slots per pair this
  equals the published `−100 + 200/(M(N−1)) · ΣΣ δ`. Range −100 to 100. (Phillips 2017; Fischer 2021.)
  **Well supported** as a measure.
- **Adaptation, not the published SRI:** published SRI uses 30-second to 1-minute epochs from actigraphy or
  fine diaries. 30-minute slots from a self-log are coarser. The app's values are **not comparable** with
  cohort figures such as Windred 2024, only with the same person's earlier values. **Speculative** as a
  health benchmark.
- **Slots:** 48 local clock slots per calendar day (00:00 to 24:00). A slot is "asleep" if at least 15 of its
  30 minutes are covered by any logged sleep (night or nap). (The 15-minute rule is a technical default,
  not from the literature.)
- **Valid day:** a calendar day is valid only if it is fully covered by logs: the night that ends on it and
  the night that ends on the next day are both logged. Unlogged time inside a valid day counts as wake.
- **Newest day:** today, and any day whose next night is not logged yet, is not valid. SRI always lags by one day.
- **Valid pair:** two consecutive valid days. If the stored time zone differs between them (travel), drop the
  pair. On a daylight-saving change day (same zone, 46 or 50 slots), compare only the clock slots that exist on
  both days; the denominator is the number of slots actually compared.
- **Window and minimum:** rolling last 14 days; show SRI only with ≥7 valid pairs (owner rule). Otherwise show
  "not enough nights" and the pair count.
- **Naps:** included (they are part of the sleep/wake signal, as in Fischer 2021).

### B. Timing (main sleep only)

1. **Mean midpoint**, clock time, circular mean, last 14 days, ≥7 nights. **Well supported** as a timing marker.
2. **Mean sleep onset** and **mean wake time**, same rules. **Well supported** to show; their health meaning
   is not monotonic (Nikbakhtian 2021).
3. **Midpoint spread**, SD of unwrapped midpoints in minutes, ≥7 nights. This is the SPEC B3 metric and
   complements SRI. **Moderately supported.**
4. **Social jetlag**: only if the owner adds a free-day flag (question 4). Otherwise leave it out. **Well
   supported** when the flag exists; a weekday/weekend proxy is weaker and wrong for shift workers.
5. **No target window by default.** Any window (02:00 to 04:00, 00:00 to 05:00) is a judgment. If the owner
   wants one, show it as a neutral number such as "nights with midpoint 02:00 to 04:00: 9 of 14".
   **Speculative as a health target.**

### C. Naps and day sleep

- **Main sleep** is the entry the person logs as the night, at any clock time. A night-shift worker's 09:00 to
  16:00 sleep is still main sleep. Its midpoint is shown as clock time (for example 12:30), so day sleep is
  visible as day sleep without any label.
- **Naps** (separate entries, SPEC B3) count in SRI, not in midpoint, onset, wake or spread.
- **Nap numbers:** naps per day and nap minutes per day, as plain counts.
- **For flare analysis:** offer these per-day values as candidate inputs: main-sleep midpoint, main-sleep
  duration, nap minutes, and the SRI of the 7 days before. Which ones go into the analysis is a later decision.

### D. Not recommended for v1

- Interdaily stability and intradaily variability: built for activity counts, overlap with SRI, and need long
  records. (Fischer 2021.)
- MSFsc and composite phase deviation: need free-day and alarm labels. Revisit if question 4 adds a free-day flag.
- Solar-time correction: option only (section 4).
- Any "night-weighted" sleep score: **speculative**; my search found no validated formula.

### What is well supported vs speculative

- **Well supported:** SRI as a regularity measure; midpoint, onset and wake as timing markers; including naps in
  SRI and excluding them from midpoint measures; the claim that day sleep at the wrong circadian phase differs
  from night sleep.
- **Limited:** links between timing and eczema or IBD flares; social jetlag and IBD; nap harms.
- **Speculative:** any fixed "good" window; any night-overlap score; the 15-minute slot rule; comparing the
  app's 30-minute SRI with published SRI values; whether any timing number predicts an individual's flares.

**The number that separates 03:00–11:00 from 22:00–06:00 is the mean midpoint** (07:00 vs 02:00). SRI cannot,
by design. Mean onset and wake show the same difference in another form.

---

## Questions for the owner

1. **SPEC B3 says regularity is "variation of sleep midpoint". You chose SRI. Which should the app show?**
   - A. SRI as the main regularity number, and midpoint spread (SD in minutes) beside it. (Recommended.)
   - B. SRI only; update SPEC B3.
   - C. Midpoint spread only.
   - D. Something else (write your own).

2. **Should the app have a target sleep window?**
   - A. No window. Show clock times only. (Recommended: the windows in the literature are conventions, and
     the app shows no judgments.)
   - B. Show a neutral count: "nights with midpoint 02:00 to 04:00" (Ru-SATED).
   - C. Show minutes asleep between 00:00 and 05:00 each night.
   - D. Something else (write your own).

3. **Do naps count in SRI?**
   - A. Yes, all logged sleep counts. (Recommended: matches how SRI is defined and studied.)
   - B. No, main sleep only.
   - C. Something else (write your own).

4. **Social jetlag needs to know which days are free days. How should the app get that?**
   - A. Leave social jetlag out of v1. (Recommended: no new input on the morning card.)
   - B. Add a "free day" toggle on the night card, and show social jetlag when there are enough of both.
   - C. Assume Friday and Saturday nights are free nights.
   - D. Something else (write your own).

5. **How is a night-shift worker's day sleep classified?**
   - A. The entry type decides: whatever the person logs as their night is main sleep, at any clock time.
     (Recommended.)
   - B. Clock time decides: sleep that starts between 18:00 and 06:00 is night; anything else is a nap.
   - C. Something else (write your own).

6. **Should timing use solar time?**
   - A. Not in v1; clock time only. (Recommended.)
   - B. Optional: if the person has chosen a weather city, also show midpoint relative to solar midnight.
   - C. Something else (write your own).

7. **What window does SRI use?**
   - A. Rolling last 14 days, shown when there are at least 7 valid day pairs. (Recommended.)
   - B. Exactly the last 7 valid pairs, however far back.
   - C. Something else (write your own).

---

## Sources (in order of first use)

- Nikbakhtian S et al. 2021. Accelerometer-derived sleep onset timing and cardiovascular disease incidence. https://academic.oup.com/ehjdh/article/2/4/658/6423198
- Knutson KL, von Schantz M. 2018. Chronotype, morbidity and mortality in UK Biobank. https://doi.org/10.1080/07420528.2018.1454458
- Jones SE et al. 2019. Genome-wide association analyses of chronotype in 697,828 individuals. https://www.nature.com/articles/s41467-018-08259-7
- Morris CJ et al. 2016. Circadian misalignment increases cardiovascular disease risk factors in humans. https://pubmed.ncbi.nlm.nih.gov/26858430/
- Vetter C et al. 2015. Aligning work and circadian time in shift workers. https://doi.org/10.1016/j.cub.2015.01.064
- Wittmann M et al. 2006. Social jetlag. https://doi.org/10.1080/07420520500545979
- Roenneberg T et al. 2012. Social jetlag and obesity. https://doi.org/10.1016/j.cub.2012.03.038
- Windred DP et al. 2024. Sleep regularity is a stronger predictor of mortality risk than sleep duration. https://doi.org/10.1093/sleep/zsad253
- Sletten TL et al. 2023. The importance of sleep regularity: NSF consensus. https://pubmed.ncbi.nlm.nih.gov/37684151/
- Phillips AJK et al. 2017. Irregular sleep/wake patterns (SRI). https://doi.org/10.1038/s41598-017-03171-4
- Irwin MR et al. 2016. Sleep disturbance, sleep duration and inflammation: meta-analysis. https://doi.org/10.1016/j.biopsych.2015.05.014
- Besedovsky L et al. 2019. The sleep-immune crosstalk. https://doi.org/10.1152/physrev.00010.2018
- Chakradeo PS et al. 2018. Chronotype, social jet lag, sleep debt and food timing in IBD. https://doi.org/10.1016/j.sleep.2018.08.002
- Swanson GR et al. 2022. Disrupted circadian rest-activity cycles in IBD. https://www.frontiersin.org/journals/medicine/articles/10.3389/fmed.2021.770491/full
- Ananthakrishnan AN et al. 2013. Sleep disturbance and risk of active disease in CD and UC. https://pubmed.ncbi.nlm.nih.gov/23376797/
- Ananthakrishnan AN et al. 2014. Sleep duration affects risk for ulcerative colitis. https://doi.org/10.1016/j.cgh.2014.04.021
- Fishbein AB et al. 2015. Nocturnal eczema: sleep and circadian rhythms. https://doi.org/10.1016/j.jaci.2015.08.028
- Arif MK et al. 2024. Severe atopic dermatitis, sleep disturbance, and low light exposure. https://doi.org/10.1093/sleep/zsad276
- Li WQ et al. 2013. Rotating night-shift work and risk of psoriasis. https://pmc.ncbi.nlm.nih.gov/articles/PMC3511636
- Dijk DJ, Czeisler CA. 1995. Circadian pacemaker and sleep homeostat. https://doi.org/10.1523/JNEUROSCI.15-05-03526.1995
- Åkerstedt T. 2003. Shift work and disturbed sleep/wakefulness. https://doi.org/10.1093/occmed/kqg046
- IARC Monographs Working Group. 2019. Carcinogenicity of night shift work. https://doi.org/10.1016/S1470-2045(19)30455-3
- Wang et al. 2024. Self-reported napping, CVD and mortality: meta-analysis. https://pmc.ncbi.nlm.nih.gov/articles/PMC11482734/
- Wang C et al. 2019. Sleep duration and naps with mortality and CVD (PURE). https://doi.org/10.1093/eurheartj/ehy695
- Yamada T et al. 2015. Daytime napping and CVD/mortality: dose-response meta-analysis. https://doi.org/10.5665/sleep.5246
- Fischer D, Klerman EB, Phillips AJK. 2021. Measuring sleep regularity. https://doi.org/10.1093/sleep/zsab103
- Buysse DJ. 2014. Sleep health: can we define it? https://doi.org/10.5665/sleep.3298
- Ru-SATED v4.0 questionnaire. 2024. https://sleep.pitt.edu/sites/default/files/assets/Ru-SATED%20v4.0_2024_06_04.pdf
- Directive 2003/88/EC (EU Working Time Directive). 2003. https://eur-lex.europa.eu/eli/dir/2003/88/oj
- Roenneberg T, Wirz-Justice A, Merrow M. 2003. Life between clocks (MCTQ). https://doi.org/10.1177/0748730402239679
- Fischer D, Vetter C, Roenneberg T. 2016. Composite phase deviation. https://doi.org/10.1038/srep38601
- Witting W et al. 1990. Rest-activity rhythm in aging and Alzheimer's disease (IS/IV). https://doi.org/10.1016/0006-3223(90)90523-5
- Wright KP et al. 2005. Intrinsic period and light intensity determine the phase relationship between melatonin and sleep. https://pubmed.ncbi.nlm.nih.gov/15834113/
- Kantermann T et al. 2015. MEQ and MCTQ versus DLMO. https://pmc.ncbi.nlm.nih.gov/articles/PMC4580371
- Jankowski KS. 2017. Social jet lag: sleep-corrected formula. https://doi.org/10.1080/07420528.2017.1299162
- mctq R package, msf_sc reference. https://docs.ropensci.org/mctq/reference/msf_sc.html
- Carney CE et al. 2012. The Consensus Sleep Diary. https://pubmed.ncbi.nlm.nih.gov/22294820/
- Roenneberg T, Kumar CJ, Merrow M. 2007. The human circadian clock entrains to sun time. https://doi.org/10.1016/j.cub.2006.12.011
- Wright KP et al. 2013. Entrainment to the natural light-dark cycle. https://doi.org/10.1016/j.cub.2013.06.039
- Giuntella O, Mazzonna F. 2019. Sunset time and social jetlag. https://doi.org/10.1016/j.jhealeco.2019.03.007
- Rishi MA et al. 2020. Daylight saving time: AASM position statement. https://pmc.ncbi.nlm.nih.gov/articles/PMC7954020
- Rishi MA et al. 2024. Permanent standard time is the optimal choice. https://pmc.ncbi.nlm.nih.gov/articles/PMC10758561

## Unverified items

- All DOIs in the sources list were resolved through doi.org on 2026-12-07 and match author, year and title.
- These findings come from abstracts, search summaries or my own knowledge, not from reading the full paper:
  Irwin 2016 (which sleep measures were linked to CRP and IL-6), Besedovsky 2019, Vetter 2015, Roenneberg 2012,
  Wittmann 2006, Dijk and Czeisler 1995, Åkerstedt 2003, IARC 2019, PURE 2019, Yamada 2015 (shape of the
  dose-response), Morris 2016 (exact protocol), Roenneberg 2007, Wright 2013, Giuntella 2019, Arif 2024,
  Witting 1990 (IS and IV formulas taken from Fischer 2021), Wright 2005.
- The EU directive URL and article number were not opened.
- The MSFsc formula is taken from the mctq package documentation, which cites Roenneberg 2003 and 2012; the
  original papers were not opened.
- Online publication years differ for some papers (Windred and Arif online 2023, issue 2024; PURE online 2018,
  issue 2019). The report uses the issue year.
