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

import static java.util.Arrays.*;
import static java.util.stream.Collectors.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.jsonschema2pojo.integration.util.CodeGenerationHelper.*;

import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.List;

import org.jsonschema2pojo.integration.util.Jsonschema2PojoRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeName;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.TypeFactory;

public class AnyOfOneOfIT {

    @RegisterExtension public Jsonschema2PojoRule schemaRule = new Jsonschema2PojoRule();

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void simpleAnyOfGeneratesMarkerInterfaceAndImplementations() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/simpleAnyOf.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.SimpleAnyOf");
        Method shapeGetter = parentType.getMethod("getShape");
        Class<?> shapeInterface = shapeGetter.getReturnType();

        // The property type should be an interface
        assertThat(shapeInterface.isInterface(), is(true));

        // Child types should implement the interface
        Class<?> circle = cl.loadClass("com.example.Circle");
        Class<?> rectangle = cl.loadClass("com.example.Rectangle");
        assertThat(shapeInterface.isAssignableFrom(circle), is(true));
        assertThat(shapeInterface.isAssignableFrom(rectangle), is(true));

        // Child types have their own properties
        assertThat(circle.getDeclaredField("radius"), is(notNullValue()));
        assertThat(rectangle.getDeclaredField("width"), is(notNullValue()));
        assertThat(rectangle.getDeclaredField("height"), is(notNullValue()));
    }

    @Test
    public void anyOfWithRefGeneratesInterfaceImplementedByReferencedTypes() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfWithRef.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.AnyOfWithRef");
        Method choiceGetter = parentType.getMethod("getChoice");
        Class<?> choiceInterface = choiceGetter.getReturnType();

        assertThat(choiceInterface.isInterface(), is(true));

        Class<?> target1 = cl.loadClass("com.example.AnyOfRefTarget1");
        Class<?> target2 = cl.loadClass("com.example.AnyOfRefTarget2");
        assertThat(choiceInterface.isAssignableFrom(target1), is(true));
        assertThat(choiceInterface.isAssignableFrom(target2), is(true));
    }

    @Test
    public void simpleOneOfBehavesLikeAnyOf() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/simpleOneOf.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.SimpleOneOf");
        Method paymentGetter = parentType.getMethod("getPayment");
        Class<?> paymentInterface = paymentGetter.getReturnType();

        assertThat(paymentInterface.isInterface(), is(true));

        Class<?> creditCard = cl.loadClass("com.example.CreditCard");
        Class<?> bankAccount = cl.loadClass("com.example.BankAccount");
        assertThat(paymentInterface.isAssignableFrom(creditCard), is(true));
        assertThat(paymentInterface.isAssignableFrom(bankAccount), is(true));

        assertThat(creditCard.getDeclaredField("cardNumber"), is(notNullValue()));
        assertThat(bankAccount.getDeclaredField("accountNumber"), is(notNullValue()));
    }

    @Test
    public void anyOfWithPrimitiveFallsBackToObject() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfWithPrimitive.json", "com.example");

        Class<?> type = cl.loadClass("com.example.AnyOfWithPrimitive");
        Method getter = type.getMethod("getValue");

        assertThat(getter.getReturnType(), is(equalTo(Object.class)));
    }

    @Test
    public void anyOfAllPrimitivesFallsBackToObject() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfAllPrimitives.json", "com.example");

        Class<?> type = cl.loadClass("com.example.AnyOfAllPrimitives");
        Method getter = type.getMethod("getValue");

        assertThat(getter.getReturnType(), is(equalTo(Object.class)));
    }

    @Test
    public void emptyAnyOfFallsBackToObject() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/emptyAnyOf.json", "com.example");

        Class<?> type = cl.loadClass("com.example.EmptyAnyOf");
        Method getter = type.getMethod("getValue");

        assertThat(getter.getReturnType(), is(equalTo(Object.class)));
    }

    @Test
    public void singleChildAnyOfGeneratesInterfaceWithOneImplementation() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/singleChildAnyOf.json", "com.example");

        Class<?> type = cl.loadClass("com.example.SingleChildAnyOf");
        Method getter = type.getMethod("getItem");
        Class<?> itemInterface = getter.getReturnType();

        assertThat(itemInterface.isInterface(), is(true));

        Class<?> onlyOption = cl.loadClass("com.example.OnlyOption");
        assertThat(itemInterface.isAssignableFrom(onlyOption), is(true));
        assertThat(onlyOption.getDeclaredField("name"), is(notNullValue()));
    }

    @Test
    public void anyOfNoExplicitTypeTreatsChildrenAsObjects() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfNoExplicitType.json", "com.example");

        Class<?> type = cl.loadClass("com.example.AnyOfNoExplicitType");
        Method getter = type.getMethod("getData");
        Class<?> dataInterface = getter.getReturnType();

        assertThat(dataInterface.isInterface(), is(true));

        Class<?> alpha = cl.loadClass("com.example.Alpha");
        Class<?> beta = cl.loadClass("com.example.Beta");
        assertThat(dataInterface.isAssignableFrom(alpha), is(true));
        assertThat(dataInterface.isAssignableFrom(beta), is(true));
    }

    @Test
    public void anyOfTopLevelGeneratesInterface() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfTopLevel.json", "com.example");

        Class<?> topLevelInterface = cl.loadClass("com.example.AnyOfTopLevel");
        assertThat(topLevelInterface.isInterface(), is(true));

        Class<?> foo = cl.loadClass("com.example.Foo");
        Class<?> bar = cl.loadClass("com.example.Bar");
        assertThat(topLevelInterface.isAssignableFrom(foo), is(true));
        assertThat(topLevelInterface.isAssignableFrom(bar), is(true));
    }

    @Test
    public void anyOfWithDiscriminatorAddsJsonTypeInfoAnnotation() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfWithDiscriminator.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.AnyOfWithDiscriminator");
        Method petGetter = parentType.getMethod("getPet");
        Class<?> petInterface = petGetter.getReturnType();

        assertThat(petInterface.isInterface(), is(true));

        // Marker interface should have @JsonTypeInfo
        JsonTypeInfo typeInfo = petInterface.getAnnotation(JsonTypeInfo.class);
        assertThat(typeInfo, is(notNullValue()));
        assertThat(typeInfo.use(), is(JsonTypeInfo.Id.NAME));
        assertThat(typeInfo.include(), is(JsonTypeInfo.As.EXISTING_PROPERTY));
        assertThat(typeInfo.property(), is("petType"));

        // Marker interface should have @JsonSubTypes
        JsonSubTypes subTypes = petInterface.getAnnotation(JsonSubTypes.class);
        assertThat(subTypes, is(notNullValue()));
        assertThat(subTypes.value().length, is(2));

        // Child types should have @JsonTypeName
        Class<?> cat = cl.loadClass("com.example.Cat");
        Class<?> dog = cl.loadClass("com.example.Dog");
        assertThat(petInterface.isAssignableFrom(cat), is(true));
        assertThat(petInterface.isAssignableFrom(dog), is(true));

        JsonTypeName catTypeName = cat.getAnnotation(JsonTypeName.class);
        assertThat(catTypeName, is(notNullValue()));
        assertThat(catTypeName.value(), is("Cat"));

        JsonTypeName dogTypeName = dog.getAnnotation(JsonTypeName.class);
        assertThat(dogTypeName, is(notNullValue()));
        assertThat(dogTypeName.value(), is("Dog"));
    }

    @Test
    public void oneOfWithDiscriminatorAddsJsonTypeInfoAnnotation() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfWithDiscriminator.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.OneOfWithDiscriminator");
        Method vehicleGetter = parentType.getMethod("getVehicle");
        Class<?> vehicleInterface = vehicleGetter.getReturnType();

        assertThat(vehicleInterface.isInterface(), is(true));

        // Marker interface should have @JsonTypeInfo
        JsonTypeInfo typeInfo = vehicleInterface.getAnnotation(JsonTypeInfo.class);
        assertThat(typeInfo, is(notNullValue()));
        assertThat(typeInfo.use(), is(JsonTypeInfo.Id.NAME));
        assertThat(typeInfo.include(), is(JsonTypeInfo.As.EXISTING_PROPERTY));
        assertThat(typeInfo.property(), is("vehicleType"));

        // Marker interface should have @JsonSubTypes
        JsonSubTypes subTypes = vehicleInterface.getAnnotation(JsonSubTypes.class);
        assertThat(subTypes, is(notNullValue()));
        assertThat(subTypes.value().length, is(2));

        // Child types should have @JsonTypeName
        Class<?> car = cl.loadClass("com.example.Car");
        Class<?> bicycle = cl.loadClass("com.example.Bicycle");
        assertThat(vehicleInterface.isAssignableFrom(car), is(true));
        assertThat(vehicleInterface.isAssignableFrom(bicycle), is(true));

        JsonTypeName carTypeName = car.getAnnotation(JsonTypeName.class);
        assertThat(carTypeName, is(notNullValue()));
        assertThat(carTypeName.value(), is("Car"));

        JsonTypeName bicycleTypeName = bicycle.getAnnotation(JsonTypeName.class);
        assertThat(bicycleTypeName, is(notNullValue()));
        assertThat(bicycleTypeName.value(), is("Bicycle"));
    }

    @Test
    public void anyOfWithoutDiscriminatorDeducesTheSubtypeFromItsProperties() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/simpleAnyOf.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.SimpleAnyOf");
        Method shapeGetter = parentType.getMethod("getShape");
        Class<?> shapeInterface = shapeGetter.getReturnType();

        // No discriminator, so the subtype has to be worked out from the properties that are present
        JsonTypeInfo typeInfo = shapeInterface.getAnnotation(JsonTypeInfo.class);
        assertThat(typeInfo, is(notNullValue()));
        assertThat(typeInfo.use(), is(JsonTypeInfo.Id.DEDUCTION));
        assertThat(shapeInterface.getAnnotation(JsonSubTypes.class).value().length, is(2));

        ObjectMapper mapper = mapperThatFindsClassesIn(cl);

        Object circleHolder = mapper.readValue("{\"shape\":{\"radius\":2.5}}", parentType);
        assertThat(cl.loadClass("com.example.Circle").isInstance(shapeGetter.invoke(circleHolder)), is(true));

        Object rectangleHolder = mapper.readValue("{\"shape\":{\"width\":1,\"height\":2}}", parentType);
        assertThat(cl.loadClass("com.example.Rectangle").isInstance(shapeGetter.invoke(rectangleHolder)), is(true));

        // Nothing is added to the JSON that is written
        assertThat(mapper.writeValueAsString(circleHolder), is("{\"shape\":{\"radius\":2.5}}"));
    }

    @Test
    public void anyOfWithDiscriminatorDeserializesToCorrectSubtype() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfWithDiscriminator.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.AnyOfWithDiscriminator");
        Class<?> cat = cl.loadClass("com.example.Cat");
        Class<?> dog = cl.loadClass("com.example.Dog");

        // Deserialize a Cat
        Object catOwner = mapper.readValue(
                "{\"pet\":{\"petType\":\"Cat\",\"huntingSkill\":\"lazy\"}}", parentType);
        Object catPet = new PropertyDescriptor("pet", parentType).getReadMethod().invoke(catOwner);
        assertThat(cat.isInstance(catPet), is(true));
        assertThat(new PropertyDescriptor("huntingSkill", cat).getReadMethod().invoke(catPet), is("lazy"));

        // Deserialize a Dog
        Object dogOwner = mapper.readValue(
                "{\"pet\":{\"petType\":\"Dog\",\"breed\":\"labrador\"}}", parentType);
        Object dogPet = new PropertyDescriptor("pet", parentType).getReadMethod().invoke(dogOwner);
        assertThat(dog.isInstance(dogPet), is(true));
        assertThat(new PropertyDescriptor("breed", dog).getReadMethod().invoke(dogPet), is("labrador"));
    }

    @Test
    public void oneOfWithDiscriminatorDeserializesToCorrectSubtype() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfWithDiscriminator.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.OneOfWithDiscriminator");
        Class<?> car = cl.loadClass("com.example.Car");
        Class<?> bicycle = cl.loadClass("com.example.Bicycle");

        // Deserialize a Car
        Object carOwner = mapper.readValue(
                "{\"vehicle\":{\"vehicleType\":\"Car\",\"doors\":4}}", parentType);
        Object carVehicle = new PropertyDescriptor("vehicle", parentType).getReadMethod().invoke(carOwner);
        assertThat(car.isInstance(carVehicle), is(true));
        assertThat(new PropertyDescriptor("doors", car).getReadMethod().invoke(carVehicle), is(4));

        // Deserialize a Bicycle
        Object bicycleOwner = mapper.readValue(
                "{\"vehicle\":{\"vehicleType\":\"Bicycle\",\"gears\":21}}", parentType);
        Object bicycleVehicle = new PropertyDescriptor("vehicle", parentType).getReadMethod().invoke(bicycleOwner);
        assertThat(bicycle.isInstance(bicycleVehicle), is(true));
        assertThat(new PropertyDescriptor("gears", bicycle).getReadMethod().invoke(bicycleVehicle), is(21));
    }

    @Test
    public void anyOfWithDiscriminatorRoundTrips() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfWithDiscriminator.json", "com.example");

        Class<?> parentType = cl.loadClass("com.example.AnyOfWithDiscriminator");
        Class<?> cat = cl.loadClass("com.example.Cat");

        // Deserialize, serialize, deserialize again
        Object original = mapper.readValue(
                "{\"pet\":{\"petType\":\"Cat\",\"huntingSkill\":\"expert\"}}", parentType);
        String json = mapper.writeValueAsString(original);
        Object roundTripped = mapper.readValue(json, parentType);

        Object pet = new PropertyDescriptor("pet", parentType).getReadMethod().invoke(roundTripped);
        assertThat(cat.isInstance(pet), is(true));
        assertThat(new PropertyDescriptor("huntingSkill", cat).getReadMethod().invoke(pet), is("expert"));
        assertThat(new PropertyDescriptor("petType", cat).getReadMethod().invoke(pet), is("Cat"));
    }

    @Test
    public void oneOfThatConstrainsAnObjectDoesNotReplaceItsProperties() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfAsConstraint.json", "com.example");
        Class<?> type = cl.loadClass("com.example.OneOfAsConstraint");

        // The oneOf only says which properties are required
        assertThat(type.isInterface(), is(false));
        assertThat(type.getDeclaredField("email").getType(), is(equalTo(String.class)));
        assertThat(type.getDeclaredField("phone").getType(), is(equalTo(String.class)));

        // An object with no properties of its own is still a class
        Class<?> contactType = type.getDeclaredField("contact").getType();
        assertThat(contactType.getName(), is("com.example.Contact"));
        assertThat(contactType.isInterface(), is(false));
    }

    @Test
    public void anyOfThatConstrainsAStringLeavesItAString() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfAsConstraint.json", "com.example");
        Class<?> type = cl.loadClass("com.example.OneOfAsConstraint");

        assertThat(type.getDeclaredField("code").getType(), is(equalTo(String.class)));
    }

    @Test
    public void oneOfOfConstValuesCanBeRead() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfAsConstraint.json", "com.example");
        Class<?> type = cl.loadClass("com.example.OneOfAsConstraint");

        assertThat(type.getDeclaredField("status").getType(), is(equalTo(Object.class)));

        Object instance = mapper.readValue("{\"email\":\"a@example.com\",\"status\":\"active\"}", type);
        assertThat(type.getMethod("getStatus").invoke(instance), is("active"));
    }

    @Test
    public void refsInsideInlineAnyOfMembersAreResolved() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfInlineWithRefs.json", "com.example");

        // A ref to a definition in the same file, and a ref to another file
        assertThat(cl.loadClass("com.example.Owned").getMethod("getOwner").getReturnType(), is(equalTo(cl.loadClass("com.example.Person"))));
        assertThat(cl.loadClass("com.example.Leased").getMethod("getLessor").getReturnType(), is(equalTo(cl.loadClass("com.example.AnyOfRefTarget1"))));
    }

    @Test
    public void inlineAnyOfMembersKeepTheirOwnNestedTypes() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfMembersWithSameProperty.json", "com.example");

        // Both members have an "items" array, with different contents
        assertThat(itemType(cl.loadClass("com.example.Words"), "items"), is(equalTo(String.class)));
        assertThat(itemType(cl.loadClass("com.example.Numbers"), "items"), is(equalTo(Integer.class)));
    }

    @Test
    public void anyOfOfOneMemberAndNullIsThatMember() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/anyOfWithNull.json", "com.example");
        Class<?> type = cl.loadClass("com.example.AnyOfWithNull");

        assertThat(type.getMethod("getHome").getReturnType(), is(equalTo(cl.loadClass("com.example.Address"))));
        assertThat(type.getMethod("getName").getReturnType(), is(equalTo(String.class)));
    }

    @Test
    public void recursiveOneOfUsesOneInterfaceThroughout() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/recursiveOneOf.json", "com.example");
        Class<?> parentType = cl.loadClass("com.example.RecursiveOneOf");
        Class<?> expression = cl.loadClass("com.example.Expression");
        Class<?> literal = cl.loadClass("com.example.Literal");
        Class<?> sum = cl.loadClass("com.example.Sum");

        assertThat(expression.isInterface(), is(true));
        assertThat(parentType.getMethod("getExpression").getReturnType(), is(equalTo(expression)));

        // A member that refers back to the oneOf gets the same interface
        assertThat(sum.getMethod("getLeft").getReturnType(), is(equalTo(expression)));
        assertThat(sum.getMethod("getRight").getReturnType(), is(equalTo(expression)));

        Object parent = mapperThatFindsClassesIn(cl).readValue(
                "{\"expression\":{\"left\":{\"value\":1},\"right\":{\"left\":{\"value\":2},\"right\":{\"value\":3}}}}", parentType);
        Object outerSum = parentType.getMethod("getExpression").invoke(parent);
        assertThat(sum.isInstance(outerSum), is(true));
        assertThat(literal.isInstance(sum.getMethod("getLeft").invoke(outerSum)), is(true));
        assertThat(sum.isInstance(sum.getMethod("getRight").invoke(outerSum)), is(true));
    }

    @Test
    public void discriminatorValuesAreTakenFromTheSchema() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfWithDiscriminatorValues.json", "com.example");
        Class<?> parentType = cl.loadClass("com.example.OneOfWithDiscriminatorValues");
        Method petGetter = parentType.getMethod("getPet");
        Class<?> cat = cl.loadClass("com.example.Cat");
        Class<?> dog = cl.loadClass("com.example.Dog");
        Class<?> bird = cl.loadClass("com.example.Bird");
        Class<?> fish = cl.loadClass("com.example.Fish");

        // The value is fixed by the member with "const"
        assertThat(cat.getAnnotation(JsonTypeName.class).value(), is("feline"));
        assertThat(cat.isInstance(petGetter.invoke(mapper.readValue("{\"pet\":{\"kind\":\"feline\",\"lives\":9}}", parentType))), is(true));

        // The value is fixed by the member with an "enum" of one value
        assertThat(dog.getAnnotation(JsonTypeName.class).value(), is("canine"));
        assertThat(dog.isInstance(petGetter.invoke(mapper.readValue("{\"pet\":{\"kind\":\"canine\",\"breed\":\"collie\"}}", parentType))), is(true));

        // The value is given by the "mapping" of the discriminator
        assertThat(bird.getAnnotation(JsonTypeName.class).value(), is("avian"));
        assertThat(bird.isInstance(petGetter.invoke(mapper.readValue("{\"pet\":{\"kind\":\"avian\",\"wingspan\":1.5}}", parentType))), is(true));

        // Otherwise the value is the name that the member is referred to by
        assertThat(fish.getAnnotation(JsonTypeName.class).value(), is("fish"));
        assertThat(fish.isInstance(petGetter.invoke(mapper.readValue("{\"pet\":{\"kind\":\"fish\",\"depth\":3.5}}", parentType))), is(true));
    }

    @Test
    public void discriminatorValuesDoNotDependOnTheNamesOfGeneratedClasses() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfWithDiscriminatorValues.json", "com.example",
                config("classNamePrefix", "Api"));
        Class<?> parentType = cl.loadClass("com.example.ApiOneOfWithDiscriminatorValues");

        Object holder = mapper.readValue("{\"pet\":{\"kind\":\"fish\",\"depth\":3.5}}", parentType);

        assertThat(cl.loadClass("com.example.ApiFish").isInstance(parentType.getMethod("getPet").invoke(holder)), is(true));
    }

    @Test
    public void aTypeCanBeAMemberOfTwoOneOfsWithDiscriminators() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfSharedMember.json", "com.example");
        Class<?> parentType = cl.loadClass("com.example.OneOfSharedMember");
        Class<?> cat = cl.loadClass("com.example.Cat");

        assertThat(cl.loadClass("com.example.Pet").isAssignableFrom(cat), is(true));
        assertThat(cl.loadClass("com.example.FarmAnimal").isAssignableFrom(cat), is(true));
        assertThat(cat.getAnnotation(JsonTypeName.class).value(), is("cat"));

        Object holder = mapper.readValue(
                "{\"pet\":{\"kind\":\"cat\",\"lives\":9},\"farmAnimal\":{\"kind\":\"cow\",\"herd\":\"north\"}}", parentType);
        assertThat(cat.isInstance(parentType.getMethod("getPet").invoke(holder)), is(true));
        assertThat(cl.loadClass("com.example.Cow").isInstance(parentType.getMethod("getFarmAnimal").invoke(holder)), is(true));
    }

    @Test
    public void oneOfMembersCanBeAllOfCompositions() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfWithAllOfMembers.json", "com.example");
        Class<?> parentType = cl.loadClass("com.example.OneOfWithAllOfMembers");
        Class<?> cat = cl.loadClass("com.example.Cat");

        // The value of the discriminator is fixed inside the allOf of each member
        Object holder = mapper.readValue("{\"pet\":{\"kind\":\"feline\",\"name\":\"Tom\",\"lives\":9}}", parentType);
        Object pet = parentType.getMethod("getPet").invoke(holder);

        assertThat(cat.isInstance(pet), is(true));
        assertThat(cat.getMethod("getName").invoke(pet), is("Tom"));
        assertThat(cat.getMethod("getLives").invoke(pet), is(9));
    }

    @Test
    public void anyOfMembersImplementTheInterfaceWhenValidationAnnotationsAreIncluded() throws Exception {
        // With validation annotations, the type of an object property is the generated class with @Valid on it
        ClassLoader cl = schemaRule.generateAndCompile("/schema/anyOf/simpleAnyOf.json", "com.example",
                config("includeJsr303Annotations", true));
        Class<?> parentType = cl.loadClass("com.example.SimpleAnyOf");
        Class<?> shapeInterface = parentType.getMethod("getShape").getReturnType();

        assertThat(shapeInterface.isInterface(), is(true));
        assertThat(shapeInterface.isAssignableFrom(cl.loadClass("com.example.Circle")), is(true));
        assertThat(shapeInterface.isAssignableFrom(cl.loadClass("com.example.Rectangle")), is(true));
        assertThat(shapeInterface.getAnnotation(JsonSubTypes.class).value().length, is(2));

        // Validation carries on into whichever member the property holds
        List<String> annotations = stream(parentType.getDeclaredField("shape").getAnnotations())
                .map(a -> a.annotationType().getSimpleName()).collect(toList());
        assertThat(annotations, hasItem("Valid"));
    }

    @Test
    public void oneOfWithDiscriminatorCanBeReadWhenValidationAnnotationsAreIncluded() throws Exception {
        ClassLoader cl = schemaRule.generateAndCompile("/schema/oneOf/oneOfWithAllOfMembers.json", "com.example",
                config("includeJsr303Annotations", true));
        Class<?> parentType = cl.loadClass("com.example.OneOfWithAllOfMembers");
        Class<?> dog = cl.loadClass("com.example.Dog");

        assertThat(dog.getAnnotation(JsonTypeName.class).value(), is("canine"));

        Object holder = mapper.readValue("{\"pet\":{\"kind\":\"canine\",\"name\":\"Rex\",\"breed\":\"collie\"}}", parentType);

        assertThat(dog.isInstance(parentType.getMethod("getPet").invoke(holder)), is(true));
    }

    /**
     * With no discriminator, Jackson looks up the subtype that it has
     * deduced by its class name, so it has to be able to see the generated
     * classes.
     */
    private static ObjectMapper mapperThatFindsClassesIn(ClassLoader classLoader) {
        return new ObjectMapper().setTypeFactory(TypeFactory.defaultInstance().withClassLoader(classLoader));
    }

    private static Class<?> itemType(Class<?> type, String listProperty) throws Exception {
        ParameterizedType listType = (ParameterizedType) type.getDeclaredField(listProperty).getGenericType();
        return (Class<?>) listType.getActualTypeArguments()[0];
    }

}
