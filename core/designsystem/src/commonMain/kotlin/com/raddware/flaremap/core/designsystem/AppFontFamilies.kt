package com.raddware.flaremap.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import flaremap.core.designsystem.generated.resources.Res
import flaremap.core.designsystem.generated.resources.alexandria_variable
import flaremap.core.designsystem.generated.resources.atkinson_hyperlegible_next_medium
import flaremap.core.designsystem.generated.resources.atkinson_hyperlegible_next_regular
import flaremap.core.designsystem.generated.resources.atkinson_hyperlegible_next_semibold
import flaremap.core.designsystem.generated.resources.bricolage_grotesque_bold
import flaremap.core.designsystem.generated.resources.ibm_plex_sans_arabic_medium
import flaremap.core.designsystem.generated.resources.ibm_plex_sans_arabic_regular
import flaremap.core.designsystem.generated.resources.ibm_plex_sans_arabic_semibold
import org.jetbrains.compose.resources.Font

/**
 * The bundled families (`DESIGN_SYSTEM.md` section 4, ADR 0007): [display] for numbers and titles, [text] for
 * everything else. Only the weights the type roles use are bundled.
 */
@Immutable
internal class AppFontFamilies(val display: FontFamily, val text: FontFamily)

/** Bricolage Grotesque 700 and Atkinson Hyperlegible Next 400, 500 and 600 (section 4.1). */
@Composable
internal fun latinFontFamilies(): AppFontFamilies {
    val display = Font(Res.font.bricolage_grotesque_bold, FontWeight.Bold)
    val regular = Font(Res.font.atkinson_hyperlegible_next_regular, FontWeight.Normal)
    val medium = Font(Res.font.atkinson_hyperlegible_next_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.atkinson_hyperlegible_next_semibold, FontWeight.SemiBold)
    return remember(display, regular, medium, semiBold) {
        AppFontFamilies(display = FontFamily(display), text = FontFamily(regular, medium, semiBold))
    }
}

/**
 * Alexandria 700 and IBM Plex Sans Arabic 400, 500 and 600 (section 4.2). Alexandria ships only as a variable font;
 * the weight selects its instance.
 */
@Composable
internal fun arabicFontFamilies(): AppFontFamilies {
    val display = Font(Res.font.alexandria_variable, FontWeight.Bold)
    val regular = Font(Res.font.ibm_plex_sans_arabic_regular, FontWeight.Normal)
    val medium = Font(Res.font.ibm_plex_sans_arabic_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold)
    return remember(display, regular, medium, semiBold) {
        AppFontFamilies(display = FontFamily(display), text = FontFamily(regular, medium, semiBold))
    }
}
