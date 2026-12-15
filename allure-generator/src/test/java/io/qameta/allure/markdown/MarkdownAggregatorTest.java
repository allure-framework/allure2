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
package io.qameta.allure.markdown;

import io.qameta.allure.Allure;
import io.qameta.allure.ConfigurationBuilder;
import io.qameta.allure.DefaultLaunchResults;
import io.qameta.allure.Description;
import io.qameta.allure.core.Configuration;
import io.qameta.allure.core.InMemoryReportStorage;
import io.qameta.allure.core.LaunchResults;
import io.qameta.allure.core.MarkdownDescriptionsPlugin;
import io.qameta.allure.entity.TestResult;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MarkdownAggregatorTest {

    /**
     * Verifies markdown aggregation with an empty launch list.
     */
    @Description
    @Test
    void shouldNotFailIfEmptyResults() {
        final Configuration configuration = ConfigurationBuilder.bundled().build();

        final MarkdownDescriptionsPlugin aggregator = new MarkdownDescriptionsPlugin();
        aggregateMarkdownDescriptions(aggregator, configuration, Collections.emptyList());
    }

    /**
     * Verifies markdown aggregation leaves empty descriptions unchanged.
     */
    @Description
    @Test
    void shouldSkipResultsWithEmptyDescription() {
        final Configuration configuration = ConfigurationBuilder.bundled().build();

        final MarkdownDescriptionsPlugin aggregator = new MarkdownDescriptionsPlugin();

        final TestResult result = new TestResult().setName("some");
        final DefaultLaunchResults launchResults = new DefaultLaunchResults(
                Collections.singleton(result),
                Collections.emptyMap(),
                Collections.emptyMap()
        );
        aggregateMarkdownDescriptions(aggregator, configuration, Collections.singletonList(launchResults));
        assertThat(result)
                .extracting(TestResult::getDescription, TestResult::getDescriptionHtml)
                .containsExactly(null, null);
    }

    /**
     * Verifies markdown aggregation keeps existing HTML descriptions unchanged.
     */
    @Description
    @Test
    void shouldSkipResultsWithNonEmptyDescriptionHtml() {
        final Configuration configuration = ConfigurationBuilder.bundled().build();

        final MarkdownDescriptionsPlugin aggregator = new MarkdownDescriptionsPlugin();

        final TestResult result = new TestResult()
                .setName("some")
                .setDescription("desc")
                .setDescriptionHtml("descHtml");
        final DefaultLaunchResults launchResults = new DefaultLaunchResults(
                Collections.singleton(result),
                Collections.emptyMap(),
                Collections.emptyMap()
        );
        aggregateMarkdownDescriptions(aggregator, configuration, Collections.singletonList(launchResults));
        assertThat(result)
                .extracting(TestResult::getDescription, TestResult::getDescriptionHtml)
                .containsExactly("desc", "descHtml");
    }

    static Stream<Arguments> descriptions() {
        return Stream.of(
                Arguments.of("desc", "<p>desc</p>"),
                Arguments.of(
                        "**[Guide](https://example.org/guide)**",
                        "<p><strong><a href=\"https://example.org/guide\">Guide</a></strong></p>"
                ),
                Arguments.of("[Suites](#suites)", "<p><a href=\"#suites\">Suites</a></p>"),
                Arguments.of("[Log](data/attachments/log.txt)", "<p><a href=\"data/attachments/log.txt\">Log</a></p>"),
                Arguments.of("[Log](//example.org/log)", "<p><a>Log</a></p>"),
                Arguments.of("---", "<hr>"),
                Arguments.of(
                        "| Name | Duration |\n| :--- | ---: |\n| Build | 5s |",
                        "<table><thead><tr><th align=\"left\">Name</th><th align=\"right\">Duration</th></tr></thead>"
                                + "<tbody><tr><td align=\"left\">Build</td><td align=\"right\">5s</td></tr></tbody></table>"
                ),
                Arguments.of("![Build status](https://example.org/build.svg)", "<p>Build status</p>"),
                Arguments.of("![Build &lt;status&gt; &amp; logs](badge.svg)", "<p>Build &lt;status&gt; &amp; logs</p>"),
                Arguments.of("[Log](JaVaScRiPt:)", "<p><a>Log</a></p>"),
                Arguments.of("[Log](java&#115;cript:)", "<p><a>Log</a></p>"),
                Arguments.of("[Log][ref]\n\n[ref]: JaVaScRiPt:", "<p><a>Log</a></p>"),
                Arguments.of("<JaVaScRiPt:>", "<p><a>JaVaScRiPt:</a></p>")
        );
    }

    @Description("Check that stored Markdown preserves report links, formatting and image text while filtering unsafe URLs.")
    @ParameterizedTest
    @MethodSource("descriptions")
    void shouldProcessDescription(final String markdown, final String expectedHtml) {
        final Configuration configuration = ConfigurationBuilder.bundled().build();

        final MarkdownDescriptionsPlugin aggregator = new MarkdownDescriptionsPlugin();

        final TestResult result = new TestResult()
                .setName("some")
                .setDescription(markdown);
        final DefaultLaunchResults launchResults = new DefaultLaunchResults(
                Collections.singleton(result),
                Collections.emptyMap(),
                Collections.emptyMap()
        );
        aggregateMarkdownDescriptions(aggregator, configuration, Collections.singletonList(launchResults));
        Allure.attachment("Markdown description", "text/plain", result.getDescription());
        Allure.attachment("Stored descriptionHtml", "text/plain", result.getDescriptionHtml());
        assertThat(result.getDescription()).isEqualTo(markdown);
        assertThat(result.getDescriptionHtml()).isEqualTo(Jsoup.parseBodyFragment(expectedHtml).body().html());
    }

    private void aggregateMarkdownDescriptions(
                                               final MarkdownDescriptionsPlugin aggregator,
                                               final Configuration configuration,
                                               final List<LaunchResults> launchResults) {
        Allure.step(
                "Render markdown descriptions for " + launchResults.size() + " launch(es)",
                () -> aggregator.aggregate(configuration, launchResults, new InMemoryReportStorage())
        );
    }
}
