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
    fun `ADR 0007 the system's theme is read in two places only, each as a parameter's default`() {
        // So the app's own choice decides light or dark, in either direction, for the colours and the images alike.
        val reads = Sources.production.associate { it.path to it.systemThemeReads() }
        val unexpected = reads.flatMap { (path, found) ->
            found.filter { it.parameter == null || SYSTEM_THEME_READS[path] != it.parameter }
                .map { "ADR 0007: $path reads the system theme (`${it.text}`) where it is not allowed" }
        }
        val missing = SYSTEM_THEME_READS.filter { (path, parameter) ->
            reads[path].orEmpty().count { it.parameter == parameter } != 1
        }.map { (path, parameter) -> "ADR 0007: $path should read the system theme once, as `$parameter`'s default" }

        assertNone(unexpected + missing)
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

    /**
     * ADR 0010, decision 2: a feature that declares its own failure kinds, direct subtypes of `ScreenError.Specific`,
     * words each through `core:ui`'s `specificErrorSlot<Kind>` in its module, and each screen in a kind's package that
     * draws a phase gives `ScreenStateLayout` an error slot from that helper for a kind of its package. Otherwise a
     * kind would quietly get the generic message.
     */
    @Test
    fun `UI-16 a feature's own failure kinds are worded through specificErrorSlot`() {
        val features = Sources.production.filter { it.module.startsWith("feature/") }
        val kinds = features.flatMap { file -> specificKinds(file).map { Triple(file.module, file.packageName, it) } }
            .expectFoundIf(Sources.hasModule("feature/people/impl"), "ScreenError.Specific kinds in features")
        val unworded = kinds.groupBy({ it.first }, { it.third }).flatMap { (module, moduleKinds) ->
            val slotted = features.filter { it.module == module }
                .flatMap { file -> slotKinds(file.code, file.namesOf(SLOT_HELPER)) }
                .toSet()
            moduleKinds.filterNot { it in slotted }
                .map { "$module declares $it but builds no error slot with $SLOT_HELPER<$it>" }
        }
        val screens = kinds.groupBy({ it.first to it.second }, { it.third }).flatMap { (place, packageKinds) ->
            features.filter { it.module == place.first && it.packageName == place.second }
                .filter { it.path.endsWith("Screen.kt") && LAYOUT.containsMatchIn(it.code) }
                .filter { file -> slotKinds(file.code, file.namesOf(SLOT_HELPER)).none { it in packageKinds } }
                .map { "${it.path} draws a phase without an error slot from $SLOT_HELPER<one of $packageKinds>" }
        }

        assertNone((unworded + screens).map { "UI-16: $it" })
    }

    @Test
    fun `UI-15 no fixed height outside the design system`() {
        val files = Sources.production.filterNot { it.module == DESIGN_SYSTEM }

        assertNone(matches(files.code(), FIXED_HEIGHT).map { "UI-15: $it" })
    }

    /** Every Kotlin file of the app, which is not its build tooling. */
    private fun appFiles(): List<SourceFile> =
        Sources.files.filter { it.module != BUILD_LOGIC && it.module != ARCHITECTURE_TESTS }

    /** The interfaces, classes and objects of [file] whose own parents include `ScreenError.Specific`. */
    private fun specificKinds(file: SourceFile): List<String> {
        val errorNames = file.namesOf("ScreenError")
        val specificNames = file.namesOf("$SCREEN_ERROR.Specific") - "$SCREEN_ERROR.Specific" +
            listOfNotNull("Specific".takeIf { SPECIFIC_IMPORT.containsMatchIn(file.code) })
        val types = file.ko.interfaces(includeNested = true).map { it.name to it.parents() } +
            file.ko.classes(includeNested = true).map { it.name to it.parents() } +
            file.ko.objects(includeNested = true).map { it.name to it.parents() }
        return types.filter { (_, parents) ->
            parents.any { parent ->
                val name = parent.text.substringBefore('<').trim()
                name in specificNames || errorNames.any { name == "$it.Specific" || name.endsWith(".$it.Specific") }
            }
        }.map { it.first }
    }

    /** The type arguments of every `specificErrorSlot<T>` call in [code], under any of [names]. */
    private fun slotKinds(code: String, names: Set<String>): List<String> = names.flatMap { name ->
        Regex("""\b${Regex.escape(name)}\s*<\s*(\w+)\s*>\s*[({]""").findAll(code).map { it.groupValues[1] }.toList()
    }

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
private const val SLOT_HELPER = "specificErrorSlot"
private const val SCREEN_ERROR = "com.raddware.flaremap.core.mvi.ScreenError"
private val LAYOUT = Regex("""\bScreenStateLayout\s*\(""")

/** `import ...ScreenError.Specific` with no alias, which lets a file say `Specific` alone. */
private val SPECIFIC_IMPORT = Regex("""\bimport\s+${Regex.escape(SCREEN_ERROR)}\.Specific\s*$""", RegexOption.MULTILINE)
