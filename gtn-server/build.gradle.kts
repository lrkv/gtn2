plugins {
    application
}

dependencies {
    implementation(project(":gtn-core"))
    implementation(project(":gtn-gtm"))
    implementation("io.javalin:javalin:6.7.0")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.19.2")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.17")
}

application {
    mainClass.set("cz.mendelu.gtn.server.GtnServer")
    applicationDefaultJvmArgs = listOf("-Djava.awt.headless=true")
}

tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}
