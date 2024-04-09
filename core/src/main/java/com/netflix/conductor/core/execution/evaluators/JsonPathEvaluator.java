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

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.netflix.conductor.core.exception.TerminateWorkflowException;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.Filter;
import com.jayway.jsonpath.Option;
import com.jayway.jsonpath.Predicate;
import com.jayway.jsonpath.internal.path.PredicateContextImpl;
import com.jayway.jsonpath.spi.json.JsonSmartJsonProvider;

@Component(JsonPathEvaluator.NAME)
public class JsonPathEvaluator implements Evaluator {

    public static final String NAME = "jsonpath";
    private static final Logger LOGGER = LoggerFactory.getLogger(JsonPathEvaluator.class);

    private static final JsonSmartJsonProvider IGNORE_CASE_JSON_PROVIDER =
            new JsonSmartJsonProvider() {
                @Override
                public Object getMapValue(final Object obj, final String key) {
                    final Object val = super.getMapValue(obj, key);
                    if (Objects.isNull(val)) {
                        return null;
                    }
                    if (String.class.isAssignableFrom(val.getClass())) {
                        return ((String) val).toLowerCase();
                    }

                    if (val instanceof Collection) {
                        final Collection<?> collection = (Collection<?>) val;
                        return collection.stream()
                                .filter(Objects::nonNull)
                                .map(
                                        result -> {
                                            if (String.class.isAssignableFrom(result.getClass())) {
                                                return ((String) result).toLowerCase();
                                            }
                                            return result;
                                        })
                                .collect(Collectors.toList());
                    }
                    return val;
                }
            };

    private static final Configuration CONFIGURATION =
            Configuration.defaultConfiguration()
                    .jsonProvider(IGNORE_CASE_JSON_PROVIDER)
                    .addOptions(Option.STRICT_MODE);

    @Override
    public Object evaluate(String expression, Object input) {
        LOGGER.debug("JsonPath evaluator -- evaluating: {}", expression);
        if (Objects.isNull(input)) {
            String errorMsg = "Input Parameters is null";
            LOGGER.error(errorMsg);
            throw new TerminateWorkflowException(errorMsg);
        }
        if (input instanceof Map) {
            final Predicate.PredicateContext predicateContext =
                    new PredicateContextImpl(input, input, CONFIGURATION, new HashMap<>());

            final boolean result = Filter.parse(expression).apply(predicateContext);

            LOGGER.debug("JsonPath evaluator -- result: {}", result);
            return result ? "true" : "false";
        }

        String errorMsg =
                String.format(
                        "Input has to be a Map containing key/value pairs: %s", input.getClass());
        LOGGER.error(errorMsg);
        throw new TerminateWorkflowException(errorMsg);
    }
}
