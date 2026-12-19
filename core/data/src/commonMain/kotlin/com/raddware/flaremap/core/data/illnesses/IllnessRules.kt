package com.raddware.flaremap.core.data.illnesses

/**
 * The rules every [IllnessRepository] applies, in one place so the Room implementation and the fake agree. Public so
 * a screen can apply the same rules before it saves.
 */
public object IllnessRules {
    /** The name as stored, for an illness or a metric: [name] without surrounding spaces, or `null` if blank. */
    public fun validName(name: String): String? = name.trim().takeIf { it.isNotEmpty() }

    /**
     * [details] as stored, or `null` when they cannot be saved: a blank name, or no direction on a type that has one.
     * A type without a direction is stored with [MetricDirection.None] whatever was passed, and only a count keeps its
     * unit, trimmed (`null` when blank).
     */
    public fun validMetric(details: MetricDetails): MetricDetails? {
        val name = validName(details.name)
        val noDirection = details.type.hasDirection && details.direction == MetricDirection.None
        if (name == null || noDirection) return null
        val direction = if (details.type.hasDirection) details.direction else MetricDirection.None
        val unit = if (details.type.hasUnit) details.unit?.trim()?.takeIf { it.isNotEmpty() } else null
        return details.copy(name = name, direction = direction, unit = unit)
    }

    /**
     * Whether saving [edited] (already through [validMetric]) over [current] needs a new metric: a change of type or
     * unit retires [current] and starts one that replaces it; anything else changes [current] in place (Q7).
     */
    public fun needsReplacement(current: Metric, edited: MetricDetails): Boolean =
        replaces(current.type, current.unit, edited)

    /**
     * The same rule for a metric known by its details, as a form that is not saved yet has it: whether saving [edited]
     * over [current] starts a new metric (S860). Both units are as [validMetric] gives them.
     */
    public fun needsReplacement(current: MetricDetails, edited: MetricDetails): Boolean =
        replaces(current.type, current.unit, edited)

    private fun replaces(type: MetricType, unit: String?, edited: MetricDetails): Boolean =
        type != edited.type || unit != edited.unit

    /**
     * The first of [names], the metrics of one illness that are active together, that names two of them, trimmed, or
     * `null` when each is named once (owner, 2026-12-19, S856). Two names are the same when they differ only in case or
     * in the spaces around them (S858).
     */
    public fun repeatedName(names: List<String>): String? {
        val seen = mutableSetOf<String>()
        return names.firstOrNull { !seen.add(nameKey(it)) }?.trim()
    }

    /** Whether one of [others] is the same name as [name], compared as [repeatedName] does. */
    public fun isNameTaken(name: String, others: List<String>): Boolean = others.any { nameKey(it) == nameKey(name) }

    private fun nameKey(name: String): String = name.trim().lowercase()

    /**
     * Whether the ids an edit lists ([IllnessRepository.saveEdits]) can be saved over [activeIds]: each names an active
     * metric and none is listed twice. An active metric left out is retired, so the edit need not list them all.
     */
    public fun isValidEdit(activeIds: List<String>, editedIds: List<String>): Boolean =
        editedIds.toSet().size == editedIds.size && activeIds.containsAll(editedIds)

    /** Whether [orderedIds] lists every id of [activeIds] exactly once and nothing else, in any order. */
    public fun isCompleteOrder(activeIds: List<String>, orderedIds: List<String>): Boolean =
        orderedIds.size == activeIds.size && orderedIds.toSet() == activeIds.toSet()
}
