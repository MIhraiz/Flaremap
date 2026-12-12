package com.raddware.flaremap.feature.demodetail.impl

import com.raddware.flaremap.core.localization.AppLanguage

/** The five sample details in [language], in the order of their ids; Dune sample's text is blank. */
internal fun sampleDemoDetails(language: AppLanguage): List<DemoDetail> {
    val samples = demoDetailStrings(language).samples
    return listOf(
        DemoDetail(id = "1", title = samples.amberTitle, note = samples.amberNote),
        DemoDetail(id = "2", title = samples.birchTitle, note = samples.birchNote),
        DemoDetail(id = "3", title = samples.cedarTitle, note = samples.cedarNote),
        DemoDetail(id = "4", title = samples.duneTitle, note = ""),
        DemoDetail(id = "5", title = samples.emberTitle, note = samples.emberNote),
    )
}
