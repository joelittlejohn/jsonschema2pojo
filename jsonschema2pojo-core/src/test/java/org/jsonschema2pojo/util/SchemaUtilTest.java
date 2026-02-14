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
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.databind.ObjectMapper;

public class SchemaUtilTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void getTypeNameReturnsTextualTypeValue() throws Exception {
        assertThat(SchemaUtil.getTypeName(mapper.readTree("{\"type\":\"object\"}")), equalTo("object"));
    }

    @ParameterizedTest
    @MethodSource("schemasWithSingleArrayType")
    public void getTypeNameReturnsSingleNonNullArrayTypeValue(String schema, String expectedType) throws Exception {
        assertThat(SchemaUtil.getTypeName(mapper.readTree(schema)), equalTo(expectedType));
    }

    private static Stream<Arguments> schemasWithSingleArrayType() {
        return Stream.of(
                arguments("{\"type\":[\"object\"]}", "object"),
                arguments("{\"type\":[null, \"array\"]}", "array"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"type\":[]}",
            "{\"type\":[null]}",
            "{\"type\":[null, \"string\",\"integer\"]}",
            "{\"type\":null}",
            "{\"type\":42}"
    })
    public void getTypeNameReturnsAny_whenNoSingleTypeCanBeDetermined(String schema) throws Exception {
        assertThat(SchemaUtil.getTypeName(mapper.readTree(schema)), equalTo("any"));
    }

}
