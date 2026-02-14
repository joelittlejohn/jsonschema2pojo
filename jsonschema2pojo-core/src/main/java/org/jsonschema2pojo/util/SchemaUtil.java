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

import com.fasterxml.jackson.databind.JsonNode;

import static java.util.function.Predicate.not;

public class SchemaUtil {

    private static final String DEFAULT_TYPE_NAME = "any";

    /**
     * Returns the schema's type name, excluding {@code "null"} from type arrays
     *
     * @param node the schema node
     * @return the type name, or {@code "any"} if no single type can be determined
     */
    public static String getTypeName(JsonNode node) {
        if (node.has("type")) {
            final JsonNode typeNode = node.get("type");
            if (typeNode.isArray() && !typeNode.isEmpty()) {
                final var typeValues = typeNode.valueStream().map(JsonNode::asText).filter(not("null"::equals)).toList();

                if (typeValues.size() == 1) {
                    return typeValues.get(0);
                }
            } else if (typeNode.isTextual()) {
                return typeNode.asText();
            }
        }

        return DEFAULT_TYPE_NAME;
    }

}
