/*
 * Copyright (c) 2024 Toast Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.toasttab.gradle.testkit

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import strikt.assertions.isTrue
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.inputStream

class TestkitPluginIntegrationTest {
    @TempDir
    lateinit var dir: Path

    @OptIn(ExperimentalPathApi::class)
    @Test
    fun `tokens properties file is written with user and built-in tokens`() {
        Path.of(System.getProperty("test-projects")).copyToRecursively(target = dir, followLinks = false, overwrite = false)

        val projectDir = dir.resolve("TestkitPluginIntegrationTest/filtering")

        GradleRunner
            .create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments("writeTestkitTokens")
            .build()

        val props = Properties()
        projectDir.resolve("build/testkit/tokens.properties").inputStream().use { props.load(it) }

        expectThat(props.getProperty("VALUE")).isEqualTo("world!")
        expectThat(props.getProperty("VERSION")).isEqualTo("1.0")
    }

    private fun publishIntegrationArtifacts(
        projectDir: Path,
        version: String
    ): BuildResult =
        GradleRunner
            .create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments(
                "publishTestkitIntegrationPublicationToTestkitIntegrationForRepository",
                "-PprojectVersion=$version",
                "--build-cache",
                "--stacktrace"
            ).build()

    private fun publishedJar(
        projectDir: Path,
        version: String
    ) = projectDir.resolve("build/testkit-integration-repo/com/toasttab/testkit/test/test/$version/test-$version.jar")

    @OptIn(ExperimentalPathApi::class)
    @Test
    fun `instrumented jar is published after the project version changes`() {
        Path.of(System.getProperty("test-projects")).copyToRecursively(target = dir, followLinks = false, overwrite = false)

        val projectDir = dir.resolve("TestkitPluginIntegrationTest/version change")

        publishIntegrationArtifacts(projectDir, "1.0")
        expectThat(publishedJar(projectDir, "1.0").exists()).isTrue()

        // the classes are the same, so the instrumentation inputs do not change, only the name of the jar does
        publishIntegrationArtifacts(projectDir, "2.0")
        expectThat(publishedJar(projectDir, "2.0").exists()).isTrue()

        // with a clean build directory, the instrumented jar comes from the build cache,
        // where it was stored by the build of a different version
        projectDir.resolve("build").deleteRecursively()

        val result = publishIntegrationArtifacts(projectDir, "3.0")
        expectThat(result.task(":instrument")?.outcome).isEqualTo(TaskOutcome.FROM_CACHE)
        expectThat(publishedJar(projectDir, "3.0").exists()).isTrue()
    }
}
