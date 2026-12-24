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

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;

import org.jsonschema2pojo.Schema;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class AllOfRuleTest {

    private final AllOfRule rule = new AllOfRule(new RuleFactory());

    @Test
    public void membersAreMergedKeyByKey() throws JsonProcessingException {
        JsonNode merged = merge("{'allOf':["
                + "{'type':'object','properties':{'a':{'type':'string'}}},"
                + "{'properties':{'b':{'type':'integer'}}}]}");

        assertThat(merged, is(json("{'type':'object','properties':{'a':{'type':'string'},'b':{'type':'integer'}}}")));
    }

    @Test
    public void keywordsBesideTheAllOfAreMergedLast() throws JsonProcessingException {
        JsonNode merged = merge("{'title':'Outer','allOf':[{'title':'First','minLength':1},{'title':'Second','minLength':2}],'maxLength':9}");

        assertThat(merged, is(json("{'title':'Outer','minLength':2,'maxLength':9}")));
    }

    @Test
    public void arraysAreJoinedWithoutRepeatingAValue() throws JsonProcessingException {
        JsonNode merged = merge("{'allOf':["
                + "{'required':['a','b'],'javaEnums':[{'name':'ONE'}]},"
                + "{'required':['b','c'],'javaEnums':[{'name':'ONE'},{'name':'TWO'}]}]}");

        assertThat(merged, is(json("{'required':['a','b','c'],'javaEnums':[{'name':'ONE'},{'name':'TWO'}]}")));
    }

    @Test
    public void enumKeepsOnlyTheValuesThatEveryMemberAllows() throws JsonProcessingException {
        JsonNode merged = merge("{'allOf':[{'enum':[1,'1',2,3]},{'enum':[3,'1',4]}]}");

        assertThat(merged, is(json("{'enum':['1',3]}")));
    }

    @Test
    public void membersOfMembersAreMerged() throws JsonProcessingException {
        JsonNode merged = merge("{'allOf':[{'allOf':[{'properties':{'a':{}}},{'properties':{'b':{}}}]},{'properties':{'c':{}}}]}");

        assertThat(merged, is(json("{'properties':{'a':{},'b':{},'c':{}}}")));
    }

    @Test
    public void refsAreFollowedAndReferencedSchemasDoNotGiveTheirIdentity() throws JsonProcessingException {
        JsonNode merged = merge("{'allOf':[{'$ref':'#/definitions/base'},{'description':'written in place','properties':{'extra':{}}}],"
                + "'definitions':{"
                + "'base':{'$ref':'#/definitions/realBase'},"
                + "'realBase':{'type':'object','title':'Base','description':'The base','javaType':'com.example.Base','javaName':'Base','$id':'urn:base','properties':{'id':{}}}}}");

        assertThat(merged.get("properties"), is(json("{'id':{},'extra':{}}")));
        assertThat(merged.get("type").asText(), is("object"));

        // what names or describes the referenced schema is not taken, what is written in place is
        assertThat(merged.has("title"), is(false));
        assertThat(merged.has("javaType"), is(false));
        assertThat(merged.has("javaName"), is(false));
        assertThat(merged.has("$id"), is(false));
        assertThat(merged.get("description").asText(), is("written in place"));
    }

    @Test
    public void refsAreMadeAbsoluteWhenTheSchemaHasALocation() throws JsonProcessingException {
        JsonNode node = json("{'allOf':[{'properties':{"
                + "'local':{'$ref':'#/definitions/thing'},"
                + "'root':{'$ref':'#'},"
                + "'sibling':{'$ref':'other.json'},"
                + "'siblingPart':{'$ref':'other.json#/definitions/thing'},"
                + "'elsewhere':{'$ref':'http://example.com/elsewhere.json'},"
                + "'list':{'type':'array','items':{'$ref':'../up.json'}},"
                + "'$ref':{'type':'string'}}}],"
                + "'default':{'$ref':'not a ref'}}");

        JsonNode merged = rule.merge(node, new Schema(URI.create("file:/schemas/sub/root.json#/definitions/composed"), node, null));

        assertThat(merged.get("properties"), is(json("{"
                + "'local':{'$ref':'file:/schemas/sub/root.json#/definitions/thing'},"
                + "'root':{'$ref':'file:/schemas/sub/root.json'},"
                + "'sibling':{'$ref':'file:/schemas/sub/other.json'},"
                + "'siblingPart':{'$ref':'file:/schemas/sub/other.json#/definitions/thing'},"
                + "'elsewhere':{'$ref':'http://example.com/elsewhere.json'},"
                + "'list':{'type':'array','items':{'$ref':'file:/schemas/up.json'}},"
                + "'$ref':{'type':'string'}}")));

        // a value is not a schema
        assertThat(merged.get("default"), is(json("{'$ref':'not a ref'}")));
    }

    @Test
    public void refsAreLeftAloneWhenTheSchemaHasNoLocation() throws JsonProcessingException {
        JsonNode merged = merge("{'allOf':[{'properties':{'local':{'$ref':'#/definitions/thing'}}}],'definitions':{'thing':{}}}");

        assertThat(merged.get("properties"), is(json("{'local':{'$ref':'#/definitions/thing'}}")));
    }

    @Test
    public void theSchemaThatIsMergedIsNotChanged() throws JsonProcessingException {
        JsonNode node = json("{'allOf':[{'properties':{'a':{'type':'string'}}},{'properties':{'a':{'minLength':1}}}]}");
        JsonNode before = node.deepCopy();

        rule.merge(node, new Schema(null, node, null));

        assertThat(node, is(before));
    }

    @Test
    public void anAllOfThatIncludesItselfIsRejected() throws JsonProcessingException {
        JsonNode node = json("{'allOf':[{'$ref':'#/definitions/a'}],'definitions':{"
                + "'a':{'allOf':[{'$ref':'#/definitions/b'}]},"
                + "'b':{'allOf':[{'$ref':'#/definitions/a'}]}}}");

        assertThrows(IllegalArgumentException.class, () -> rule.merge(node, new Schema(null, node, null)));
    }

    private JsonNode merge(String schema) throws JsonProcessingException {
        JsonNode node = json(schema);
        return rule.merge(node, new Schema(null, node, null));
    }

    private static JsonNode json(String content) throws JsonProcessingException {
        return new ObjectMapper().readTree(content.replace('\'', '"'));
    }

}
