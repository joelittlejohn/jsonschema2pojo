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

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.jsonschema2pojo.exception.GenerationException;
import org.jsonschema2pojo.integration.util.Jsonschema2PojoRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Schema values that name Java constructs directly ("javaType", "javaName",
 * custom enum constant names, "javaJsonView") are written into the generated
 * source verbatim. A value that is not a legal Java name is a schema error, so
 * generation must fail rather than emit uncompilable (or injected) source.
 */
public class JavaNameValidationIT {

    @RegisterExtension
    public Jsonschema2PojoRule schemaRule = new Jsonschema2PojoRule();

    @Test
    public void invalidJavaTypeIsRejected() {
        assertThrows(GenerationException.class,
                () -> schemaRule.generate("/schema/javaNameValidation/invalidJavaType.json", "com.example"));
    }

    @Test
    public void invalidJavaNameIsRejected() {
        assertThrows(GenerationException.class,
                () -> schemaRule.generate("/schema/javaNameValidation/invalidJavaName.json", "com.example"));
    }

    @Test
    public void invalidJavaEnumNameIsRejected() {
        assertThrows(GenerationException.class,
                () -> schemaRule.generate("/schema/javaNameValidation/invalidJavaEnumName.json", "com.example"));
    }

    @Test
    public void invalidJavaJsonViewIsRejected() {
        assertThrows(GenerationException.class,
                () -> schemaRule.generate("/schema/javaNameValidation/invalidJavaJsonView.json", "com.example"));
    }
}
