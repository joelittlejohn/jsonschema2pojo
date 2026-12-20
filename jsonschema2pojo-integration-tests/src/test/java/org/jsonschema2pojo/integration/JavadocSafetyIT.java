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

package org.jsonschema2pojo.integration;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;

import java.io.File;
import java.io.IOException;

import org.jsonschema2pojo.integration.util.Jsonschema2PojoRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.thoughtworks.qdox.JavaProjectBuilder;
import com.thoughtworks.qdox.model.JavaClass;
import com.thoughtworks.qdox.model.JavaField;

public class JavadocSafetyIT {

    @RegisterExtension
    public Jsonschema2PojoRule schemaRule = new Jsonschema2PojoRule();

    /**
     * Schema comment text that contains Java Unicode-escape introducers must not
     * be written into the generated Javadoc in a form the compiler would decode.
     * The compiler decodes Unicode escapes before lexing, including inside
     * comments, so an un-neutralised escape for the comment terminator would
     * close the comment early (and a malformed escape would be a hard compile
     * error), letting schema text break out of the comment.
     * <p>
     * The schema description here mixes several interesting cases: a
     * comment-terminator escape, a letter escape, a malformed escape, a Windows
     * path and a regular expression (whose backslashes must survive untouched),
     * and a run that is already safe. The whole description must round-trip into
     * the generated field comment: the eligible escape introducers doubled so
     * the compiler cannot decode them, and every other backslash left as a
     * single backslash. Generation and compilation succeeding also proves the
     * comment did not break out.
     */
    @Test
    public void unicodeEscapesInDescriptionAreNeutralisedButOtherBackslashesSurvive() throws IOException {

        schemaRule.generateAndCompile("/schema/javadocSafety/unicodeEscapeDescription.json", "com.example");

        File generatedJavaFile = schemaRule.generated("com/example/UnicodeEscapeDescription.java");

        JavaProjectBuilder javaDocBuilder = new JavaProjectBuilder();
        javaDocBuilder.addSource(generatedJavaFile);

        JavaClass generatedClass = javaDocBuilder.getClassByName("com.example.UnicodeEscapeDescription");
        JavaField field = generatedClass.getFieldByName("field");

        assertThat(field.getComment(), is(equalTo(
                "terminator \\\\u002a\\\\u002f letter \\\\u0041 path C:\\temp regex \\d+ malformed \\\\user safe \\\\u002a end")));
    }
}
