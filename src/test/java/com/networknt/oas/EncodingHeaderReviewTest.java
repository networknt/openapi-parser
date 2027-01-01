package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.EncodingProperty;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.model.impl.HeaderImpl;
import com.networknt.oas.model.impl.SchemaImpl;

class EncodingHeaderReviewTest {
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

	@ParameterizedTest
	@ValueSource(strings = {"null", "same", "different"})
	void copyingLocalAliasToExternalHeaderKeepsTarget(String bases, @TempDir Path dir) throws Exception {
		var external = Files.writeString(dir.resolve("shared.yaml"), "Check: {schema: {type: integer}}\n");
		var sourceBase = bases.equals("null") ? null : dir.resolve("source.yaml").toUri().toURL();
		var destBase = bases.equals("different") ? dir.resolve("dest.yaml").toUri().toURL() : sourceBase;
		var source = parser.parse(SPEC.formatted("{$ref: '#/components/headers/Alias'}")
				+ "  headers:\n    Alias: {$ref: '" + external.toUri().toURL() + "#/Check'}\n", sourceBase);
		var dest = parser.parse(SPEC.formatted("{schema: {type: string}}")
				+ "  headers:\n    Alias: {schema: {type: boolean}}\n", destBase);
		assertTrue(source.isValid());
		assertTrue(dest.isValid());
		var header = encoding(source).getHeaderObject("X-Check");
		assertEquals("integer", header.getSchema().getType());
		encoding(dest).setHeaderObject("X-Check", header);
		dest.validate();
		assertEquals(external.toUri().toURL() + "#/Check", Overlay.of(dest).toJson().at(POINTER + "/$ref").asText());
		var reparsed = parser.parse(Overlay.of(dest).toJson().toString(), destBase);
		for (var model : List.of(dest, reparsed)) {
			assertTrue(model.isValid(), () -> model.getValidationItems().toString());
			assertEquals("integer", encoding(model).getHeaderObject("X-Check").getSchema().getType());
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"{content: {application/json: {}}}", "{schema: {type: string}, examples: {a: {}}}"})
	void emptyObjectsSurviveJsonTextRoundTrip(String header) {
		var model = parser.parse(SPEC.formatted(header), null);
		assertTrue(model.isValid());
		var serialized = Overlay.of(model).toJson().toString();
		var reparsed = parser.parse(serialized, null);
		assertTrue(reparsed.isValid(), () -> serialized + " " + reparsed.getValidationItems());
		assertEquals(Overlay.of(model).getParsedJson().at(POINTER), Overlay.of(reparsed).getParsedJson().at(POINTER));
	}

	@ParameterizedTest
	@ValueSource(strings = {"ordinary", "first name", "a/b", "雪"})
	void retainNamedExamples(String name) {
		var model = parser.parse(SPEC.formatted("{schema: {type: string}, examples: {'" + name + "': {value: blue}}}"), null);
		assertTrue(model.isValid());
		assertTrue(encoding(model).getHeaderObject("X-Check").hasExample(name));
		assertEquals("blue", Overlay.of(model).toJson().at(POINTER).path("examples").path(name).path("value").asText());
	}

	@ParameterizedTest
	@ValueSource(strings = {"ordinary", "first name", "a/b", "雪"})
	void validateExampleReferences(String name) {
		var model = parser.parse(SPEC.formatted("{schema: {type: string}, examples: {'" + name + "': {$ref: '#/missing'}}}"), null);
		assertFalse(model.isValid());
		assertTrue(model.getValidationItems().stream().anyMatch(item -> item.getMsg().contains("#/missing")));
	}

	@ParameterizedTest
	@ValueSource(strings = {"first name", "a/b", "雪"})
	void nestedMediaTypeExamples(String name) {
		String media = "{content: {application/json: {schema: {type: string}, examples: {'" + name + "': %s}}}}";
		var model = parser.parse(SPEC.formatted(media.formatted("{value: blue}")), null);
		assertTrue(model.isValid());
		var json = Overlay.of(model).toJson();
		assertEquals("blue", json.at(POINTER + "/content/application~1json/examples").path(name).path("value").asText());
		assertTrue(parser.parse(json.toString(), null).isValid());
		var invalid = parser.parse(SPEC.formatted(media.formatted("{$ref: '#/missing'}")), null);
		assertFalse(invalid.isValid());
		assertTrue(invalid.getValidationItems().stream().anyMatch(item -> item.getMsg().contains("#/missing")));
	}

