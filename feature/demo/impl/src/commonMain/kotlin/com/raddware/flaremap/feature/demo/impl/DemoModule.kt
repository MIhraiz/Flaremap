package com.raddware.flaremap.feature.demo.impl

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module

/**
 * Listed by the `:composeApp` Koin application from C11 (ADR 0005). The gap demo's application scope (gap 4) is the
 * app's, from `core:common` (C30).
 */
@Module
@ComponentScan
public class DemoModule
