package com.raddware.flaremap.feature.people.impl

/** A notice in State with the sequence number the Reducer gave it, so it is named by that number, not its value. */
internal data class NoticeEntry<N>(val id: Int, val notice: N)
