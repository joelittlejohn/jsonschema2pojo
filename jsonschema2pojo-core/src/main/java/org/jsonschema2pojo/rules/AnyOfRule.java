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

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jsonschema2pojo.Jsonschema2Pojo;
import org.jsonschema2pojo.Schema;
import org.jsonschema2pojo.model.JAnnotatedClass;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.codemodel.ClassType;
import com.sun.codemodel.JClassAlreadyExistsException;
import com.sun.codemodel.JClassContainer;
import com.sun.codemodel.JDefinedClass;
import com.sun.codemodel.JMod;
import com.sun.codemodel.JPackage;
import com.sun.codemodel.JType;

/**
 * Applies the "anyOf" and "oneOf" schema rules.
 * <p>
 * When every member describes an object, a marker interface is generated
 * and the type generated for each member implements it. A member of type
 * "null" only says that the value may be absent. In every other case the
 * keyword is a constraint on a value whose type is given by the rest of the
 * schema, and the type is chosen as if the keyword were not there.
 *
 * @see <a href="https://json-schema.org/understanding-json-schema/reference/combining#anyOf">anyOf</a>
 * @see <a href="https://json-schema.org/understanding-json-schema/reference/combining#oneOf">oneOf</a>
 */
public class AnyOfRule implements Rule<JClassContainer, JType> {

    private final RuleFactory ruleFactory;

    protected AnyOfRule(RuleFactory ruleFactory) {
        this.ruleFactory = ruleFactory;
    }

    /**
     * Applies this schema rule to take the required code generation steps.
     *
     * @param nodeName
     *            the name of the schema node that has the "anyOf" or "oneOf"
     * @param node
     *            the schema node that has the "anyOf" or "oneOf"
     * @param parent
     *            the parent node
     * @param generatableType
     *            the container to which any new type is added
     * @param currentSchema
     *            the schema that node is the content of
     * @return the marker interface, or the type of the only member that is
     *         not "null", or the type that the schema has without the
     *         "anyOf" or "oneOf"
     */
    @Override
    public JType apply(String nodeName, JsonNode node, JsonNode parent, JClassContainer generatableType, Schema currentSchema) {

        String keyword = node.has("anyOf") ? "anyOf" : "oneOf";
        JsonNode subSchemas = node.get(keyword);

        List<Integer> members = new ArrayList<>();
        if (subSchemas.isArray()) {
            for (int i = 0; i < subSchemas.size(); i++) {
                if (!isNull(subSchemas.get(i))) {
                    members.add(i);
                }
            }
        }

        // A schema that says what it is in its own right (it has properties, or a type that is not "object")
        // uses anyOf/oneOf to constrain that value, not to choose between types.
        if (members.isEmpty() || describesItsOwnType(node)) {
            return typeWithoutUnion(nodeName, node, parent, generatableType, currentSchema);
        }

        // [ X, null ] is an X that may be absent
        if (members.size() == 1 && subSchemas.size() > 1) {
            JsonNode only = subSchemas.get(members.get(0));
            return ruleFactory.getSchemaRule().apply(nodeName, only, node, generatableType, memberSchema(currentSchema, keyword, members.get(0), only));
        }

        Set<JsonNode> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        visited.add(node);
        if (!everyMemberDescribesAnObject(subSchemas, currentSchema, visited)) {
            return typeWithoutUnion(nodeName, node, parent, generatableType, currentSchema);
        }

        JPackage _package = generatableType.getPackage();
        JDefinedClass markerInterface;
        try {
            markerInterface = _package._class(JMod.PUBLIC, ruleFactory.getNameHelper().getUniqueClassName(nodeName, node, _package), ClassType.INTERFACE);
        } catch (JClassAlreadyExistsException e) {
            return e.getExistingClass();
        }

        // as for an object, the type may be given annotations, and it is recorded before the members are visited
        // so that a member that refers back to this schema finds it
        JType unionType = ruleFactory.getValidRule().apply(nodeName, node, parent, markerInterface, currentSchema);
        currentSchema.setJavaTypeIfEmpty(unionType);

        String discriminatorProperty = node.path("discriminator").path("propertyName").isTextual()
                ? node.get("discriminator").get("propertyName").asText() : null;

        Map<String, JDefinedClass> subTypes = new LinkedHashMap<>();
        for (int i : members) {
            JsonNode subSchema = subSchemas.get(i);

            JType memberType = ruleFactory.getSchemaRule().apply(
                    memberName(nodeName, subSchema, i), subSchema, node, generatableType, memberSchema(currentSchema, keyword, i, subSchema));

            JDefinedClass memberClass = generatedType(memberType);
            if (memberClass != null) {
                memberClass._implements(markerInterface);

                String typeId = typeId(node, subSchema, currentSchema, discriminatorProperty, memberClass);
                if (subTypes.containsKey(typeId) && subTypes.get(typeId) != memberClass) {
                    typeId = memberClass.name();
                }
                subTypes.put(typeId, memberClass);
            }
        }

        if (!subTypes.isEmpty()) {
            ruleFactory.getAnnotator().subTypeInfo(markerInterface, discriminatorProperty, subTypes);
        }

        return unionType;
    }

    /**
     * The generated class or interface that a type stands for, if any. The
     * type of a member is the generated type with annotations when
     * validation annotations are included.
     */
    private JDefinedClass generatedType(JType type) {
        if (type instanceof JAnnotatedClass) {
            type = ((JAnnotatedClass) type).basis();
        }
        return type instanceof JDefinedClass ? (JDefinedClass) type : null;
    }

    private JType typeWithoutUnion(String nodeName, JsonNode node, JsonNode parent, JClassContainer generatableType, Schema currentSchema) {
        return ruleFactory.getTypeRule().apply(nodeName, node, parent, generatableType.getPackage(), currentSchema);
    }

