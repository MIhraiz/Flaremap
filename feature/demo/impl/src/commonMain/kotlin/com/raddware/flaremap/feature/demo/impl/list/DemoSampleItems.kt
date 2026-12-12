package com.raddware.flaremap.feature.demo.impl.list

import com.raddware.flaremap.core.localization.AppLanguage
import com.raddware.flaremap.feature.demo.impl.demoStrings

/**
 * The five sample items in [language], with the same ids, names and text as `feature:demodetail`'s sample details
 * (REVIEW.md L1). The names start with different letters in English, for the rows' letter circles; Dune sample has no
 * text, so its detail shows the empty state. They are data the list shows as content (L10N-05).
 */
internal fun sampleDemoItems(language: AppLanguage): List<DemoItem> {
    val samples = demoStrings(language).samples
    return listOf(
        DemoItem(id = "1", title = samples.amberTitle, line = samples.amberLine),
        DemoItem(id = "2", title = samples.birchTitle, line = samples.birchLine),
        DemoItem(id = "3", title = samples.cedarTitle, line = samples.cedarLine),
        DemoItem(id = "4", title = samples.duneTitle, line = null),
        DemoItem(id = "5", title = samples.emberTitle, line = samples.emberLine),
    )
}
