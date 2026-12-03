plugins {
    `java-library`
}

dependencies {
    api(project(":gtn-core"))
    implementation("net.parostroj:grafikon-model")
    runtimeOnly("net.parostroj:grafikon-ls4")
    implementation("org.slf4j:slf4j-api")
    constraints {
        api("org.jgrapht:jgrapht-core:1.5.3")
        api("org.apache.groovy:groovy-jsr223:6.0.0")
        api("org.apache.groovy:groovy-templates:6.0.0")
        api("joda-time:joda-time:2.15.0")
        api("com.google.guava:guava:33.7.2-jre")
        api("com.github.zafarkhaja:java-semver:0.10.2")
        api("tools.jackson:jackson-bom:3.2.3")
        api("com.fasterxml.jackson.core:jackson-annotations:2.22")
        api("org.slf4j:slf4j-api:2.0.20")
        api("jakarta.xml.bind:jakarta.xml.bind-api:4.0.5")
        api("org.glassfish.jaxb:jaxb-runtime:4.0.9")
    }
    runtimeOnly("org.glassfish.jaxb:jaxb-runtime")

    testRuntimeOnly("org.slf4j:slf4j-simple:2.0.17")
}

tasks.withType<Test>().configureEach {
    systemProperty("gtn.testGtm", rootProject.file("data/MENDELU-TT-2018.gtm").absolutePath)
}
