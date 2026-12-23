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

import com.toasttab.gradle.testkit.fixtures.FirstCoverageFixture
import com.toasttab.gradle.testkit.fixtures.SecondCoverageFixture
import org.jacoco.core.data.ExecutionDataReader
import org.junit.jupiter.api.Test
import org.junit.platform.engine.discovery.DiscoverySelectors.selectClass
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder
import org.junit.platform.launcher.core.LauncherFactory
import org.junit.platform.launcher.listeners.SummaryGeneratingListener
import strikt.api.expectThat
import strikt.assertions.contains
import strikt.assertions.isEqualTo
import java.nio.file.Paths
import kotlin.io.path.deleteIfExists
import kotlin.io.path.inputStream

class CoverageAcrossTestClassesIntegrationTest {
    @Test
    fun `coverage is recorded for every test class sharing a Gradle daemon`() {
        val file = Paths.get(System.getProperty("testkit-coverage-output"))
        file.deleteIfExists()

        val summary = SummaryGeneratingListener()

        // both test classes use the same Gradle version, so the second one reuses the daemon of the first one
        LauncherFactory.create().execute(
            LauncherDiscoveryRequestBuilder
                .request()
                .selectors(selectClass(FirstCoverageFixture::class.java), selectClass(SecondCoverageFixture::class.java))
                .build(),
            summary
        )

        expectThat(summary.summary.testsSucceededCount).isEqualTo(2)

        val classes = hashSetOf<String>()

        file.inputStream().buffered().use {
            ExecutionDataReader(it)
                .apply {
                    setExecutionDataVisitor { data -> classes.add(data.name) }
                    setSessionInfoVisitor { }
                }.read()
        }

        expectThat(classes).contains(
            "com/toasttab/gradle/testkit/TestPlugin1",
            "com/toasttab/gradle/testkit/TestPlugin2"
        )
    }
}
