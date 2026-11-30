import java.io.StringReader
import java.util.Properties

private fun loadPropertiesFile(name: String): Provider<Properties> {
    val file = layout.settingsDirectory.file(name)
    return providers.fileContents(file).asText.map { content ->
        Properties().apply { StringReader(content).use { load(it) } }
    }
}

private val localProps = loadPropertiesFile("local.properties")
private val gradleProps = loadPropertiesFile("gradle.properties")

private fun loadProp(name: String): Provider<String> =
    localProps.map { it.getProperty(name) }
        .orElse(providers.gradleProperty(name))
        .orElse(gradleProps.map { it.getProperty(name) })

private fun String?.toBooleanFlag(default: Boolean = false): Boolean =
    when {
        this == null -> default
        isEmpty() -> true
        else -> trim().toBoolean()
    }

private val kotlinVersion: String =
    providers.fileContents(layout.settingsDirectory.file("gradle/libs.versions.toml"))
        .asText
        .map { toml ->
            Regex("""(?m)^\s*kotlin\s*=\s*"([^"]+)"""")
                .find(toml)
                ?.groupValues
                ?.get(1)
                ?: throw GradleException("kotlin version not found in gradle/libs.versions.toml")
        }
        .get()

private val kotluaVersion: String =
    loadProp("kotlua.version").orNull
        ?: throw GradleException("kotlua.version is not specified")

private val localPluginVersion = "$kotlinVersion-$kotluaVersion"

private val isLocalBootstrap =
    loadProp("kotlua.bootstrap.local")
        .orElse(loadProp("useLocalPlugin"))
        .map { it.toBooleanFlag() }
        .orElse(false)
        .get()

private val targetPluginVersion: String =
    if (isLocalBootstrap) {
        localPluginVersion
    } else {
        loadProp("kotlua.gradle.plugin.fallback.version").orNull ?: localPluginVersion
    }

val bootstrapRepoUrl = uri(layout.settingsDirectory.dir(".gradle/bootstrap-repo"))

fun RepositoryHandler.addBootstrapRepo(version: String) {
    val versionRegex = Regex.escape(version)
    exclusiveContent {
        forRepositories(
            maven {
                name = "KotluaBootstrap"
                url = bootstrapRepoUrl
            },
        )
        filter {
            includeVersionByRegex("io\\.github\\.kotlua-project", ".*", versionRegex)
        }
    }
}

pluginManagement.repositories {
    if (isLocalBootstrap) {
        addBootstrapRepo(localPluginVersion)
    }
    gradlePluginPortal()
    mavenCentral()
}

pluginManagement.resolutionStrategy.eachPlugin {
    if (requested.id.id == "io.github.kotlua-project") {
        if (!isLocalBootstrap && targetPluginVersion != localPluginVersion) {
            logger.lifecycle(
                "Using fallback Kotlua plugin '$targetPluginVersion' instead of local '$localPluginVersion'. " +
                        "Set 'kotlua.bootstrap.local=true' in local.properties (or pass '-Pkotlua.bootstrap.local') to use local plugin."
            )
        }
        useVersion(targetPluginVersion)
    }
}