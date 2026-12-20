/**
 * Copyright © 2010-2020 Nokia
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.jsonschema2pojo.util;

public final class CommentHelper {

    private CommentHelper() {
    }

    /**
     * Escapes any Unicode-escape introducers in schema-supplied text (for
     * example a <code>description</code>, <code>title</code> or
     * <code>$comment</code>) so the text is safe to embed in a generated
     * Javadoc comment.
     * <p>
     * The compiler translates Unicode escapes (<code>&#92;uXXXX</code>) before
     * it lexes the source, including inside comments (JLS 3.3). Left alone, a
     * Unicode escape in comment text such as <code>&#92;u002a&#92;u002f</code>
     * would be decoded to a comment terminator, closing the comment early and
     * letting arbitrary tokens from the schema be injected into the generated
     * source; a malformed escape such as <code>&#92;user</code> would instead
     * be a compile error. The literal comment terminator <code>*&#47;</code> is
     * already handled by the underlying code model.
     * <p>
     * Only sequences the compiler would actually treat as a Unicode escape are
     * altered: an <em>eligible</em> backslash immediately followed by
     * <code>u</code>. A backslash is eligible when it is preceded by an even
     * number of backslashes (JLS 3.3), so in a run of backslashes it is the
     * length of the run adjacent to the <code>u</code> that matters. One extra
     * backslash is inserted before such a run so it becomes even and the
     * <code>u</code> can no longer begin an escape. Every other backslash
     * (Windows paths, regular expressions, a trailing <code>&#92;</code>, a
     * <code>&#92;n</code> written as prose) is left untouched and still renders
     * as a single backslash.
     *
     * @param text
     *            the text to embed in a Javadoc comment, may be {@code null}
     * @return the text with Unicode-escape introducers neutralised, or
     *         {@code null} if {@code text} was {@code null}
     */
    public static String escapeUnicodeEscapes(String text) {
        if (text == null) {
            return null;
        }

        StringBuilder result = new StringBuilder(text.length() + 8);
        int i = 0;
        int length = text.length();

        while (i < length) {
            char c = text.charAt(i);

            if (c != '\\') {
                result.append(c);
                i++;
                continue;
            }

            // Measure the maximal run of backslashes starting here.
            int runStart = i;
            while (i < length && text.charAt(i) == '\\') {
                i++;
            }
            int runLength = i - runStart;

            for (int k = 0; k < runLength; k++) {
                result.append('\\');
            }

            // An eligible backslash (one at an odd position in the run, i.e. a
            // run of odd length) immediately followed by 'u' begins a Unicode
            // escape. Insert one more backslash so the run becomes even.
            boolean followedByU = i < length && text.charAt(i) == 'u';
            boolean runIsOdd = (runLength % 2) != 0;
            if (followedByU && runIsOdd) {
                result.append('\\');
            }
        }

        return result.toString();
    }
}
