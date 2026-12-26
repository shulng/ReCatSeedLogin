plugins {
    `java-library`
    alias(libs.plugins.shadow)
}

group = "cc.baka9"
version = providers.gradleProperty("releaseVersion").get()
description = "A comprehensive login plugin for Minecraft servers supporting Bukkit, BungeeCord, and Velocity"

val javaToolchainVersion = providers.gradleProperty("javaToolchainVersion").get().toInt()
val targetJavaVersion = providers.gradleProperty("targetJavaVersion").get().toInt()
val projectEncoding = providers.gradleProperty("projectEncoding").get()

java.toolchain.languageVersion = JavaLanguageVersion.of(javaToolchainVersion)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = projectEncoding
    options.release.set(targetJavaVersion)
    options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
}

// Resolve compile/test classpaths against the toolchain JDK (Paper, Velocity and JUnit require newer JVM metadata),
// while still emitting targetJavaVersion bytecode.
configurations.matching {
    it.name in setOf("compileClasspath", "testCompileClasspath", "testRuntimeClasspath")
}.configureEach {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, javaToolchainVersion)
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    filteringCharset = "UTF-8"
    inputs.properties(properties)
    filesMatching(listOf("plugin.yml", "bungee.yml", "velocity-plugin.json")) {
        expand(properties)
    }
}

dependencies {
    // Shared
    implementation(libs.snakeyaml)
    implementation(libs.argon2)

    // Bukkit / Paper
    compileOnly(libs.paper.api)
    compileOnly(libs.protocollib)
    compileOnly(libs.floodgate.api)
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    runtimeOnly(libs.sqlite.jdbc)
    runtimeOnly(libs.mysql.connector)
    implementation(libs.javax.mail)
    implementation(libs.commons.email)
    implementation(libs.morepaperlib)

    // BungeeCord
    compileOnly(libs.bungeecord.api)

    // Velocity
    compileOnly(libs.velocity.api)

    // Tests
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveClassifier.set("")
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    exclude("META-INF/LICENSE*", "LICENSE*", "NOTICE*")
    relocate("com.google.protobuf", "cc.baka9.catseedlogin.libs.protobuf")
}

tasks.register("printProjectInfo") {
    val projectName = project.name
    val projectVersion = project.version.toString()

    doLast {
        println("name=$projectName")
        println("version=$projectVersion")
    }
}
