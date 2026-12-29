/*
 *  Copyright 2016-2026 Qameta Software Inc
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package io.qameta.allure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junitpioneer.jupiter.StdErr;
import org.junitpioneer.jupiter.StdIo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static io.qameta.allure.testdata.TestData.unpackFile;
import static org.assertj.core.api.Assertions.assertThat;

class EmptyResultsWarningTest {

    private static final String WARNING = "No test results found in the supplied results directories";

    @Description
    @Test
    @StdIo
    void shouldWarnWhenNoResultsAreRecognized(@TempDir final Path temp, final StdErr stderr) throws Exception {
        final Path results = Files.createDirectory(temp.resolve("results"));
        Files.writeString(results.resolve("README.txt"), "This is not a test result");
        final Path output = temp.resolve("report");
        final ReportGenerator generator = new ReportGenerator(ConfigurationBuilder.bundled().build());

        generator.generate(output, results);

        assertThat(stderr.capturedString()).contains(WARNING);
        assertThat(output.resolve("index.html")).isRegularFile();
    }

    @Description
    @Test
    @StdIo
    void shouldNotWarnWhenAnyDirectoryContainsResults(@TempDir final Path temp, final StdErr stderr) throws Exception {
        final Path empty = Files.createDirectory(temp.resolve("empty"));
        final Path results = Files.createDirectory(temp.resolve("results"));
        final String filename = "7f0aea93-a14c-4e5b-8936-ee5ead7be819-result.json";
        unpackFile("allure2data/" + filename, results.resolve(filename));
        final Path output = temp.resolve("report");
        final ReportGenerator generator = new ReportGenerator(ConfigurationBuilder.bundled().build());

        generator.generate(output, empty, results);

        assertThat(stderr.capturedString()).doesNotContain(WARNING);
        assertThat(output.resolve("index.html")).isRegularFile();
    }

    @Description
    @Test
    @StdIo
    void shouldWarnForSingleFileReportWithoutResults(@TempDir final Path temp, final StdErr stderr) {
        final Path output = temp.resolve("report");
        final ReportGenerator generator = new ReportGenerator(ConfigurationBuilder.bundled().build());

        generator.generateSingleFile(output, List.of());

        assertThat(stderr.capturedString()).contains(WARNING);
        assertThat(output.resolve("index.html")).isRegularFile();
    }

    @Description
    @Test
    @StdIo
    void shouldNotWarnForGlobalErrorsWithoutTests(@TempDir final Path temp, final StdErr stderr) throws Exception {
        final Path results = Files.createDirectory(temp.resolve("results"));
        unpackFile("allure2/globals.json", results.resolve("example-globals.json"));
        final Path output = temp.resolve("report");
        final ReportGenerator generator = new ReportGenerator(ConfigurationBuilder.bundled().build());

        generator.generate(output, results);

        assertThat(stderr.capturedString()).doesNotContain(WARNING);
        assertThat(output.resolve("index.html")).isRegularFile();
    }
}