    private boolean isNull(JsonNode subSchema) {
        return subSchema.path("type").asText().equals("null");
    }

    private boolean describesItsOwnType(JsonNode node) {
        return node.has("properties") || node.has("existingJavaType")
                || (node.has("type") && !node.path("type").asText().equals("object"));
    }

    private boolean everyMemberDescribesAnObject(JsonNode subSchemas, Schema owner, Set<JsonNode> visited) {
        boolean anyMember = false;
        for (JsonNode subSchema : subSchemas) {
            if (!isNull(subSchema)) {
                if (!describesAnObject(subSchema, owner, visited)) {
                    return false;
                }
                anyMember = true;
            }
        }
        return anyMember;
    }

    /**
     * Whether the given member (following any $ref, and with any "allOf"
     * merged) is certain to produce a class or an interface: it is an
     * object, or it is itself an "anyOf" or "oneOf" in which every member
     * is.
     */
    private boolean describesAnObject(JsonNode subSchema, Schema owner, Set<JsonNode> visited) {
        Set<Schema> followed = Collections.newSetFromMap(new IdentityHashMap<>());
        while (subSchema.path("$ref").isTextual()) {
            owner = ruleFactory.getSchemaStore().create(owner, subSchema.get("$ref").asText(), ruleFactory.getGenerationConfig().getRefFragmentPathDelimiters());
            if (!followed.add(owner)) {
                return false;
            }
            subSchema = owner.getContent();
        }

        if (!visited.add(subSchema)) {
            // a member that leads back to a schema that is already being looked at adds nothing new
            return true;
        }

        JsonNode content = AllOfRule.mergedView(ruleFactory, subSchema, owner);

        if (content.has("properties") || content.path("type").asText().equals("object")) {
            return true;
        }
        if (content.has("type") || content.has("enum") || content.has("existingJavaType") || content != subSchema) {
            return false;
        }

        return everyMemberDescribesAnObject(content.has("anyOf") ? content.get("anyOf") : content.path("oneOf"), owner, visited);
    }

    /**
     * The schema of a member. A member that is written in place is a schema
     * in its own right at a known position in the document it is part of,
     * and is looked up there, so that references inside it resolve as they
     * do anywhere else and its id is not the id of any other schema.
     */
    private Schema memberSchema(Schema currentSchema, String keyword, int index, JsonNode subSchema) {
        if (subSchema.has("$ref")) {
            return currentSchema;
        }
        String position = currentSchema.getId() == null || currentSchema.getId().getFragment() == null
                ? "" : currentSchema.getId().getFragment();
        return ruleFactory.getSchemaStore().create(currentSchema, "#" + position + "/" + keyword + "/" + index,
                ruleFactory.getGenerationConfig().getRefFragmentPathDelimiters());
    }

    /**
     * The value of the discriminator property that selects a member. In
     * order of preference: the value that the member itself fixes the
     * property to (with "const", or an "enum" of one value), the name that
     * the "mapping" of the discriminator gives to the member's $ref, the
     * name the member is referred to by, its title, and the name of its
     * Java type.
     */
    private String typeId(JsonNode node, JsonNode subSchema, Schema currentSchema, String discriminatorProperty, JDefinedClass memberClass) {
        if (discriminatorProperty != null) {
            JsonNode property = content(subSchema, currentSchema).path("properties").path(discriminatorProperty);
            if (property.has("const")) {
                return property.get("const").asText();
            }
            if (property.path("enum").size() == 1) {
                return property.get("enum").get(0).asText();
            }
            if (subSchema.path("$ref").isTextual()) {
                for (Map.Entry<String, JsonNode> mapping : node.path("discriminator").path("mapping").properties()) {
                    if (mapping.getValue().asText().equals(subSchema.get("$ref").asText())) {
                        return mapping.getKey();
                    }
                }
            }
        }
        String nameFromRef = nameFromRef(subSchema);
        if (nameFromRef != null) {
            return nameFromRef;
        }
        return subSchema.has("title") ? subSchema.get("title").asText() : memberClass.name();
    }

    private JsonNode content(JsonNode subSchema, Schema owner) {
        Set<Schema> followed = Collections.newSetFromMap(new IdentityHashMap<>());
        while (subSchema.path("$ref").isTextual()) {
            owner = ruleFactory.getSchemaStore().create(owner, subSchema.get("$ref").asText(), ruleFactory.getGenerationConfig().getRefFragmentPathDelimiters());
            if (!followed.add(owner)) {
                break;
            }
            subSchema = owner.getContent();
        }
        return AllOfRule.mergedView(ruleFactory, subSchema, owner);
    }

    private String memberName(String parentName, JsonNode subSchema, int index) {
        String nameFromRef = nameFromRef(subSchema);
        if (nameFromRef != null) {
            return nameFromRef;
        }
        if (subSchema.has("title")) {
            return subSchema.get("title").asText();
        }
        return parentName + "Option" + index;
    }

    private String nameFromRef(JsonNode subSchema) {
        if (!subSchema.path("$ref").isTextual() || "#".equals(subSchema.get("$ref").asText())) {
            return null;
        }

        String ref = subSchema.get("$ref").asText();
        String nameFromRef;
        if (!ref.contains("#")) {
            nameFromRef = Jsonschema2Pojo.getNodeName(ref, ruleFactory.getGenerationConfig());
        } else {
            String[] nameParts = split(ref, "/\\#");
            nameFromRef = nameParts[nameParts.length - 1];
        }

        return URLDecoder.decode(nameFromRef, StandardCharsets.UTF_8);
    }

}
