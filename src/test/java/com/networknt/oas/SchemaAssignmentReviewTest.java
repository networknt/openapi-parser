package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.EncodingProperty;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.model.impl.SchemaImpl;

class SchemaAssignmentReviewTest {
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

	private OpenApi3 twoHeaders() {
		return parser.parse(SPEC.formatted("{schema: {type: string}}\n                X-Other: {schema: {type: integer}}"), null);
	}

	@Test
	void swapInlineSchemas() {
		var model = twoHeaders();
		var a = encoding(model).getHeaderObject("X-Check");
		var b = encoding(model).getHeaderObject("X-Other");
		var original = a.getSchema();
		a.setSchema(b.getSchema());
		b.setSchema(original);
		model.validate();
		assertTrue(model.isValid());
		assertEquals("integer", a.getSchema().getType());
		assertEquals("string", b.getSchema().getType());
		assertEquals("string", Overlay.of(original).toJson().path("type").asText());
		var wire = Overlay.of(model).toJson().toString();
		var reparsed = parser.parse(wire, null);
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getType());
		assertEquals("string", encoding(reparsed).getHeaderObject("X-Other").getSchema().getType());
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void changingSourceFieldDoesNotRewriteAssignedSchema(boolean remove) {
		var model = twoHeaders();
		var a = encoding(model).getHeaderObject("X-Check");
		var b = encoding(model).getHeaderObject("X-Other");
		a.setSchema(b.getSchema());
		var replacement = SchemaImpl.create(b);
		replacement.setType("boolean");
		b.setSchema(remove ? null : replacement);
		model.validate();
		assertTrue(model.isValid());
		assertEquals("integer", a.getSchema().getType());
		var wire = Overlay.of(model).toJson();
		assertEquals("integer", wire.at(POINTER + "/schema/type").asText());
		var reparsed = parser.parse(wire.toString(), null);
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getType());
	}

	@Test
	void assigningExternalSchemaWithinOneApiPreservesNestedRef(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("types.yaml"), "Wrapper: {type: object, properties: {x: {$ref: '#/Count'}}}\nCount: {type: integer}\n");
		var base = dir.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{schema: {type: string}}\n                X-Other: {schema: {$ref: './types.yaml#/Wrapper'}}"), base);
		assertTrue(model.isValid());
		var a = encoding(model).getHeaderObject("X-Check");
		a.setSchema(encoding(model).getHeaderObject("X-Other").getSchema());
		model.validate();
		assertTrue(model.isValid());
		assertEquals("integer", a.getSchema().getProperty("x").getType());
		var reparsed = parser.parse(Overlay.of(model).toJson().toString(), base);
		assertTrue(reparsed.isValid(), () -> reparsed.getValidationItems().toString());
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getProperty("x").getType());
	}

	@Test
	void assigningSchemaAcrossApisPreservesLocalRef() {
		var source = parser.parse(SPEC.formatted("{schema: {type: object, properties: {x: {$ref: '#/components/schemas/Count'}}}}")
				+ "  schemas:\n    Count: {type: integer}\n", null);
		var dest = parser.parse(SPEC.formatted("{schema: {type: string}}")
				+ "  schemas:\n    Count: {type: boolean}\n", null);
		var a = encoding(dest).getHeaderObject("X-Check");
		a.setSchema(encoding(source).getHeaderObject("X-Check").getSchema());
		dest.validate();
		assertTrue(dest.isValid());
		assertEquals("integer", a.getSchema().getProperty("x").getType());
		var reparsed = parser.parse(Overlay.of(dest).toJson().toString(), null);
		assertTrue(reparsed.isValid());
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getProperty("x").getType());
	}

	@ParameterizedTest
	@ValueSource(strings = {"bad", "true", "null", "[]"})
	void reportMalformedSchemaOnce(String invalid, @TempDir Path dir) throws Exception {
		var base = dir.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{schema: " + invalid + "}"), base);
		assertFalse(model.isValid());
		var item = model.getValidationItems().iterator().next();
		assertTrue(item.getMsg().contains("Incorrect JSON value type"));
		assertEquals(POINTER + "/schema", item.getPositionInfo().getPointer().toString());
		assertEquals(1, model.getValidationItems().size(), () -> model.getValidationItems().toString());
	}

	@Test
	void sharedMalformedExternalSchemaHasOneDiagnostic(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("types.yaml"), "Bad: false");
		String header = "{schema: {$ref: './types.yaml#/Bad'}}";
		var model = parser.parse(SPEC.formatted(header + "\n                X-Other: " + header),
				dir.resolve("api.yaml").toUri().toURL());
		assertFalse(model.isValid());
		assertEquals(1, model.getValidationItems().size());
		assertEquals("/Bad", model.getValidationItems().iterator().next().getPositionInfo().getPointer().toString());
	}

	@Test
	void swapsAcrossParameterAndMediaType() {
		var model = parser.parse(SPEC.formatted("{}") + """
				  parameters:
				    Count: {in: query, name: count, schema: {type: integer}}
				""", null);
		var parameter = model.getParameter("Count");
		var media = model.getRequestBody("Upload").getContentMediaType("multipart/form-data");
		var original = parameter.getSchema();
		parameter.setSchema(media.getSchema());
		media.setSchema(original);
		assertEquals("integer", Overlay.of(original).toJson().path("type").asText());
		var json = Overlay.of(model).toJson().toString();
		var copy = parser.parse(json, null);
		assertEquals("object", copy.getParameter("Count").getSchema().getType());
		assertEquals("integer", copy.getRequestBody("Upload").getContentMediaType("multipart/form-data").getSchema().getType());
	}

	@Test
	void assigningRecursiveExternalSchemaKeepsTheExternalTarget(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("types.yaml"), "Node: {type: object, properties: {next: {$ref: '#/Node'}}}");
		var base = dir.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{schema: {type: string}}\n                X-Other: {schema: {$ref: './types.yaml#/Node'}}"), base);
		var part = encoding(model);
		part.getHeaderObject("X-Check").setSchema(part.getHeaderObject("X-Other").getSchema());
		var wire = Overlay.of(model).toJson();
		assertTrue(wire.at(POINTER + "/schema").has("$ref"));
		var copy = parser.parse(wire.toString(), base);
		assertTrue(copy.isValid(), () -> copy.getValidationItems().toString());
		assertEquals("object", encoding(copy).getHeaderObject("X-Check").getSchema().getProperty("next").getType());
	}

	@Test
	void failedAssignmentLeavesOldSchemaIntact() {
		var source = parser.parse(SPEC.formatted("{schema: {properties: {x: {$ref: '#/missing'}}}}"), null);
		var dest = twoHeaders();
		var header = encoding(dest).getHeaderObject("X-Check");
		assertThrows(IllegalArgumentException.class, () ->
				header.setSchema(encoding(source).getHeaderObject("X-Check").getSchema()));
		assertEquals("string", header.getSchema().getType());
	}

	@Test
	void swapsNestedSchemaFields() {
		var model = parser.parse(SPEC.formatted("{schema: {items: {type: string}, not: {type: integer}}}"), null);
		var schema = encoding(model).getHeaderObject("X-Check").getSchema();
		var original = schema.getItemsSchema();
		schema.setItemsSchema(schema.getNotSchema());
		schema.setNotSchema(original);
		var copy = parser.parse(Overlay.of(model).toJson().toString(), null);
		var swapped = encoding(copy).getHeaderObject("X-Check").getSchema();
		assertEquals("integer", swapped.getItemsSchema().getType());
		assertEquals("string", swapped.getNotSchema().getType());
	}

	@Test
	void externalSchemaAliasIsRebasedAcrossApis(@TempDir Path dir) throws Exception {
		var other = Files.createDirectory(dir.resolve("other"));
		Files.writeString(dir.resolve("types.yaml"), "T: {type: integer}");
		Files.writeString(other.resolve("types.yaml"), "T: {type: boolean}");
		String spec = SPEC.formatted("{schema: {$ref: '#/components/schemas/Alias'}}")
				+ "  schemas:\n    Alias: {$ref: './types.yaml#/T'}\n";
		var source = parser.parse(spec, dir.resolve("source.yaml").toUri().toURL());
		var base = other.resolve("api.yaml").toUri().toURL();
		var dest = parser.parse(spec, base);
		var header = encoding(dest).getHeaderObject("X-Check");
		assertEquals("boolean", header.getSchema().getType());
		header.setSchema(encoding(source).getHeaderObject("X-Check").getSchema());
		dest.validate();
		assertTrue(dest.isValid());
		assertEquals("integer", header.getSchema().getType());
		var reparsed = parser.parse(Overlay.of(dest).toJson().toString(), base);
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getType());
	}
}
