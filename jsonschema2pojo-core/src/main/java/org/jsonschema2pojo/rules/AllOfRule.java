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

package org.jsonschema2pojo.rules;

import static org.apache.commons.lang3.StringUtils.*;

import java.net.URI;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import org.jsonschema2pojo.Schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.codemodel.JClassContainer;
import com.sun.codemodel.JType;

/**
 * Applies the "allOf" schema rule.
 * <p>
 * The members of the "allOf" (following any $ref) and the keywords that
 * appear alongside it are merged into a single schema, which is then
 * processed as if it had been written that way.
 *
 * @see <a href="https://json-schema.org/understanding-json-schema/reference/combining#allOf">allOf</a>
 */
public class AllOfRule implements Rule<JClassContainer, JType> {

    /**
     * Keywords that name or describe one schema. A schema does not take
     * these from the schemas it refers to.
     */
    private static final Set<String> IDENTITY_KEYWORDS = Set.of(
            "javaType", "javaName", "title", "description", "$comment", "$id", "id", "$schema", "definitions", "$defs");

    /**
     * Keywords that may sit beside a lone $ref member without changing the
     * type that is referred to.
     */
    private static final Set<String> ANNOTATION_KEYWORDS = Set.of(
            "allOf", "title", "description", "$comment", "default", "examples", "readOnly", "writeOnly", "deprecated", "required", "javaName");

    /**
     * Keywords whose value is a map of names to schemas (the names are not
     * keywords).
     */
    private static final Set<String> SCHEMA_MAP_KEYWORDS = Set.of(
            "properties", "patternProperties", "definitions", "$defs", "dependencies", "dependentSchemas");

    /**
     * Keywords whose value is data, not a schema, and is not to be searched
     * for references.
     */
    private static final Set<String> DATA_KEYWORDS = Set.of("enum", "const", "default", "examples");

    private static final AtomicLong MERGED_SCHEMA_COUNT = new AtomicLong();

    private final RuleFactory ruleFactory;

    protected AllOfRule(RuleFactory ruleFactory) {
        this.ruleFactory = ruleFactory;
    }

    /**
     * Applies this schema rule to take the required code generation steps.
     * <p>
     * A schema whose "allOf" is a single $ref, with nothing beside it that
     * affects the type (a description or a default, say), produces the type
     * that the $ref produces. Any other schema is merged (see
     * {@link #merge(JsonNode, Schema)}) and the result is processed as an
     * ordinary schema.
     *
     * @param nodeName
     *            the name of the schema node that has the "allOf"
     * @param node
     *            the schema node that has the "allOf"
     * @param parent
     *            the parent node
     * @param generatableType
     *            the container to which any new type is added
     * @param currentSchema
     *            the schema that node is the content of
     * @return the Java type that the merged schema produces
     */
    @Override
    public JType apply(String nodeName, JsonNode node, JsonNode parent, JClassContainer generatableType, Schema currentSchema) {

        if (isAnnotatedReference(node)) {
            return ruleFactory.getSchemaRule().apply(nodeName, node.get("allOf").get(0), parent, generatableType, currentSchema);
        }

        ObjectNode merged = merge(node, currentSchema);

        return ruleFactory.getSchemaRule().apply(nodeName, merged, parent, generatableType, mergedSchema(merged, currentSchema));
    }

    /**
     * Produces the single schema that is equivalent to the given schema
     * with the members of its "allOf" folded in.
     * <p>
     * Members are folded in order, and then the keywords beside the
     * "allOf". Objects (like "properties") are merged key by key, arrays
     * (like "required") are joined without repeating a value, "enum" keeps
     * only the values that every member allows, and for any other keyword
     * the last value given replaces the earlier ones.
     * <p>
     * A $ref in the result is absolute wherever the schema it came from has
     * a location, so that it still refers to the same schema.
     *
     * @param node
     *            a schema node that has an "allOf"
     * @param owner
     *            a schema in the document that node is part of
     * @return the content of the merged schema
     */
    public ObjectNode merge(JsonNode node, Schema owner) {
        ObjectNode merged = JsonNodeFactory.instance.objectNode();
        mergeInto(merged, node, owner, false, Collections.newSetFromMap(new IdentityHashMap<>()));
        return merged;
    }

    /**
     * Gives the view of a schema node that other rules should read keywords
     * from: the merged schema if the node has an "allOf" (and the rule in
     * use for "allOf" is this one), else the node as it is.
     */
    static JsonNode mergedView(RuleFactory ruleFactory, JsonNode node, Schema owner) {
        if (node.has("allOf")) {
            Rule<JClassContainer, JType> allOfRule = ruleFactory.getAllOfRule();
            if (allOfRule instanceof AllOfRule) {
                return ((AllOfRule) allOfRule).merge(node, owner);
            }
        }
        return node;
    }

