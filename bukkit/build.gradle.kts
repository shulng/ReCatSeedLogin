dependencies {
    implementation(project(":common"))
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
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
