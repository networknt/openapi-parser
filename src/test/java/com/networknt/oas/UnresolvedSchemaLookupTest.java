package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.networknt.jsonoverlay.Overlay;

class UnresolvedSchemaLookupTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "{$ref: '#/missing'}",
            "{type: array, items: {$ref: '#/missing'}}",
            "{type: object, additionalProperties: {$ref: '#/missing'}}",
            "{not: {$ref: '#/missing'}}"
    })
    void locateReferenceAtDiagnosticPointer(String schema, @TempDir Path dir) throws Exception {
        var doc = """
                openapi: 3.0.0
                info: {title: Test, version: 1.0.0}
                paths: {}
                components:
                  parameters:
                    Foo: {name: foo, in: query, schema: %s}
                """.formatted(schema);
        var model = new OpenApi3Parser().parse(doc, dir.resolve("api.yaml").toUri().toURL());
        assertFalse(model.isValid());
        assertEquals(1, model.getValidationItems().size());
        var pointer = model.getValidationItems().iterator().next().getPositionInfo().getPointer();
        var overlay = Overlay.of(model);
        assertEquals("#/missing", overlay.toJson().at(pointer).path("$ref").asText());
        var site = overlay.find(pointer);
        assertNotNull(site, () -> "Cannot locate reference at " + pointer);
        assertEquals(pointer.toString(), Overlay.of(site).getPathFromRoot());
        assertEquals("#/missing", Overlay.of(site).toJson().path("$ref").asText());
        assertNull(overlay.find(pointer + "/type"));

        var parameter = model.getParameter("Foo");
        switch (pointer.last().getMatchingProperty()) {
            case "schema" -> parameter.setSchema(null);
            case "items" -> parameter.getSchema().setItemsSchema(null);
            case "not" -> parameter.getSchema().setNotSchema(null);
            case "additionalProperties" -> parameter.getSchema().setAdditionalPropertiesSchema(null);
        }
        assertNull(overlay.find(pointer));
        assertTrue(overlay.toJson().at(pointer).isMissingNode());
    }
}
