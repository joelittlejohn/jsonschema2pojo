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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import org.jsonschema2pojo.DefaultGenerationConfig;
import org.jsonschema2pojo.GenerationConfig;
import org.jsonschema2pojo.exception.GenerationException;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.codemodel.JCodeModel;

public class NameHelperTest {

    private static final ObjectNode NODE = JsonNodeFactory.instance.objectNode();

    private final NameHelper nameHelper = new NameHelper(new DefaultGenerationConfig());

    @Test
    public void testGetterNamedCorrectly() {
        assertThat(nameHelper.getGetterName("foo", new JCodeModel().BOOLEAN, NODE), is("isFoo"));
        assertThat(nameHelper.getGetterName("foo", new JCodeModel().INT, NODE), is("getFoo"));
        assertThat(nameHelper.getGetterName("oAuth2State", new JCodeModel().INT, NODE), is("getoAuth2State"));
        assertThat(nameHelper.getGetterName("URL", new JCodeModel().INT, NODE), is("getUrl"));
    }

    @Test
    public void testSetterNamedCorrectly() {
        assertThat(nameHelper.getSetterName("foo", NODE), is("setFoo"));
        assertThat(nameHelper.getSetterName("oAuth2State", NODE), is("setoAuth2State"));
        assertThat(nameHelper.getSetterName("URL", NODE), is("setUrl"));
    }

    @Test
    public void testBuilderNamedCorrectly() {
        assertThat(nameHelper.getBuilderName("foo", NODE), is("withFoo"));
        assertThat(nameHelper.getBuilderName("oAuth2State", NODE), is("withoAuth2State"));
        assertThat(nameHelper.getBuilderName("URL", NODE), is("withUrl"));
    }

    @Test
    public void testClassNameCorrectly() {
        assertThat(nameHelper.getClassName("foo", NODE), is("foo"));
        assertThat(nameHelper.getClassName("foo", node("title", "bar")), is("foo"));
        assertThat(nameHelper.getClassName("foo", node("javaName", "bar")), is("bar"));
        assertThat(nameHelper.getClassName("foo", node("javaName", "bar").put("title", "abc")), is("bar"));

        // TITLE_ATTRIBUTE
        NameHelper nameHelper = helper();
        assertThat(nameHelper.getClassName("foo", node("title", "bar")), is("Bar"));
        assertThat(nameHelper.getClassName("foo", node("title", "i am bar")), is("IAmBar"));
        assertThat(nameHelper.getClassName("foo", node("javaName", "bar")), is("bar"));
        assertThat(nameHelper.getClassName("foo", node("javaName", "bar").put("title", "abc")), is("bar"));
    }

    @Test
    public void checkJavaTypeNameAcceptsValidNames() {
        NameHelper.checkJavaTypeName("javaType", "Foo");
        NameHelper.checkJavaTypeName("javaType", "com.example.Foo");
        NameHelper.checkJavaTypeName("javaJsonView", "com.example.MyJsonViewClass");
    }

    @Test
    public void checkJavaTypeNameRejectsInvalidNames() {
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaTypeName("javaType", "com.exa mple.Foo"));
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaTypeName("javaType", "com.example-x.Foo"));
        // "package" is a reserved word and not a legal package segment
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaTypeName("javaType", "com.example.package.Foo"));
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaTypeName("javaType", ""));
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaTypeName("javaType", null));
    }

    @Test
    public void checkJavaIdentifierAcceptsValidIdentifiers() {
        NameHelper.checkJavaIdentifier("javaName", "foo");
        NameHelper.checkJavaIdentifier("javaEnums/javaEnumNames", "FOO_BAR");
    }

    @Test
    public void checkJavaIdentifierRejectsInvalidIdentifiers() {
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaIdentifier("javaName", "not a name"));
        // a qualified name is not a single identifier
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaIdentifier("javaName", "com.example.Foo"));
        // reserved word
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaIdentifier("javaEnums/javaEnumNames", "class"));
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaIdentifier("javaName", ""));
        assertThrows(GenerationException.class, () -> NameHelper.checkJavaIdentifier("javaName", null));
    }

    @Test
    public void getFieldNameRejectsInvalidJavaName() {
        assertThrows(GenerationException.class, () -> nameHelper.getFieldName("foo", node("javaName", "not a name")));
    }

    @Test
    public void getClassNameRejectsInvalidJavaName() {
        assertThrows(GenerationException.class, () -> nameHelper.getClassName("foo", node("javaName", "not a name")));
    }

    private NameHelper helper() {
        GenerationConfig config = mock(GenerationConfig.class);
        when(config.isUseTitleAsClassname()).thenReturn(true);
        return new NameHelper(config);
    }

    private ObjectNode node(String key, String value) {
        return JsonNodeFactory.instance.objectNode()
                .put(key, value);
    }
}
