package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.networknt.jsonoverlay.Overlay;
import com.networknt.jsonoverlay.PropertiesOverlay;
import com.networknt.oas.model.EncodingProperty;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.model.Schema;
import com.networknt.oas.model.impl.SchemaImpl;

class SchemaFieldReviewTest {
	private static final String SPEC = """
			openapi: 3.0.0
			info: {title: Test, version: 1.0.0}
			paths: {}
			components:
			  requestBodies:
			    Upload:
			      content:
			        multipart/form-data:
			          schema:
			            type: object
			            properties:
			              part: {type: string}
			          encoding:
			            part:
			              headers:
			                X-Check: %s
			""";
	private static final String POINTER =
			"/components/requestBodies/Upload/content/multipart~1form-data/encoding/part/headers/X-Check";
	private final OpenApi3Parser parser = new OpenApi3Parser();

	private EncodingProperty encoding(OpenApi3 model) {
		return model.getRequestBody("Upload").getContentMediaType("multipart/form-data").getEncodingProperty("part");
	}

	@Test
	void findingInlineMediaSchemaExposesSchemaProperties() {
		var model = parser.parse(SPEC.formatted("{schema: {type: integer}}"), null);
		var media = model.getRequestBody("Upload").getContentMediaType("multipart/form-data");
		var schema = media.getSchema();
		var found = Overlay.of(model).find(Overlay.of(schema).getPathFromRoot());
		assertTrue(found instanceof Schema);
		assertSame(schema, found);
		assertEquals("object", Overlay.of((PropertiesOverlay<?>) found, "type", String.class).get());
	}

	@Test
	void inlineSchemaKeepsItsParentAndFieldName() {
		var model = parser.parse(SPEC.formatted("{schema: {type: integer}}"), null);
		var media = model.getRequestBody("Upload").getContentMediaType("multipart/form-data");
		var schema = Overlay.of(media.getSchema());
		assertEquals("schema", schema.getPathInParent());
		assertSame(media, schema.getParent());
	}

	private OpenApi3 withAdditionalProperties(String value) {
		return parser.parse(SPEC.formatted("{schema: {type: object, additionalProperties: " + value + "}}")
				+ "  schemas:\n    Count: {type: string}\n", null);
	}

	private Schema schema(OpenApi3 model) {
		return encoding(model).getHeaderObject("X-Check").getSchema();
	}

	@ParameterizedTest
	@ValueSource(strings = {"false", "true", "{$ref: '#/components/schemas/Count'}", "{$ref: '#/missing'}"})
	void replaceAdditionalPropertiesWithSchema(String initial) {
		var model = withAdditionalProperties(initial);
		var replacement = SchemaImpl.create(schema(model));
		replacement.setType("integer");
		schema(model).setAdditionalPropertiesSchema(replacement);
		model.validate();
		assertTrue(model.isValid());
		assertNull(schema(model).getAdditionalProperties());
		assertEquals("integer", schema(model).getAdditionalPropertiesSchema().getType());
		assertTrue(Overlay.of(model).toJson().at(POINTER + "/schema/additionalProperties/$ref").isMissingNode());
		var reparsed = parser.parse(Overlay.of(model).toJson().toString(), null);
		assertTrue(reparsed.isValid(), () -> reparsed.getValidationItems().toString());
		assertEquals("integer", schema(reparsed).getAdditionalPropertiesSchema().getType());
	}

	@Test
	void clearingAdditionalPropertiesRemovesTheReference() {
		var model = withAdditionalProperties("{$ref: '#/components/schemas/Count'}");
		schema(model).setAdditionalPropertiesSchema(null);
		assertTrue(Overlay.of(model).toJson().at(POINTER + "/schema/additionalProperties").isMissingNode());
	}

	@ParameterizedTest
	@ValueSource(strings = {"{type: string}", "{$ref: '#/components/schemas/Count'}", "{$ref: '#/missing'}"})
	void replaceAdditionalPropertiesWithBoolean(String initial) {
		var model = withAdditionalProperties(initial);
		Schema owner = schema(model);
		owner.setAdditionalProperties(false);
		model.validate();
		assertTrue(model.isValid());
		assertNull(owner.getAdditionalPropertiesSchema());
		var wire = Overlay.of(model).toJson();
		assertEquals("false", wire.at(POINTER + "/schema/additionalProperties").toString());
		assertEquals(Boolean.FALSE, schema(parser.parse(wire.toString(), null)).getAdditionalProperties());
		owner.setAdditionalProperties(null);
		assertTrue(Overlay.of(model).toJson().at(POINTER + "/schema/additionalProperties").isMissingNode());
	}

	@Test
	void failedSchemaAssignmentKeepsBooleanAndSuccessfulEditsSwitchRepresentations() {
		var model = withAdditionalProperties("true");
		Schema owner = schema(model);
		var invalid = schema(withAdditionalProperties("{$ref: '#/missing'}"));
		assertThrows(IllegalArgumentException.class, () -> owner.setAdditionalPropertiesSchema(invalid));
		assertEquals(Boolean.TRUE, owner.getAdditionalProperties());
		var replacement = SchemaImpl.create(owner);
		replacement.setType("number");
		owner.setAdditionalPropertiesSchema(replacement);
		assertSame(replacement, Overlay.of(model).find(POINTER + "/schema/additionalProperties"));
		owner.setAdditionalProperties(false);
		assertEquals("false", Overlay.of(model).toJson().at(POINTER + "/schema/additionalProperties").toString());
	}

	@Test
	void concreteSchemaNavigationAcrossOwners() {
		var model = parser.parse(SPEC.formatted("""
				{schema: {type: object, items: {type: integer}, not: {type: string}, additionalProperties: {type: number}}}
				""".strip()) + """
				  parameters:
				    Count: {in: query, name: count, schema: {type: integer}}
				""", null);
		var header = encoding(model).getHeaderObject("X-Check");
		var parameter = model.getParameter("Count");
		var media = model.getRequestBody("Upload").getContentMediaType("multipart/form-data");
		var schema = header.getSchema();
		checkNavigation(model, header, "schema", schema);
		checkNavigation(model, parameter, "schema", parameter.getSchema());
		checkNavigation(model, media, "schema", media.getSchema());
		checkNavigation(model, schema, "items", schema.getItemsSchema());
		checkNavigation(model, schema, "not", schema.getNotSchema());
		checkNavigation(model, schema, "additionalProperties", schema.getAdditionalPropertiesSchema());
	}

	private void checkNavigation(OpenApi3 model, Object parent, String path, Schema schema) {
		var overlay = Overlay.of(schema);
		assertSame(parent, overlay.getParent());
		assertEquals(path, overlay.getPathInParent());
		var found = Overlay.of(model).find(overlay.getPathFromRoot());
		assertSame(schema, found);
		assertTrue(Overlay.of(found).getPropertyNames().contains("type"));
		var type = Overlay.of((PropertiesOverlay<?>) found, "type", String.class);
		assertEquals(schema.getType(), type.get());
		assertSame(type.getOverlay(), Overlay.of(model).find(overlay.getPathFromRoot() + "/type"));
	}
}
