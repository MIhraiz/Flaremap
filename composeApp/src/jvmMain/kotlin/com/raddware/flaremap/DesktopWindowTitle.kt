package com.raddware.flaremap

/** The desktop window's title: the app's name from the app's strings, in the device's language (ADR 0012). */
public fun appWindowTitle(): String = appStrings(deviceLanguage()).shell.appName
