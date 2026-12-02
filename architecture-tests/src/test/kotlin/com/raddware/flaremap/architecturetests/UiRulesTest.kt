package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import kotlin.test.Test

private const val DESIGN_SYSTEM = "core/designsystem"

/** A raw colour, size or shape: the design system's tokens and components are the only way to get one (UI-01). */
private val RAW_STYLE = Regex(
    """\.\s*(?:dp|sp)\b|\bColor\s*\(|\bColor\s*\.\s*\w+""" +
        """|\b(?:Rounded|Cut|AbsoluteRounded|AbsoluteCut)CornerShape\b""" +
        """|\b(?:CircleShape|RectangleShape|GenericShape)\b""",
)
private val MATERIAL = Regex("""\bcompose\s*\.\s*material3?\s*\.""")

/** A string literal as the text of a `Text`, or as a content description; the code view keeps the quotes (UI-03). */
private val LITERAL_TEXT = Regex(
    """\b\w*Text\s*\(\s*(?:text\s*=\s*)?"""" +
        """|\b[A-Z]\w*\s*\((?:[^()]*\([^()]*\))*[^()]*\btext\s*=\s*"""" +
        """|\bcontentDescription\s*=\s*"""",
)

/** The ways to say left and right instead of start and end (UI-05). */
private val LEFT_RIGHT = Regex(
    """\b(?:Arrangement|TextAlign|Alignment|Absolute\w+)\s*\.\s*(?:Top|Center|Bottom)?(?:Left|Right)\b""" +
        """|\b(?:Top|Center|Bottom)(?:Left|Right)\b""" +
        """|\b(?:Arrangement|Alignment)\s*\.\s*Absolute\b""" +
        """|\babsolute(?:Padding|Offset|SpacedBy|Aligned)\b""" +
        """|\bAbsolute(?:Alignment|RoundedCornerShape|CutCornerShape)\b""" +
        """|\b(?:padding|PaddingValues|DpRect|Rect|WindowInsets|Insets)\s*\([^()]*\b(?:left|right)\s*=(?!=)""",
)

/**
 * A height that does not follow its content, or a ceiling on it; `IntrinsicSize` is the content's own (UI-15). Icons,
 * images, avatars, dividers and indicators may have fixed sizes, so `size` is not read; a `Spacer` holds no content, so
 * `Spacer(Modifier.height(...))` is not read either.
 */
private val FIXED_HEIGHT = Regex(
    """(?<!\bSpacer\s{0,3}\(\s{0,3}(?:modifier\s{0,3}=\s{0,3})?Modifier\s{0,3})""" +
        """\.\s*(?:height|requiredHeight)\s*\((?!\s*IntrinsicSize\b)|\.\s*heightIn\s*\([^()]*\bmax\s*=""",
)
private val PREVIEW_PARAMETER = Regex("""@PreviewParameter\(\s*(\w+)::class""")

class UiRulesTest {
    @Test
    fun `UI-01 raw colours, sizes and shapes are in the design system only, tests included`() {
        val files = appFiles().filterNot { it.module == DESIGN_SYSTEM }

        assertNone(matches(files.code(), RAW_STYLE).map { "UI-01: $it" })
    }

    @Test
    fun `UI-02 Material is imported in the design system only`() {
        assertNone(matches(appFiles().filterNot { it.module == DESIGN_SYSTEM }.code(), MATERIAL).map { "UI-02: $it" })
    }

    @Test
    fun `UI-03 no string literal is a text or a content description`() {
        assertNone(matches(Sources.production.code(), LITERAL_TEXT).map { "UI-03: $it" })
    }

    @Test
    fun `UI-05 layout says start and end, not left and right`() {
        assertNone(matches(appFiles().code(), LEFT_RIGHT).map { "UI-05: $it" })
    }

    @Test
    fun `UI-06 a when over a ScreenPhase has no else`() {
        val violations = appFiles().flatMap { file ->
            whenBlocks(file.code)
                .filter { it.hasElse && isOverPhase(it) }
                .map { "${file.path}:${it.line}: a when over a phase has an else branch" }
        }

        assertNone(violations.map { "UI-06: $it" })
    }

    @Test
    fun `UI-07 each Screen file has a private preview fed by a concrete provider and wrapped in AppPreview`() {
        val screens = Sources.production.filter { it.module.startsWith("feature/") && it.path.endsWith("Screen.kt") }
            .expectFound("Screen files")
        val providers = Sources.files.flatMap { file ->
            file.ko.classes().map { Triple(file.module, it.name, it) }
        }
        val violations = screens.flatMap { file ->
            val previews = file.ko.functions().filter { file.isAnnotated(it, "Preview") }
            if (previews.isEmpty()) return@flatMap listOf("${file.path} has no preview")
            previews.flatMap { preview ->
                val where = "${file.path}: ${preview.name}"
                val provider = PREVIEW_PARAMETER.find(
                    preview.parameters.flatMap { it.annotations }.joinToString { it.text },
                )
                    ?.groupValues?.get(1)
                listOfNotNull(
                    "$where is not private".takeUnless { preview.hasPrivateModifier },
                    "$where does not call AppPreview".takeUnless {
                        Regex("""\bAppPreview\s*\(""").containsMatchIn(preview.text)
                    },
                    when {
                        provider == null -> "$where has no @PreviewParameter"
                        provider == "PreviewConfigProvider" -> null
                        else -> providerProblem(file.module, provider, providers)?.let { "$where: $it" }
                    },
                )
            }
        }

        assertNone(violations.map { "UI-07: $it" })
    }

    @Test
    fun `UI-15 no fixed height outside the design system`() {
        val files = Sources.production.filterNot { it.module == DESIGN_SYSTEM }

        assertNone(matches(files.code(), FIXED_HEIGHT).map { "UI-15: $it" })
    }

    /** Every Kotlin file of the app, which is not its build tooling. */
    private fun appFiles(): List<SourceFile> =
        Sources.files.filter { it.module != BUILD_LOGIC && it.module != ARCHITECTURE_TESTS }

    private fun isOverPhase(block: WhenBlock): Boolean =
        block.subject?.let { PHASE.containsMatchIn(it) } == true || block.conditions.any { PHASE.containsMatchIn(it) }

    /** Null when [name], found in [module], is a concrete subclass of the design system's base provider. */
    private fun providerProblem(
        module: String,
        name: String,
        classes: List<Triple<String, String, KoClassDeclaration>>,
    ): String? {
        val provider = classes.singleOrNull { (where, className) -> where == module && className == name }?.third
        return when {
            name == BASE_PROVIDER -> "$name is the abstract base, not a concrete provider"

            provider == null -> "$name is not a class of this module"

            provider.hasAbstractModifier -> "$name is abstract"

            provider.parents().none { it.text.substringBefore('<').trim().substringAfterLast('.') == BASE_PROVIDER } ->
                "$name does not extend $BASE_PROVIDER"

            else -> null
        }
    }
}

private val PHASE = Regex("""\bphase\b|\bScreenPhase\b""")
private const val BASE_PROVIDER = "ThemedPreviewParameterProvider"