    private void mergeInto(ObjectNode target, JsonNode node, Schema owner, boolean referenced, Set<JsonNode> inProgress) {
        if (!inProgress.add(node)) {
            throw new IllegalArgumentException("A schema cannot be a member of its own allOf: " + owner.getId());
        }

        JsonNode members = node.path("allOf");
        if (members.isArray()) {
            for (JsonNode member : members) {
                JsonNode content = member;
                Schema contentOwner = owner;
                Set<Schema> followed = Collections.newSetFromMap(new IdentityHashMap<>());
                while (content.path("$ref").isTextual()) {
                    contentOwner = ruleFactory.getSchemaStore().create(contentOwner, content.get("$ref").asText(),
                            ruleFactory.getGenerationConfig().getRefFragmentPathDelimiters());
                    if (!followed.add(contentOwner)) {
                        throw new IllegalArgumentException("A $ref cannot lead back to itself: " + content.get("$ref").asText());
                    }
                    content = contentOwner.getContent();
                }
                if (content.isObject()) {
                    mergeInto(target, content, contentOwner, referenced || contentOwner != owner, inProgress);
                }
            }
        }

        ObjectNode own = ((ObjectNode) node).deepCopy();
        own.remove("allOf");
        if (referenced) {
            own.remove(IDENTITY_KEYWORDS);
        }
        if (isLocated(owner)) {
            makeReferencesAbsolute(own, owner.getId(), false);
        }
        deepMerge(target, own);

        inProgress.remove(node);
    }

    /**
     * The merged content is not found at any location, so it is given a
     * document of its own, in which it sits under a key that is never used
     * twice. The ids of the schemas inside it are then unlike the ids of
     * any other schemas.
     * <p>
     * The type chosen for the merged schema is also recorded against the
     * schema it was merged from, as soon as it is chosen, so that a $ref
     * back to that schema from inside the merged content finds the type.
     */
    private Schema mergedSchema(ObjectNode merged, final Schema owner) {
        ObjectNode document = JsonNodeFactory.instance.objectNode();

        JsonNode ownerDocument = owner.getGrandParent().getContent();
        if (!isLocated(owner) && ownerDocument.isObject()) {
            // a $ref in a document that has no location could not be made absolute, and is still relative to that document
            document.setAll((ObjectNode) ownerDocument);
        }

        String key;
        do {
            key = "allOf" + MERGED_SCHEMA_COUNT.incrementAndGet();
        } while (document.has(key));
        document.set(key, merged);

        return new Schema(URI.create("#/" + key), merged, new Schema(null, document, null)) {
            @Override
            public void setJavaType(JType javaType) {
                super.setJavaType(javaType);
                owner.setJavaTypeIfEmpty(javaType);
            }
        };
    }

    private boolean isAnnotatedReference(JsonNode node) {
        JsonNode members = node.get("allOf");
        if (!members.isArray() || members.size() != 1 || !members.get(0).path("$ref").isTextual()) {
            return false;
        }
        for (Map.Entry<String, JsonNode> keyword : node.properties()) {
            if (!ANNOTATION_KEYWORDS.contains(keyword.getKey())) {
                return false;
            }
            if (keyword.getKey().equals("required") && !keyword.getValue().isBoolean()) {
                return false;
            }
        }
        return true;
    }

    private boolean isLocated(Schema schema) {
        return schema.getId() != null && schema.getId().isAbsolute();
    }

    private void makeReferencesAbsolute(JsonNode node, URI base, boolean nodeIsMapOfSchemas) {
        if (node.isArray()) {
            for (JsonNode element : node) {
                makeReferencesAbsolute(element, base, false);
            }
        } else if (node.isObject()) {
            ObjectNode object = (ObjectNode) node;
            if (!nodeIsMapOfSchemas && object.path("$ref").isTextual()) {
                object.put("$ref", absolute(base, object.get("$ref").asText()));
            }
            for (Map.Entry<String, JsonNode> field : object.properties()) {
                if (nodeIsMapOfSchemas) {
                    makeReferencesAbsolute(field.getValue(), base, false);
                } else if (!DATA_KEYWORDS.contains(field.getKey())) {
                    makeReferencesAbsolute(field.getValue(), base, SCHEMA_MAP_KEYWORDS.contains(field.getKey()));
                }
            }
        }
    }

    private String absolute(URI base, String ref) {
        String document = substringBefore(base.toString(), "#");
        String path = substringBefore(ref, "#");
        String fragment = substringAfter(ref, "#");

        String absolute = path.isEmpty() ? document : URI.create(document).resolve(path).toString();
        return fragment.isEmpty() ? absolute : absolute + "#" + fragment;
    }

    private void deepMerge(ObjectNode target, ObjectNode source) {
        for (Map.Entry<String, JsonNode> field : source.properties()) {
            String name = field.getKey();
            JsonNode incoming = field.getValue();
            JsonNode existing = target.get(name);

            if (existing != null && existing.isObject() && incoming.isObject()) {
                deepMerge((ObjectNode) existing, (ObjectNode) incoming);
            } else if (existing != null && existing.isArray() && incoming.isArray()) {
                if (name.equals("enum")) {
                    target.set(name, valuesInBoth(existing, incoming));
                } else {
                    for (JsonNode value : incoming) {
                        if (!contains(existing, value)) {
                            ((ArrayNode) existing).add(value);
                        }
                    }
                }
            } else {
                target.set(name, incoming);
            }
        }
    }

    private ArrayNode valuesInBoth(JsonNode first, JsonNode second) {
        ArrayNode both = JsonNodeFactory.instance.arrayNode();
        for (JsonNode value : first) {
            if (contains(second, value)) {
                both.add(value);
            }
        }
        return both;
    }

    private boolean contains(JsonNode array, JsonNode value) {
        for (JsonNode element : array) {
            if (element.equals(value)) {
                return true;
            }
        }
        return false;
    }

}
