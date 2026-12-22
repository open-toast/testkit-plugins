plugins {
    java
    jacoco
    id("com.toasttab.testkit")
}

repositories {
    mavenCentral()
}

group = "com.toasttab.testkit.test"
version = providers.gradleProperty("projectVersion").get()
