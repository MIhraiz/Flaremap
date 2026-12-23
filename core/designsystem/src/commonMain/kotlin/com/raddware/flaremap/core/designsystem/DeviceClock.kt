package com.raddware.flaremap.core.designsystem

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable

/**
 * Whether the device uses the 24 hour clock, for [timeOfDay] (UI-03; `SPEC.md` J4). It is Material's own answer,
 * the one [AppTimeInput] draws AM and PM by, so a shown time and a typed one agree. Material keeps it with the
 * screen's saved state, so a change of the device's setting shows once the screen is made again. A screen reads it
 * once and hands the answer to its rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun deviceUses24HourClock(): Boolean = rememberTimePickerState().is24hour
