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

import static java.lang.Character.*;
import static javax.lang.model.SourceVersion.*;
import static org.apache.commons.lang3.StringUtils.*;

import org.apache.commons.lang3.Strings;
import org.apache.commons.text.WordUtils;
import org.jsonschema2pojo.GenerationConfig;
import org.jsonschema2pojo.exception.GenerationException;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.codemodel.JClass;
import com.sun.codemodel.JClassAlreadyExistsException;
import com.sun.codemodel.JDefinedClass;
import com.sun.codemodel.JPackage;
import com.sun.codemodel.JType;

public class NameHelper {

    public static final String ILLEGAL_CHARACTER_REGEX = "[^0-9a-zA-Z_$]";

    private final GenerationConfig generationConfig;

    public NameHelper(GenerationConfig generationConfig) {
        this.generationConfig = generationConfig;
    }

    /**
     * Checks that a value provided in the schema to name a Java type (for
     * example via <code>javaType</code> or <code>javaJsonView</code>) is a
     * legal Java name. These values are written into the generated source as
     * type references, so a value that is not a valid name is treated as an
     * error in the schema rather than being silently rewritten.
     *
     * @param schemaProperty
     *            the schema property the value was read from (used in the error message)
     * @param name
     *            the value provided in the schema
     * @throws GenerationException
     *             if the value is not a valid Java name
     */
    public static void checkJavaTypeName(String schemaProperty, String name) {
        if (name == null || !isName(name)) {
            throw new GenerationException(String.format(
                    "\"%s\" (given for \"%s\") is not a valid Java type name", name, schemaProperty));
        }
    }

    /**
     * Checks that a value provided in the schema to name a single Java
     * identifier (for example via <code>javaName</code> or a custom enum
     * constant name) is a legal Java identifier and not a reserved word. These
     * values are written into the generated source, so a value that is not a
     * valid identifier is treated as an error in the schema rather than being
     * silently rewritten.
     *
     * @param schemaProperty
     *            the schema property the value was read from (used in the error message)
     * @param name
     *            the value provided in the schema
     * @throws GenerationException
     *             if the value is not a valid Java identifier
     */
    public static void checkJavaIdentifier(String schemaProperty, String name) {
        if (name == null || !isIdentifier(name) || isKeyword(name)) {
            throw new GenerationException(String.format(
                    "\"%s\" (given for \"%s\") is not a valid Java identifier", name, schemaProperty));
        }
    }

    public String getBuilderTypeParameterName(JDefinedClass instanceClass) {
        return "T";
    }

    public String replaceIllegalCharacters(String name) {
        return name.replaceAll(ILLEGAL_CHARACTER_REGEX, "_");
    }

    public String normalizeName(String name) {
        name = capitalizeTrailingWords(name);

        if (isDigit(name.charAt(0))) {
            name = "_" + name;
        }

        return name;
    }

    public String capitalizeTrailingWords(String name) {
        char[] wordDelimiters = generationConfig.getPropertyWordDelimiters();

        if (Strings.CS.equals(name, "_")) {
          return "__";
        }

        if (containsAny(name, wordDelimiters)) {
            String capitalizedNodeName;
            if (areAllWordsUpperCaseBesideDelimiters(name, wordDelimiters)) {
                capitalizedNodeName = WordUtils.capitalizeFully(name, wordDelimiters);
            } else {
                capitalizedNodeName = WordUtils.capitalize(name, wordDelimiters);
            }
            name = name.charAt(0) + capitalizedNodeName.substring(1);

            for (char c : wordDelimiters) {
                name = remove(name, c);
            }
        } else if (areAllWordsUpperCaseBesideDelimiters(name, wordDelimiters)) {
            name = WordUtils.capitalizeFully(name, wordDelimiters);
        }

        return name;
    }

    private boolean areAllWordsUpperCaseBesideDelimiters(String words, char... delimiters) {
        char[] wordChars = words.toCharArray();
        for (char c : wordChars) {
            if (!containsAny("" + c, delimiters) && Character.isLowerCase(c)) {
                return false;
            }
        }
        return true;
    }

    private String makeLowerCamelCase(String name) {
        return toLowerCase(name.charAt(0)) + name.substring(1);
    }

    /**
     * Convert jsonFieldName into the equivalent Java field name by replacing illegal characters and normalizing it.
     *
     * @param jsonFieldName
     *         the name of the JSON property
     * @param node
     *         the JsonNode representing the schema for this property
     * @return a safe, appropriate Java field name
     */
    public String getPropertyName(String jsonFieldName, JsonNode node) {
        jsonFieldName = getFieldName(jsonFieldName, node);

        jsonFieldName = replaceIllegalCharacters(jsonFieldName);
        jsonFieldName = normalizeName(jsonFieldName);
        jsonFieldName = makeLowerCamelCase(jsonFieldName);

        if (isKeyword(jsonFieldName)) {
            jsonFieldName = "_" + jsonFieldName;
        }

        if (isKeyword(jsonFieldName)) {
            jsonFieldName += "_";
        }

        return jsonFieldName;
    }

