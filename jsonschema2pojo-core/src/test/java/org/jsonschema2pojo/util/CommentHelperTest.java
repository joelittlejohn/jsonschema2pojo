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

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import org.junit.jupiter.api.Test;

/**
 * Note on the string literals below: in Java source each pair of backslashes is
 * a single backslash in the actual string value, so the inputs are exactly the
 * characters shown. None of these literals forms a real Unicode escape at the
 * Java source level, because every letter u is preceded by an even number of
 * backslashes.
 */
public class CommentHelperTest {

    @Test
    public void nullIsReturnedUnchanged() {
        assertThat(CommentHelper.escapeUnicodeEscapes(null), is(nullValue()));
    }

    @Test
    public void textWithoutBackslashesIsUnchanged() {
        assertThat(CommentHelper.escapeUnicodeEscapes("plain text"), is("plain text"));
    }

    @Test
    public void backslashNotFollowedByUIsLeftAsASingleBackslash() {
        // Windows path, regex and prose "\n" must keep their single backslash
        assertThat(CommentHelper.escapeUnicodeEscapes("C:\\temp"), is("C:\\temp"));
        assertThat(CommentHelper.escapeUnicodeEscapes("\\d+"), is("\\d+"));
        assertThat(CommentHelper.escapeUnicodeEscapes("a\\nb"), is("a\\nb"));
    }

    @Test
    public void trailingBackslashIsLeftAlone() {
        assertThat(CommentHelper.escapeUnicodeEscapes("abc\\"), is("abc\\"));
    }

    @Test
    public void eligibleUnicodeEscapeIsNeutralised() {
        // a single backslash before "u002a" becomes two, so the compiler cannot decode it
        assertThat(CommentHelper.escapeUnicodeEscapes("\\u002a\\u002f"), is("\\\\u002a\\\\u002f"));
    }

    @Test
    public void malformedUnicodeEscapeIsNeutralised() {
        // backslash-u not followed by hex would be an "illegal unicode escape"; neutralise it too
        assertThat(CommentHelper.escapeUnicodeEscapes("run \\user now"), is("run \\\\user now"));
    }

    @Test
    public void multipleUInEscapeIsNeutralised() {
        // a multi-u escape (backslash, u, u, 002a) is valid in Java
        assertThat(CommentHelper.escapeUnicodeEscapes("\\uu002a"), is("\\\\uu002a"));
    }

    @Test
    public void alreadySafeEvenBackslashRunIsUnchanged() {
        // two backslashes before u are not eligible, so nothing is added
        assertThat(CommentHelper.escapeUnicodeEscapes("\\\\u002a"), is("\\\\u002a"));
    }

    @Test
    public void oddBackslashRunBeforeUGetsOneMore() {
        // three backslashes (odd, eligible) before u -> four (even, safe)
        assertThat(CommentHelper.escapeUnicodeEscapes("\\\\\\u002a"), is("\\\\\\\\u002a"));
    }
}
