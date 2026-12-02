package com.raddware.flaremap.architecturetests

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.provider.KoAnnotationProvider
import com.lemonappdev.konsist.api.provider.KoParentProvider
import kotlin.test.Test

private const val SAVED_ROUTE_ANNOTATION = "Serializable"

private val SMALL_VALUES = setOf("String", "Int", "Long", "Short", "Byte", "Boolean", "Float", "Double", "Char")
private const val APP_MODULE = "composeApp"

class NavigationRulesTest {
    @Test
    fun `NAV-01 a route is saved, in an api package, and carries ids and small values`() {
        val violations = routes().flatMap { route ->
            val where = "${route.file.path}: ${route.name}"
            val parameters = (route.ko as? KoClassDeclaration)?.primaryConstructor?.parameters.orEmpty()
            listOfNotNull(
                "$where is not annotated as saved with the back stack".takeUnless {
                    route.file.isAnnotated(route.ko, SAVED_ROUTE_ANNOTATION)
                },
                "$where is not in an api package".takeUnless { "api" in route.file.packageName.split('.') },
            ) + parameters.filterNot { isSmallValue(it.type.text) }
                .map { "$where takes ${it.name}: ${it.type.text}, not an id or a small value" }
        }

        assertNone(violations.map { "NAV-01: $it" })
    }

    @Test
    fun `NAV-02 each feature api declares one Navigation interface`() {
        val violations = Sources.modules.filter { it.startsWith("feature/") && it.endsWith("/api") }
            .mapNotNull { module ->
                val feature = module.removePrefix("feature/").removeSuffix("/api")
                val declared = Sources.production.filter { it.module == module }
                    .flatMap { file -> file.ko.interfaces().map { it.name } }
                    .filter { it.endsWith(NAVIGATION) }
                val expected = declared.filter { it.equals("$feature$NAVIGATION", ignoreCase = true) }
                "$module declares ${declared.size} Navigation interfaces ($declared), expected one for $feature"
                    .takeUnless { declared.size == 1 && expected.size == 1 }
            }

        assertNone(violations.map { "NAV-02: $it" })
    }

    @Test
    fun `NAV-02 a Navigation interface is declared in a feature api module only`() {
        val violations = Sources.production.flatMap { file ->
            file.ko.interfaces().filter { it.name.endsWith(NAVIGATION) }
                .filterNot { file.module.startsWith("feature/") && file.module.endsWith("/api") }
                .map { "${file.path}: ${it.name} is not in a feature api module" }
        }

        assertNone(violations.map { "NAV-02: $it" })
    }

    @Test
    fun `NAV-02 the app implements each Navigation, and a feature test has one recording fake`() {
        val interfaces = Sources.production.flatMap { file -> file.ko.interfaces().map { it.name } }
            .filter { it.endsWith(NAVIGATION) }.toSet()
        val outsideApp = Sources.files.filterNot { it.module == APP_MODULE }.flatMap(::typesOf)
            .map { it to it.parents.filter { parent -> parent in interfaces } }
            .filter { (_, implemented) -> implemented.isNotEmpty() }
        val violations = outsideApp.flatMap { (type, implemented) ->
            implemented.mapNotNull { parent ->
                "${type.file.path}: ${type.name} implements $parent outside $APP_MODULE, not as Fake$parent in a test"
                    .takeUnless { type.file.isTest && type.name == "Fake$parent" }
            }
        } + outsideApp.flatMap { (type, implemented) -> implemented.map { it to type.name } }
            .groupBy({ it.first }, { it.second }).filterValues { it.size > 1 }
            .map { (parent, fakes) -> "$parent has several implementers outside $APP_MODULE: $fakes" }

        assertNone(violations.map { "NAV-02: $it" })
    }

    @Test
    fun `NAV-03 no feature module mentions Navigator`() {
        val files = Sources.files.filter { it.module.startsWith("feature/") }.expectFound("feature files")

        assertNone(matches(files.code(), Regex("""\bNavigator\b""")).map { "NAV-03: $it" })
    }

    private fun isSmallValue(type: String): Boolean =
        type.removeSuffix("?").let { it in SMALL_VALUES || it.endsWith("Id") }

    /** Everything that is a `NavKey`, directly or through a parent, outside tests, whose keys are not saved. */
    private fun routes(): List<Route> {
        val types = Sources.production.flatMap { typesOf(it) + interfacesOf(it) }
        val keys = mutableSetOf("NavKey")
        do {
            val before = keys.size
            keys += types.filter { type -> type.parents.any { it in keys } }.map { it.name }
        } while (keys.size > before)
        return types.filter { type -> !type.isInterface && type.parents.any { it in keys } }.expectFound("routes")
    }

    private fun typesOf(file: SourceFile): List<Route> =
        file.ko.classes().map { Route(file, it.name, it, parentNames(it)) } +
            file.ko.objects().map { Route(file, it.name, it, parentNames(it)) }

    /** An interface carries no route of its own, but a route under it is a route. */
    private fun interfacesOf(file: SourceFile): List<Route> =
        file.ko.interfaces().map { Route(file, it.name, it, parentNames(it), isInterface = true) }

    private fun parentNames(type: KoParentProvider): List<String> =
        type.parents().map { it.text.substringBefore('<').substringBefore('(').trim().substringAfterLast('.') }
}

private const val NAVIGATION = "Navigation"

/** A class, object or interface, with the simple names of its parents. */
private class Route(
    val file: SourceFile,
    val name: String,
    val ko: KoAnnotationProvider,
    val parents: List<String>,
    val isInterface: Boolean = false,
)
