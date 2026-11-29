package dev.haktryx.aio.skyblock.foraging

import com.google.gson.JsonParser
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.name
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Dependency rule of a skill mod (decision 010): code here uses base AIO, SkyBlock Core and [OWN_PACKAGE] only, never another
 * skill mod. A reference is an import or a fully qualified name in code (comments are ignored), or a package in
 * `fabric.mod.json` / `*.mixins.json`. A copy of this test in another skill repo only changes [OWN_PACKAGE].
 */
class ModBoundaryTest {
    private companion object {
        const val OWN_PACKAGE = "dev.haktryx.aio.skyblock.foraging"
        const val SKYBLOCK = "dev.haktryx.aio.skyblock"
    }

    private val allSkills = listOf("farming", "mining", "dungeons", "qol", "foraging", "slayer")
    private val ownSkill = OWN_PACKAGE.removePrefix("$SKYBLOCK.").substringBefore('.')
    private val otherSkills = allSkills - ownSkill

    private val roots: List<Path> = listOf("src/main/kotlin", "src/main/java", "src/test/kotlin").map { Paths.get(it) }
    private val resources: Path = Paths.get("src/main/resources")
    private val modJson: Path = resources.resolve("fabric.mod.json")

    private val packageLine = Regex("^package\\s+([\\w.]+)", RegexOption.MULTILINE)
    private val qualified = Regex("\\bdev\\.haktryx\\.aio(?:\\.\\w+)*")

    private class Source(
        val root: Path,
        val path: Path,
        val pkg: String,
        val text: String,
    )

    private fun sources(): List<Source> =
        roots.filter { Files.isDirectory(it) }.flatMap { root ->
            Files.walk(root).use { paths ->
                paths
                    .filter { Files.isRegularFile(it) && (it.extension == "kt" || it.extension == "java") }
                    .toList()
                    .map { file ->
                        val text = file.readText()
                        Source(root, file, packageLine.find(text)?.groupValues?.get(1) ?: "", text)
                    }
            }
        }

    /** `fabric.mod.json` and every `*.mixins.json` in the main resources. */
    private fun modConfigs(): List<Path> = filesIn(resources).filter { it.name == "fabric.mod.json" || it.name.endsWith(".mixins.json") }

    /** The text without comments and the package line, so only imports and code are checked. */
    private fun code(text: String): String =
        text
            .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("//[^\\n]*"), " ")
            .replace(packageLine, " ")

    /** True for a reference into another skill mod (`dev.haktryx.aio.skyblock.<skill>`). */
    private fun isOtherSkill(name: String): Boolean {
        val rest = name.removePrefix("$SKYBLOCK.")
        if (rest == name) return false
        return rest.substringBefore('.') in otherSkills
    }

    private fun violations(
        path: Path,
        text: String,
    ): List<String> =
        qualified
            .findAll(text)
            .map { it.value }
            .filter(::isOtherSkill)
            .map { "${path.invariantSeparatorsPathString} uses $it" }
            .toList()

    @Test
    fun `scan finds the sources`() {
        assertTrue(ownSkill in allSkills, "$OWN_PACKAGE is not a skill package")
        assertTrue(sources().any { it.pkg == OWN_PACKAGE }, "boundary scan found no sources; wrong working directory?")
        assertTrue(Files.isRegularFile(modJson), "no $modJson")
    }

    @Test
    fun `other skill packages are told apart from base, Core and this mod`() {
        for (name in otherSkills) assertTrue(isOtherSkill("$SKYBLOCK.$name.Thing"), name)
        for (name in listOf("dev.haktryx.aio.core.feature.Feature", "$SKYBLOCK.TrackerGates", "$OWN_PACKAGE.Thing")) {
            assertTrue(!isOtherSkill(name), name)
        }
    }

    @Test
    fun `only base, Core and this mod are used`() {
        val found =
            sources().flatMap { violations(it.path, code(it.text)) } +
                modConfigs().flatMap { violations(it, it.readText()) }
        assertTrue(found.isEmpty(), "References to another skill mod:\n" + found.distinct().joinToString("\n"))
    }

    @Test
    fun `every file sits in this mod's package and its folder`() {
        val misplaced =
            sources()
                .filter { source ->
                    val dir = source.root.relativize(source.path.parent).invariantSeparatorsPathString
                    val inPackage = source.pkg == OWN_PACKAGE || source.pkg.startsWith("$OWN_PACKAGE.")
                    !inPackage || dir != source.pkg.replace('.', '/')
                }.map { "${it.path.invariantSeparatorsPathString} declares ${it.pkg}" }
        assertTrue(misplaced.isEmpty(), "Files outside $OWN_PACKAGE or their package folder:\n" + misplaced.joinToString("\n"))
    }

    @Test
    fun `the mixin config lists exactly the mixins of this mod`() {
        val mod = JsonParser.parseString(modJson.readText()).asJsonObject
        val configs = mod.getAsJsonArray("mixins")?.map { it.asString }.orEmpty()
        val mixinDir = Paths.get("src/main/java", "$OWN_PACKAGE.mixin".replace('.', '/'))
        val present = filesIn(mixinDir).filter { it.extension == "java" }.map { it.nameWithoutExtension }.sorted()
        val onDisk = filesIn(resources).map { it.name }.filter { it.endsWith(".mixins.json") }
        assertEquals(onDisk.sorted(), configs.map { it.replace("\${id}", ownModId()) }.sorted(), "fabric.mod.json lists every mixins json")
        if (onDisk.isEmpty()) {
            assertTrue(present.isEmpty(), "mixins in $mixinDir but no ${ownModId()}.mixins.json")
            return
        }
        assertEquals(listOf("${ownModId()}.mixins.json"), onDisk, "one mixins json, named after the mod id")
        val config = JsonParser.parseString(resources.resolve(onDisk.single()).readText()).asJsonObject
        assertEquals("$OWN_PACKAGE.mixin", config.get("package").asString, "mixin package")
        val listed = listOf("client", "mixins").flatMap { key -> config.getAsJsonArray(key)?.map { it.asString }.orEmpty() }.sorted()
        assertEquals(present, listed, "${onDisk.single()} lists the classes in $mixinDir")
    }

    /** The files directly in [dir]; empty when it does not exist. */
    private fun filesIn(dir: Path): List<Path> = if (Files.isDirectory(dir)) Files.list(dir).use { it.toList() } else emptyList()

    /** `aio_skyblock_<skill>`, the id this mod's jar and mixins json use. */
    private fun ownModId(): String = "aio_skyblock_$ownSkill"

    @Test
    fun `production code never opts in to the test hooks`() {
        val optIn = Regex("OptIn\\([^)]*AioTestApi")
        val offenders = sources().filter { it.root != roots[2] && optIn.containsMatchIn(it.text) }
        assertTrue(offenders.isEmpty(), "Production code opting in to AioTestApi:\n" + offenders.joinToString("\n") { it.path.toString() })
    }
}
