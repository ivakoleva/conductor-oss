/*
 * Copyright 2024 Conductor Authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 */
package com.netflix.conductor.core.execution.evaluators;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.netflix.conductor.core.exception.TerminateWorkflowException;

import static org.junit.jupiter.api.Assertions.*;

public class JsonPathEvaluatorTest {

    private final JsonPathEvaluator jsonPathEvaluator = new JsonPathEvaluator();
    private Map<String, Object> input;

    @BeforeEach
    public void beforeEach() {
        input = new HashMap<>();
        input.put("property_1", "Hello");
        input.put("property_2", 42);
        input.put("property_3", true);
        input.put("property_4", null);
        input.put("property_5", 3.14159);
        input.put("property_6", "World");
        input.put("property_7", -10);
        input.put("property_8", false);
        input.put("property_9", "3f6ab4a1-451f-450e-91fb-c2cab429e538");
        input.put("property_10", "");
        input.put("property_11", "e4acd9e3-ed95-48d3-8539-590ada03c185");
        input.put("property_12", 0);
        input.put("property_13", 7.5);
        input.put("property_14", "Random");
        input.put("property_15", "Value");
        input.put("property_16", 1687960715);
        input.put("property_17", true);
        input.put("property_18", -5);
        input.put("property_19", "JSON");
        input.put("property_20", List.of("BEARS", "beets", "battlestar galactica"));
        input.put(
                "property_nested",
                Map.of("nested_1", "HELLO", "nested_2", Map.of("level_2", "WORLD!")));
        input.put(
                "property_nested_list",
                Map.of("string_1", "HELLO", "list_2", List.of("LEVEL_2", "WORLD!")));
    }

    private static Stream<Arguments> filterAndResult() {
        return Stream.of(
                Arguments.of(
                        "[?((@['property_9'] == '3f6ab4a1-451f-450e-91fb-c2cab429e538') && (@['property_2'] <= 66))]",
                        "true"),
                Arguments.of(
                        "[?((@['property_9'] == '3f6ab4a1-451f-450e-91fb-c2cab429e538') && (@['property_2'] <= 1))]",
                        "false"),
                Arguments.of("[?(@['property_2'] == 42 && @['does_not_exist'] != 2)]", "false"),
                Arguments.of(
                        "[?((@['property_9'] == '3f6ab4a1-451f-450e-91fb-c2cab429e538') && (@['property_4'] <= 1))]",
                        "false"),
                Arguments.of("[?(@['does_not_exist'] NIN ['1','2'])]", "false"),
                Arguments.of(
                        "[?(@.property_nested.nested_1 == 'hello' && @.property_nested.nested_2.level_2 == 'world!')]",
                        "true"),
                Arguments.of(
                        "[?(@.property_nested_list.string_1 == 'hello' && @.property_nested_list.list_2 ANYOF ['world!'])]",
                        "true"),
                Arguments.of("[?(@['property_20'] ANYOF ['bears'])]", "true"),
                Arguments.of("[?((!@['property_4'] || @['property_4'] == null))]", "true"),
                Arguments.of(
                        "[?((!@['property_4'] || @['property_4'] == null) && @['property_12'] == 0)]",
                        "true"),
                Arguments.of(
                        "[?(@['property_12'] == 0 && (!@['property_4'] || @['property_4'] == null))]",
                        "true"),
                Arguments.of("[?((@['property_1'] && @['property_1'] != null))]", "true"),
                Arguments.of("[?((@['property_10'] && @['property_10'] != null))]", "true"));
    }

    @ParameterizedTest
    @MethodSource("filterAndResult")
    public void testJsonPathEvaluator(final String filter, final String expected) {
        final Object result = this.jsonPathEvaluator.evaluate(filter, input);
        assertTrue(result instanceof String);
        assertEquals(expected, result);
    }

    private static Stream<Arguments> exceptionalInputs() {
        return Stream.of(
                Arguments.of(null, TerminateWorkflowException.class),
                Arguments.of(new Date(), TerminateWorkflowException.class));
    }

    @ParameterizedTest
    @MethodSource("exceptionalInputs")
    public void testJsonPathEvaluatorWithInvalidInput(
            final Object input, final Class<Throwable> throwableClass) {
        final String expression = "[?(@['property_9'] == '3f6ab4a1-451f-450e-91fb-c2cab429e538')]";
        assertThrows(throwableClass, () -> this.jsonPathEvaluator.evaluate(expression, input));
    }
}
