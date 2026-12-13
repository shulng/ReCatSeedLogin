plugins { `java-library` }

dependencies {
    implementation(project(":common"))
    compileOnly(libs.bungeecord.api)
}
