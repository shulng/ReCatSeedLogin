plugins { `java-library` }

dependencies {
    implementation(libs.snakeyaml)
    implementation(libs.argon2)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