    /**
     * Generate setter method name for property.
     *
     * @param propertyName
     *         the name of the property being set
     * @param node
     *         the JsonNode representing the schema for this property
     * @return a safe, appropriate name for the Java setter method
     */
    public String getSetterName(String propertyName, JsonNode node) {
        propertyName = getPropertyNameForAccessor(propertyName, node);

        String prefix = "set";

        String setterName;
        if (propertyName.length() > 1 && Character.isUpperCase(propertyName.charAt(1))) {
            setterName = prefix + propertyName;
        } else {
            setterName = prefix + capitalize(propertyName);
        }

        if (setterName.equals("setClass")) {
            setterName = "setClass_";
        }

        return setterName;
    }

    /**
     * Generate builder method name for property (like withXxx).
     *
     * @param propertyName
     *         the name of the property being added by this builder
     * @param node
     *         the JsonNode representing the schema for this property
     * @return a safe, appropriate name for the Java builder method
     */
    public String getBuilderName(String propertyName, JsonNode node) {
        propertyName = getPropertyNameForAccessor(propertyName, node);

        String prefix = "with";

        if (propertyName.length() > 1 && Character.isUpperCase(propertyName.charAt(1))) {
            return prefix + propertyName;
        } else {
            return prefix + capitalize(propertyName);
        }
    }

    /**
     * Generate a name for the class field that will hold this property.
     *
     * @param propertyName
     *         the name of the JSON property being added as a field
     * @param node
     *         the JsonNode representing the schema for this property
     * @return a safe, appropriate name for the Java class field
     */
    public String getFieldName(String propertyName, JsonNode node) {

        if (node != null && node.has("javaName")) {
            propertyName = node.get("javaName").textValue();
            checkJavaIdentifier("javaName", propertyName);
        }

        return propertyName;
    }

    public String getClassName(String propertyName, JsonNode node) {

        if (node != null) {
            if (node.has("javaName")) {
                propertyName = node.get("javaName").textValue();
                checkJavaIdentifier("javaName", propertyName);
            } else if (generationConfig.isUseTitleAsClassname() && node.has("title")) {
                String title = node.get("title").textValue();
                propertyName = WordUtils.capitalize(title).replaceAll(" ", "");
            }
        }

        return propertyName;
    }

    /**
     * Generate getter method name for property.
     *
     * @param propertyName
     *         the name of the property this getter will return
     * @param node
     *         the JsonNode representing the schema for this property
     * @return a safe, appropriate name for the Java getter method
     */
    public String getGetterName(String propertyName, JType type, JsonNode node) {
        propertyName = getPropertyNameForAccessor(propertyName, node);

        String prefix = type.equals(type.owner()._ref(boolean.class)) ? "is" : "get";

        String getterName;
        if (propertyName.length() > 1 && Character.isUpperCase(propertyName.charAt(1))) {
            getterName = prefix + propertyName;
        } else {
            getterName = prefix + capitalize(propertyName);
        }

        if (getterName.equals("getClass")) {
            getterName = "getClass_";
        }

        return getterName;
    }

    private String getPropertyNameForAccessor(String jsonPropertyName, JsonNode node) {
        jsonPropertyName = getFieldName(jsonPropertyName, node);
        jsonPropertyName = replaceIllegalCharacters(jsonPropertyName);
        jsonPropertyName = capitalizeTrailingWords(jsonPropertyName);
        return jsonPropertyName;
    }

    public String getBaseBuilderClassName(JClass outerClass) {
        return outerClass.name() + getBuilderClassNameSuffix(outerClass) + getBaseBuilderClassNameSuffix(outerClass);
    }

    public String getBaseBuilderClassNameSuffix(JClass outerClass) {
        return "Base";
    }

    public String getBuilderClassName(JClass outerClass) {
        return outerClass.name() + getBuilderClassNameSuffix(outerClass);
    }

    public String getBuilderClassNameSuffix(JClass outerClass) {
        return "Builder";
    }

    public String getUniqueClassName(String nodeName, JsonNode node, JPackage _package) {
        return makeUnique(getClassName(nodeName, node, _package), _package);
    }

    public String getClassName(String nodeName, JsonNode node, JPackage _package) {
        String prefix = generationConfig.getClassNamePrefix();
        String suffix = generationConfig.getClassNameSuffix();
        String fieldName = getClassName(nodeName, node);
        String capitalizedFieldName = capitalize(fieldName);
        String fullFieldName = createFullFieldName(capitalizedFieldName, prefix, suffix);

        String className = replaceIllegalCharacters(fullFieldName);
        return normalizeName(className);
    }

    private String createFullFieldName(String nodeName, String prefix, String suffix) {
        String returnString = nodeName;
        if (prefix != null) {
            returnString = prefix + returnString;
        }

        if (suffix != null) {
            returnString = returnString + suffix;
        }

        return returnString;
    }

    private String makeUnique(String className, JPackage _package) {
        try {
            JDefinedClass _class = _package._class(className);
            _package.remove(_class);
            return className;
        } catch (JClassAlreadyExistsException e) {
            return makeUnique(MakeUniqueClassName.makeUnique(className), _package);
        }
    }
}
