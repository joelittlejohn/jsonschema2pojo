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

package org.jsonschema2pojo;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.codemodel.JDefinedClass;
import com.sun.codemodel.JEnumConstant;
import com.sun.codemodel.JFieldVar;
import com.sun.codemodel.JMethod;

/**
 * Adds annotations to generated types for compatibility with a JSON
 * serialization library.
 * <p>
 * Annotators that need the generation configuration should add a constructor
 * with {@link GenerationConfig} arg. Annotators that don't need the
 * configuration need only add a default constructor.
 */
public interface Annotator {

    /**
     * Add the necessary annotation to dictate correct type information during
     * serialization and deserialization; often required with polymorphic types.
     *
     * @see <a
      *      href="https://github.com/FasterXML/jackson-docs/wiki/JacksonPolymorphicDeserialization">Jackson Docs - Polymorphic Type Handling</a>
     *
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param schema
     *            the object schema associated with this clazz
     */
    void typeInfo(JDefinedClass clazz, JsonNode schema);

    /**
     * Add the necessary annotation to dictate correct property order during
     * serialization
     *
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertiesNode
     *            the properties to be ordered
     */
    void propertyOrder(JDefinedClass clazz, JsonNode propertiesNode);

    /**
     * Add the necessary annotation to cause only non-null values to be included
     * during serialization.
     *
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param schema
     *            the object schema associated with this clazz
     */
    void propertyInclusion(JDefinedClass clazz, JsonNode schema);

    /**
     * Add the necessary annotation to mark a Java field as a JSON property
     *
     * @param field
     *            the field that contains data that will be serialized
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyName
     *            the name of the JSON property that this field represents
     * @param propertyNode
     *            the schema node defining this property
     */
    void propertyField(JFieldVar field, JDefinedClass clazz, String propertyName, JsonNode propertyNode);

    /**
     * Add the necessary annotation to mark a Java method as the getter for a
     * JSON property
     *
     * @param getter
     *            the method that will be used to get the value of the given
     *            JSON property
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyName
     *            the name of the JSON property that this getter gets
     */
    void propertyGetter(JMethod getter, JDefinedClass clazz, String propertyName);

    /**
     * Add the necessary annotation to mark a Java method as the setter for a
     * JSON property
     *
     * @param setter
     *            the method that will be used to set the value of the given
     *            JSON property
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyName
     *            the name of the JSON property that this setter sets
     */
    void propertySetter(JMethod setter, JDefinedClass clazz, String propertyName);

    /**
     * Add the necessary annotation to mark a Java method as the getter for
     * additional JSON property values that do not match any of the other
     * property names found in the bean.
     *
     * @param getter
     *            the method that will be used to get the values of additional
     *            properties
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     */
    void anyGetter(JMethod getter, JDefinedClass clazz);

    /**
     * Add the necessary annotation to mark a Java method as the setter for
     * additional JSON property values that do not match any of the other
     * property names found in the bean.
     *
     * @param setter
     *            the method that will be used to set the values of additional
     *            properties
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     */
    void anySetter(JMethod setter, JDefinedClass clazz);

    /**
     * Add the necessary annotation to mark a static Java method as the
     * creator/factory method which can choose the correct Java enum value for a
     * given JSON value during deserialization.
     *
     * @param _enum
     *            a generated enum class, that needs serialization annotations
     * @param creatorMethod
     *            the method that can create a Java enum value from a JSON value
     */
    void enumCreatorMethod(JDefinedClass _enum, JMethod creatorMethod);

    /**
     * Add the necessary annotation to mark a Java method as the value method
     * that is used to turn a Java enum value into a JSON value during
     * serialization.
     *
     * @param _enum
     *            a generated enum class, that needs serialization annotations
     * @param valueMethod
     *            the enum instance method that can create a JSON value during
     *            serialization
     */
    void enumValueMethod(JDefinedClass _enum, JMethod valueMethod);

    /**
     * Add the necessary annotations to an enum constant. For instance, to force
     * the given value to be used when serializing.
     *
     * @param _enum
     *            a generated enum class, that needs serialization annotations
     * @param constant
     *            one of the constants within _enum
     * @param value
     *            the value to use when serializing this constant
     */
    void enumConstant(JDefinedClass _enum, JEnumConstant constant, String value);

    /**
     * Indicates whether the annotation style that this annotator uses can
     * support the JSON Schema 'additionalProperties' feature. In other words,
     * can the deserializer associated with this annotation style gather
     * unexpected, additional json properties and does it expect to include them
     * somewhere in the target Java instance.
     * <p>
     * Jackson is able to use it's <code>JsonAnyGetter</code> and
     * <code>JsonAnySetter</code> features for this purpose, hence for Jackson
     * annotators, this method will return <code>true</code>. Gson does not
     * support 'additional' property values (they are silently discarded at
     * deserialization time), hence for Gson annotators, this method would
     * return <code>false</code>. Moshi 1.x behaves similar to Gson and therefore
     * returns <code>false</code>.
     *
     * @return Whether this annotator has any way to support 'additional
     *         properties'.
     */
    boolean isAdditionalPropertiesSupported();

    /**
     * Add the necessary annotations to a date-time field. For instance, to format
     * the date-time in the expected style.
     *
     * @param field
     *            the field that contains data that will be serialized
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyNode
     *            the schema node defining this property
     */
    void dateTimeField(JFieldVar field, JDefinedClass clazz, JsonNode propertyNode);

    /**
     * Add the necessary annotations to a date field. For instance, to format
     * the date in the expected style.
     *
     * @param field
     *            the field that contains data that will be serialized
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyNode
     *            the schema node defining this property
     */
    void dateField(JFieldVar field, JDefinedClass clazz, JsonNode propertyNode);

    /**
     * Add the necessary annotations to a time field. For instance, to format
     * the time in the expected style.
     *
     * @param field
     *            the field that contains data that will be serialized
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyNode
     *            the schema node defining this property
     */
    void timeField(JFieldVar field, JDefinedClass clazz, JsonNode propertyNode);

    /**
     * Add the necessary annotations to the field that will hold 'additional' properties.
     *
     * @param field
     *            the field (usually a Map) that will hold properties that are not explicitly mentioned in the schema
     * @param clazz
     *            a generated pojo class, that needs serialization annotations
     * @param propertyName
     *            unused
     */
    void additionalPropertiesField(JFieldVar field, JDefinedClass clazz, String propertyName);

    /**
     * Indicates whether type hint annotations should be added to support polymorphic deserialization.
     *
     * @param node
     *            the relevant schema node
     *
     * @return <code>true</code> if the JSON library supports polymorphic deserialization AND the
     *         deserializationClassProperty is present in this schema
     */
    boolean isPolymorphicDeserializationSupported(JsonNode node);

    /**
     * Add the necessary annotations to the marker interface generated for
     * an anyOf/oneOf schema, and to the types that implement it, to support
     * polymorphic deserialization.
     *
     * @param markerInterface
     *            the generated marker interface for the anyOf/oneOf
     * @param discriminatorProperty
     *            the name of the JSON property whose value tells the
     *            subtypes apart, or <code>null</code> if the schema does
     *            not name one
     * @param subTypes
     *            the generated types that implement the marker interface,
     *            each keyed by the value of the discriminator property
     *            that selects it
     */
    default void subTypeInfo(JDefinedClass markerInterface, String discriminatorProperty, Map<String, JDefinedClass> subTypes) {
    }
}
