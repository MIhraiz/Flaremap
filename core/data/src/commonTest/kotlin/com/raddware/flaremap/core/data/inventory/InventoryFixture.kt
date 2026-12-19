package com.raddware.flaremap.core.data.inventory

import com.raddware.flaremap.core.data.AppDatabase
import com.raddware.flaremap.core.data.people.execute

/** 2026-12-18 at 08:30 in UTC, and that day (days since 1970-01-01). */
internal const val MORNING: Long = 1_797_582_600_000

internal const val DAY: Long = 20_805

private const val HOUR = 3_600_000L

/**
 * At least one row in every table, every nullable column set in at least one row. Sam ("Me") and Alex, who is hidden;
 * Sam has an active and an archived illness. A test adds no row of its own, so each count below is a fact of this one
 * fixture.
 */
internal suspend fun AppDatabase.fillEveryTable() {
    val rows = listOf(
        "setting VALUES ('theme_mode', 'Dark')",
        "person VALUES ('sam', 'Sam', 'rose', 'arch', 'me', 0, 0, $MORNING)",
        "person VALUES ('alex', 'Alex, \"Al\"', 'blue', 'pill', 'cared_for', 1, 1, $MORNING)",
        "illness VALUES ('i1', 'sam', 'Eczema', 'rose', 'arch', 'eczema', 0, NULL, $MORNING)",
        "illness VALUES ('i2', 'sam', 'Asthma', 'blue', 'pill', NULL, 1, $MORNING, $MORNING)",
        "metric VALUES ('m1', 'sam', 'i1', 'scale', 'Itch', 1, 'lower', NULL, 0, NULL, NULL)",
        "metric VALUES ('m2', 'sam', 'i1', 'count', 'Spots', 0, 'lower', 'spots', 1, NULL, 'm0')",
        "metric VALUES ('m3', 'sam', 'i1', 'body_area', 'Areas', 0, 'none', NULL, 2, NULL, NULL)",
        "metric VALUES ('m4', 'sam', 'i1', 'note', 'Notes', 0, 'none', NULL, 3, $MORNING, NULL)",
        "metric VALUES ('m5', 'sam', 'i1', 'yes_no', 'Slept badly', 0, 'none', NULL, 4, NULL, NULL)",
        "check_in VALUES ('c1', 'sam', $MORNING, 'UTC', $DAY, 'Felt\ntired', 1, 1, $MORNING, $MORNING)",
        "illness_entry VALUES ('e1', 'sam', 'c1', 'i1', $DAY, 'sheet')",
        "metric_value VALUES ('v1', 'sam', 'e1', 'm1', 7.0, NULL, 1)",
        "metric_value VALUES ('v2', 'sam', 'e1', 'm2', 3.0, NULL, 0)",
        "metric_value VALUES ('v3', 'sam', 'e1', 'm3', NULL, NULL, 0)",
        "metric_value VALUES ('v4', 'sam', 'e1', 'm4', NULL, '=SUM(A1)', 0)",
        "metric_value VALUES ('v5', 'sam', 'e1', 'm5', 1.0, NULL, 0)",
        "region_value VALUES ('sam', 'v3', 'front_face', 5)",
        "region_value VALUES ('sam', 'v3', 'back_neck', 2)",
        "tracker_switch VALUES ('sam', 'water', 1)",
        "food_tag VALUES ('t1', NULL, NULL, 'dairy')",
        "food_tag VALUES ('t2', 'Oats', 'oats', NULL)",
        "usual_meal VALUES ('u1', 'sam', 'Porridge', 's', 1)",
        "usual_meal_tag VALUES ('sam', 'u1', 't1')",
        "meal VALUES ('f1', 'sam', 'Porridge', 's', $MORNING, 'UTC', $DAY, 0, 'u1')",
        "meal VALUES ('f2', 'alex', NULL, 'l', ${MORNING + 4 * HOUR}, 'Asia/Amman', $DAY, 1, NULL)",
        "meal_tag VALUES ('sam', 'f1', 't1')",
        "meal_tag VALUES ('sam', 'f1', 't2')",
        "tracker_entry VALUES ('k1', 'sam', 'stress', $MORNING, 'UTC', $DAY, 4, 'c1', NULL)",
        "tracker_entry VALUES ('k2', 'sam', 'water', $MORNING, 'UTC', $DAY, 2, NULL, 'f1')",
        "tracker_entry VALUES ('k3', 'sam', 'exercise', ${MORNING + HOUR}, 'UTC', $DAY, 30, NULL, NULL)",
        "tracker_entry VALUES ('k4', 'alex', 'water', $MORNING, 'UTC', $DAY, 1, NULL, NULL)",
        "person_setting VALUES ('sam', 'work_days', '1,2,3')",
        "night VALUES ('n1', 'sam', ${MORNING - 9 * HOUR}, ${MORNING - HOUR}, 'UTC', $DAY, 4, 2, 'i1', 'work')",
        "night_tag VALUES ('sam', 'n1', 'late_meal')",
        "night_tag VALUES ('sam', 'n1', 'screens')",
        "nap VALUES ('p1', 'alex', ${MORNING + 5 * HOUR}, 25, 'UTC', $DAY)",
        "treatment VALUES ('r1', 'sam', 'Cream', 'cream', 'Thin layer', 0, '1,2,3,4,5,6,7', ${DAY - 8}, $DAY, 1)",
        "treatment VALUES ('r2', 'sam', 'Inhaler', 'med', NULL, 1, '', $DAY, NULL, 0)",
        "treatment_time VALUES ('sam', 'r1', 480)",
        "treatment_time VALUES ('sam', 'r1', 1200)",
        "treatment_illness VALUES ('sam', 'r1', 'i1')",
        "dose VALUES ('d1', 'sam', 'r1', $DAY, 480, 'taken', $MORNING, 'UTC', NULL)",
        "dose VALUES ('d2', 'sam', 'r1', $DAY, 1200, 'skipped', $MORNING, 'UTC', 'Ran out')",
        "flare_setting VALUES ('i1', 'sam', 6.5, 4)",
        "flare_mode VALUES ('i1', 'sam', $MORNING, 'manual')",
        "episode VALUES ('s1', 'sam', 'i1', ${DAY - 3}, $DAY, 8.5, 'detected', 0, 1)",
        "episode_exclusion VALUES ('x1', 'sam', 'i1', ${DAY - 9}, ${DAY - 8})",
        "insight_seen VALUES ('sam', 'weekday', 'i1', $DAY)",
    )
    rows.forEach { execute("INSERT INTO $it") }
}
