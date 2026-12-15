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
package io.qameta.allure.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

public final class HtmlSanitizerUtils {

    private static final String ANCHOR_TAG = "a";
    private static final String IMAGE_TAG = "img";
    private static final String HREF_ATTRIBUTE = "href";
    private static final String ALIGN_ATTRIBUTE = "align";
    private static final Safelist SAFELIST = Safelist.relaxed()
            .removeTags(IMAGE_TAG)
            .removeProtocols(ANCHOR_TAG, HREF_ATTRIBUTE, "ftp", "mailto")
            .addProtocols(ANCHOR_TAG, HREF_ATTRIBUTE, "http", "https");
    private static final Cleaner MARKDOWN_CLEANER = new Cleaner(new MarkdownSafelist());

    private HtmlSanitizerUtils() {
        throw new IllegalStateException("Utility class");
    }

    public static String sanitizeHtml(final String source) {
        if (Objects.isNull(source)) {
            return null;
        }
        return Jsoup.clean(source, SAFELIST);
    }

    public static String sanitizeMarkdownHtml(final String source) {
        if (Objects.isNull(source)) {
            return null;
        }
        final Document document = Jsoup.parseBodyFragment(source);
        document.select(IMAGE_TAG).forEach(image -> image.replaceWith(new TextNode(image.attr("alt"))));
        return MARKDOWN_CLEANER.clean(document).body().html();
    }

    private static final class MarkdownSafelist extends Safelist {

        private MarkdownSafelist() {
            super(SAFELIST);
            addTags("hr");
            addAttributes("th", ALIGN_ATTRIBUTE);
            addAttributes("td", ALIGN_ATTRIBUTE);
            preserveRelativeLinks(true);
        }

        @Override
        public boolean isSafeAttribute(final String tagName, final Element element, final Attribute attribute) {
            final boolean reportLink = ANCHOR_TAG.equals(tagName) && HREF_ATTRIBUTE.equals(attribute.getKey())
                    && isReportRelativeLink(attribute.getValue());
            return reportLink || super.isSafeAttribute(tagName, element, attribute);
        }

        private static boolean isReportRelativeLink(final String href) {
            try {
                return !href.isEmpty() && !href.startsWith("//") && !new URI(href).isAbsolute();
            } catch (URISyntaxException ignored) {
                return false;
            }
        }
    }
}