	@Test
	void insertsPreparedSchema() {
		var model = parser.parse(SPEC.formatted("{}"), null);
		var part = encoding(model);
		var header = HeaderImpl.create(part);
		var schema = SchemaImpl.create(header);
		schema.setType("integer");
		header.setSchema(schema);
		part.setHeaderObject("X-Check", header);
		model.validate();
		assertTrue(model.isValid());
		assertEquals("integer", part.getHeaderObject("X-Check").getSchema().getType());
		assertEquals("integer", Overlay.of(model).toJson().at(POINTER + "/schema/type").asText());
	}

	@ParameterizedTest
	@ValueSource(strings = {"{description: new}", "{schema: {type: string}}", "{schema: bad}", "{schema: {$ref: '#/missing'}}"})
	void replacesAndRemovesSchema(String initial) {
		var model = parser.parse(SPEC.formatted(initial), null);
		var header = encoding(model).getHeaderObject("X-Check");
		var replacement = SchemaImpl.create(header);
		replacement.setType("invalid");
		header.setSchema(replacement);
		model.validate();
		assertFalse(model.isValid());
		assertEquals("invalid", header.getSchema().getType());
		assertEquals("invalid", Overlay.of(model).toJson().at(POINTER + "/schema/type").asText());
		header.getSchema().setType("integer");
		model.validate();
		assertTrue(model.isValid());
		var reparsed = parser.parse(Overlay.of(model).toJson().toString(), null);
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getType());
		header.setSchema(null);
		model.validate();
		assertTrue(model.isValid());
		assertNull(header.getSchema());
		assertFalse(Overlay.of(model).toJson().at(POINTER).has("schema"));
	}

	@Test
	void componentHeaderEditsAndExplicitlyEmptySchemas() {
		var model = parser.parse(SPEC.formatted("{}") + """
				  headers:
				    H: {description: sample}
				  schemas:
				    T: {properties: {p: {}}, allOf: [{}]}
				""", null);
		var header = model.getHeader("H");
		header.getSchema().setType("invalid");
		model.validate();
		assertFalse(model.isValid());
		header.getSchema().setType("string");
		model.validate();
		assertTrue(model.isValid());
		var reparsed = parser.parse(Overlay.of(model).toJson().toString(), null);
		assertTrue(reparsed.isValid());
		assertEquals(Overlay.of(model).getParsedJson().at("/components/schemas"),
				Overlay.of(reparsed).getParsedJson().at("/components/schemas"));
	}

	@Test
	void removingReferencedSchemaDoesNotRestoreTheReference() {
		var model = parser.parse(SPEC.formatted("{schema: {$ref: '#/components/schemas/Count'}}")
				+ "  schemas:\n    Count: {type: integer}\n", null);
		var header = encoding(model).getHeaderObject("X-Check");
		header.setSchema(null);
		assertNull(header.getSchema());
		model.validate();
		assertTrue(model.isValid());
		assertFalse(Overlay.of(model).toJson().at(POINTER).has("schema"));
		assertEquals("integer", model.getSchema("Count").getType());
	}

	@Test
	void sharedAcyclicSchemasCanBeCopiedAndReparsed() {
		StringBuilder spec = new StringBuilder(SPEC.formatted("{schema: {$ref: '#/components/schemas/S4'}}"));
		spec.append("  schemas:\n    S0: {type: integer}\n");
		for (int i = 1; i <= 4; i++) {
			String child = "{$ref: '#/components/schemas/S" + (i - 1) + "'}";
			spec.append("    S%d: {properties: {left: %s, right: %s}}%n".formatted(i, child, child));
		}
		var source = parser.parse(spec.toString(), null);
		var dest = parser.parse(SPEC.formatted("{}"), null);
		encoding(dest).setHeaderObject("X-Check", encoding(source).getHeaderObject("X-Check"));
		var reparsed = parser.parse(Overlay.of(dest).toJson().toString(), null);
		assertTrue(reparsed.isValid());
		var schema = Overlay.of(reparsed).getParsedJson().at(POINTER + "/schema");
		for (int i = 0; i < 16; i++) {
			var leaf = schema;
			for (int bit = 0; bit < 4; bit++) {
				leaf = leaf.path("properties").path((i & (1 << bit)) == 0 ? "left" : "right");
			}
			assertEquals("integer", leaf.path("type").asText());
		}
	}
}
