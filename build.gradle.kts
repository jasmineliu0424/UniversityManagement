plugins {
    id("java")
    id("org.flywaydb.flyway") version "10.8.1"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    implementation("com.h2database:h2:2.2.220")
    implementation("org.flywaydb:flyway-core:10.8.1")
}

flyway {
    url = "jdbc:h2:mem:universitydb;DB_CLOSE_DELAY=-1;MODE=REGULAR"
    user = "sa"
    password = ""
    locations = arrayOf("filesystem:src/main/resources/db/migration")
    cleanDisabled = false
}

tasks.test {
    useJUnitPlatform()
}
