plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.loom)
    alias(libs.plugins.ktlint)
}

val modId = property("mod_id") as String
val modName = property("mod_name") as String
val modVersion = property("mod_version") as String
val minecraftVersion = libs.versions.minecraft.get()

version = "$modVersion+$minecraftVersion"
group = property("mod_group") as String
base.archivesName = modId

// GitHub Packages needs a token even for reads, so it is only added when GITHUB_ACTOR and GITHUB_TOKEN are set.
val githubActor: String? = providers.environmentVariable("GITHUB_ACTOR").orNull?.takeIf { it.isNotBlank() }
val githubToken: String? = providers.environmentVariable("GITHUB_TOKEN").orNull?.takeIf { it.isNotBlank() }

repositories {
    // AIO and SkyBlock Core built locally with `./gradlew publishToMavenLocal` in the sibling ../AIO and
    // ../AIO-Skyblock-Core checkouts (README.md).
    mavenLocal {
        content { includeGroup("dev.haktryx") }
    }
    // AIO's vendored Cascade/Parallax (BSD-3), used while maven.starred.foo is down. Only when the sibling checkout exists.
    val vendored = rootProject.layout.projectDirectory.dir("../AIO/libs/maven")
    if (vendored.asFile.isDirectory) {
        maven(vendored) {
            content { includeGroup("foo.starred") }
        }
    }
    maven("https://maven.fabricmc.net/")
    maven("https://maven.starred.foo/releases") {
        content { includeGroup("foo.starred") }
    }
    if (githubActor != null && githubToken != null) {
        maven("https://maven.pkg.github.com/HaKtrYx/AIO") {
            name = "GitHubPackagesAio"
            credentials {
                username = githubActor
                password = githubToken
            }
            content { includeGroup("dev.haktryx") }
        }
        maven("https://maven.pkg.github.com/HaKtrYx/AIO-Skyblock-Core") {
            name = "GitHubPackagesAioSkyblock"
            credentials {
                username = githubActor
                password = githubToken
            }
            content { includeGroup("dev.haktryx") }
        }
    }
    // DevAuth: real Microsoft login in the dev client (runClient only, never shipped).
    exclusiveContent {
        forRepository { maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1") }
        filter { includeGroup("me.djtheredstoner") }
    }
    mavenCentral()
}

dependencies {
    // 26.x ships unobfuscated: no mappings line, and mods are plain `implementation` (Loom has no modImplementation here).
    minecraft(libs.minecraft)

    implementation(libs.fabric.loader)
    implementation(libs.fabric.api)
    implementation(libs.fabric.language.kotlin)

    // The AIO base mod and SkyBlock Core. Not jar-in-jar: the owner installs the aio and aio_skyblock jars next to this one.
    // Cascade and Parallax come with aio (AIO exposes them as `api` and bundles them in its jar).
    implementation(libs.aio)
    implementation(libs.aioSkyblock)

    // Dev-only: not in the built jar.
    localRuntime(libs.devauth)

    testImplementation(kotlin("test"))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    // AIO's shared test helpers (TextFixture), published with the aio publication.
    testImplementation(testFixtures(libs.aio))
}

loom {
    runConfigs.named("client") {
        // Log in with a real account in runClient: see AIO's docs/dev/testing-with-devauth.md.
        jvmArguments.addAll(
            "-Ddevauth.enabled=true",
            "-Ddevauth.account=main",
            "-XX:+AllowEnhancedClassRedefinition",
            "-XX:+IgnoreUnrecognizedVMOptions",
        )
        // `./gradlew runClient -Paio.mixinExport` writes the patched classes to run/.mixin.out/ (docs/DEV.md). Off by default.
        if (providers.gradleProperty("aio.mixinExport").isPresent) {
            jvmArguments.add("-Dmixin.debug.export=true")
        }
    }

    runConfigs.named("server") {
        generateRunConfig = false
    }
}

java {
    withSourcesJar()
}

kotlin {
    jvmToolchain(25)
    explicitApi()
    // @AioTestApi hooks of AIO are for tests only; production code never opts in.
    sourceSets.named("test") { languageSettings.optIn("dev.haktryx.aio.core.AioTestApi") }
}

// ktlintCheck / ktlintFormat exist, but ktlint is deliberately not part of check/build (same as AIO).
afterEvaluate {
    tasks.named("check") {
        setDependsOn(
            dependsOn.filterNot { dep ->
                dep is NamedDomainObjectProvider<*> && dep.name.startsWith("ktlint")
            },
        )
    }
}

tasks {
    processResources {
        val props =
            mapOf(
                "id" to modId,
                "name" to modName,
                "version" to modVersion,
                "minecraft" to minecraftVersion,
                "loader" to
                    libs.versions.fabric.loader
                        .get(),
            )
        inputs.properties(props)
        filesMatching("fabric.mod.json") { expand(props) }
    }

    test {
        useJUnitPlatform()
    }
}
