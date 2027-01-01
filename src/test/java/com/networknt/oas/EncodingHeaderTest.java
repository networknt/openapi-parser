package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.networknt.jsonoverlay.JsonLoader;
import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.EncodingProperty;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.model.impl.HeaderImpl;
import com.networknt.oas.validator.ValidationResults.Severity;

class EncodingHeaderTest {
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
	@ValueSource(booleans = {false, true})
	void reportsMissingReferences(boolean nested, @TempDir Path dir) throws Exception {
		String ref = "{$ref: '#/missing'}";
		String spec = SPEC.formatted(nested ? "{schema: " + ref + "}" : ref);
		var base = dir.resolve("api.yaml").toUri().toURL();
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, null), parser.parse(tree, null))) {
			assertFalse(model.isValid());
			assertEquals(1, model.getValidationItems().size());
		}
		var model = parser.parse(spec, base);
		var errors = model.getValidationItems().stream().filter(i -> i.getSeverity() == Severity.ERROR).toList();
		assertEquals(1, errors.size(), errors::toString);
		var error = errors.getFirst();
		assertTrue(error.getMsg().contains("#/missing"), error::getMsg);
		assertEquals(base.toString(), error.getPositionInfo().getDocumentUrl());
		assertEquals(POINTER + (nested ? "/schema" : ""), error.getPositionInfo().getPointer().toString());
		assertEquals(16, error.getPositionInfo().getLine());
	}

	@Test
	void preservesInlineHeader() {
		var model = parser.parse(SPEC.formatted("{schema: {type: string}}"), null);
		assertTrue(model.isValid());
		assertEquals("string", Overlay.of(model).toJson().at(POINTER + "/schema/type").asText());
	}

	@Test
	void validatesSharedExternalHeaderOnce(@TempDir Path dir) throws Exception {
		var file = Files.writeString(dir.resolve("common.yaml"), "Check:\n  schema: {$ref: '#/missing'}\n");
		String ref = "{$ref: './common.yaml#/Check'}";
		String spec = SPEC.formatted(ref + "\n                X-Other: " + ref);
		var base = dir.resolve("api.yaml").toUri().toURL();
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, base), parser.parse(tree, base))) {
			assertFalse(model.isValid());
			var items = model.getValidationItems();
			assertEquals(1, items.size(), items::toString);
			var position = items.iterator().next().getPositionInfo();
			assertEquals(file.toUri().toURL().toString(), position.getDocumentUrl());
			assertEquals("/Check/schema", position.getPointer().toString());
			assertEquals(2, position.getLine());
			assertEquals("./common.yaml#/Check", Overlay.of(model).toJson().at(POINTER + "/$ref").asText());
		}
	}

	@Test
	void resolvesHeaderAndSchemaAndKeepsBothReferences() throws Exception {
		String spec = SPEC.formatted("{$ref: '#/components/headers/Check'}") + """
				  headers:
				    Check:
				      schema: {$ref: '#/components/schemas/Flag'}
				  schemas:
				    Flag: {type: boolean}
				""";
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, null), parser.parse(tree, null))) {
			assertTrue(model.isValid());
			var part = encoding(model);
			assertTrue(part.hasHeaders());
			assertTrue(part.hasHeader("X-Check"));
			assertSame(model.getHeader("Check"), part.getHeaderObject("X-Check"));
			assertEquals("boolean", part.getHeaderObjects().get("X-Check").getSchema().getType());
			var json = Overlay.of(model).toJson();
			assertEquals(tree.at(POINTER), json.at(POINTER));
			assertEquals(tree.at("/components/headers/Check"), json.at("/components/headers/Check"));
			assertTrue(parser.parse(json, null).isValid());
		}
	}

	@Test
	void copyingAComponentDoesNotMoveOrChangeIt() {
		String spec = SPEC.formatted("{description: original}") + """
				  headers:
				    Check: {description: shared}
				""";
		var model = parser.parse(spec, null);
		var part = encoding(model);
		part.setHeaderObject("X-Check", model.getHeader("Check"));
		part.getHeaderObject("X-Check").setDescription("local");
		assertEquals("shared", model.getHeader("Check").getDescription());
		assertEquals("/components/headers/Check", Overlay.of(model.getHeader("Check")).getPathFromRoot());
		assertEquals("local", Overlay.of(model).toJson().at(POINTER + "/description").asText());
	}

	@Test
	void validatesAfterReplacingAnUnresolvedHeader() {
		var model = parser.parse(SPEC.formatted("{$ref: '#/missing'}"), null, false);
		var part = encoding(model);
		assertNull(part.getHeaderObject("X-Check"));
		var header = HeaderImpl.create(part);
		header.setDescription("ok");
		part.setHeaderObject("X-Check", header);
		model.validate();
		assertTrue(model.isValid());
		part.getHeaderObject("X-Check").setDescription("updated");
		assertEquals("updated", Overlay.of(model).toJson().at(POINTER + "/description").asText());
		part.removeHeader("X-Check");
		assertFalse(part.hasHeader("X-Check"));
	}

	@Test
	@SuppressWarnings("deprecation")
	void retainsLegacyStringsWithoutExposingObjectsAsStrings() {
		var model = parser.parse(SPEC.formatted("legacy"), null);
		assertFalse(model.isValid());
		assertEquals(1, model.getValidationItems().size());
		var part = encoding(model);
		assertEquals("legacy", part.getHeader("X-Check"));
		assertEquals("legacy", Overlay.of(model).toJson().at(POINTER).asText());
		part.setHeaders(Map.of("X-A", "one"));
		part.setHeader("X-B", "two");
		assertEquals(Map.of("X-A", "one", "X-B", "two"), part.getHeaders(false));
		assertEquals("two", Overlay.of(part).toJson().at("/headers/X-B").asText());
		var typed = encoding(parser.parse(SPEC.formatted("{schema: {type: string}}"), null));
		assertNull(typed.getHeaders().get("X-Check"));
		assertNull(typed.getHeader("X-Check"));
	}

	@Test
	void resolvesExternalHeaderAgainstItsOwnDocument(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("common.yaml"), """
				Check:
				  schema: {$ref: '#/Count'}
				Count: {type: integer}
				""");
		var base = dir.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{$ref: './common.yaml#/Check'}"), base);
		assertTrue(model.isValid());
		var part = encoding(model);
		assertEquals("integer", part.getHeaderObject("X-Check").getSchema().getType());
		assertEquals("./common.yaml#/Check", Overlay.of(model).toJson().at(POINTER + "/$ref").asText());
	}

	@Test
	void rejectsExternalScalarInsteadOfHeader(@TempDir Path dir) throws Exception {
		var file = Files.writeString(dir.resolve("common.yaml"), "Check: invalid\n");
		var base = dir.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{$ref: './common.yaml#/Check'}"), base);
		assertFalse(model.isValid());
		var position = model.getValidationItems().iterator().next().getPositionInfo();
		assertEquals(file.toUri().toURL().toString(), position.getDocumentUrl());
		assertEquals("/Check", position.getPointer().toString());
	}

	@Test
	void copyingExternalHeaderPreservesItsReferenceBase(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("common.yaml"), """
				Check:
				  schema: {$ref: '#/Count'}
				Count: {type: integer}
				""");
		var base = dir.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{$ref: './common.yaml#/Check'}"), base);
		var part = encoding(model);
		part.setHeaderObject("X-Copy", part.getHeaderObject("X-Check"));
		model.validate();
		assertTrue(model.isValid(), () -> model.getValidationItems().toString());
		assertEquals("integer", part.getHeaderObject("X-Copy").getSchema().getType());
		var json = Overlay.of(model).toJson();
		assertEquals("./common.yaml#/Check", json.at(POINTER.replace("X-Check", "X-Copy") + "/$ref").asText());
		var reparsed = parser.parse(json, base);
		assertTrue(reparsed.isValid());
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Copy").getSchema().getType());
	}

	@Test
	void headerMapIsAReadOnlyView() {
		var model = parser.parse(SPEC.formatted("{description: original}"), null);
		var part = encoding(model);
		var headers = part.getHeaderObjects();
		assertThrows(UnsupportedOperationException.class, () -> headers.put("X-New", HeaderImpl.create(part)));
		assertThrows(UnsupportedOperationException.class, () -> headers.remove("X-Check"));
		assertThrows(UnsupportedOperationException.class, () -> headers.entrySet().iterator().next().setValue(null));
		model.validate();
		assertTrue(model.isValid());
		assertEquals("original", Overlay.of(model).toJson().at(POINTER + "/description").asText());
		part.removeHeader("X-Check");
		assertTrue(headers.isEmpty());
		assertTrue(Overlay.of(model).toJson().at(POINTER).isMissingNode());
	}

	@Test
	void validatesNewHeaderSchemaBeforeAndAfterRoundTrip() {
		var model = parser.parse(SPEC.formatted("{description: original}"), null);
		var part = encoding(model);
		var header = HeaderImpl.create(part);
		header.getSchema().setType("invalid");
		part.setHeaderObject("X-Check", header);
		model.validate();
		assertFalse(model.isValid());
		var json = Overlay.of(model).toJson();
		assertEquals("invalid", json.at(POINTER + "/schema/type").asText());
		assertFalse(parser.parse(json, null).isValid());
		part.getHeaderObject("X-Check").getSchema().setType("string");
		model.validate();
		assertTrue(model.isValid());
	}

	@ParameterizedTest
	@ValueSource(strings = {"{schema: {}}", "{description: optional, schema: {}}", "{}",
			"{schema: {type: array, items: {}}}", "{schema: {properties: {p: {}}}}", "{schema: {allOf: [{}]}}",
			"{content: {application/json: {schema: {}}}}"})
	void preservesEmptyHeaderObjects(String input) throws Exception {
		var tree = new JsonLoader().loadString(null, SPEC.formatted(input));
		var model = parser.parse(tree, null);
		assertTrue(model.isValid());
		var json = Overlay.of(model).toJson();
		assertEquals(tree.at(POINTER), json.at(POINTER));
		assertTrue(parser.parse(json, null).isValid());
	}

	@Test
	void copyingBetweenDocumentsRebasesTheAlias(@TempDir Path dir) throws Exception {
		var other = Files.createDirectory(dir.resolve("other"));
		var file = Files.writeString(dir.resolve("common.yaml"), """
				Check:
				  schema: {$ref: '#/Count'}
				Count: {type: integer}
				""");
		Files.writeString(other.resolve("common.yaml"), "Check: {schema: {type: string}}");
		var sourceBase = dir.resolve("api.yaml").toUri().toURL();
		var source = parser.parse(SPEC.formatted("{$ref: './common.yaml#/Check'}"), sourceBase);
		var base = other.resolve("api.yaml").toUri().toURL();
		var model = parser.parse(SPEC.formatted("{description: original}"), base);
		var part = encoding(model);
		part.setHeaderObject("X-Check", encoding(source).getHeaderObject("X-Check"));
		var copy = part.getHeaderObject("X-Check");
		assertEquals("integer", copy.getSchema().getType());
		copy.getSchema().setType("invalid");
		model.validate();
		assertFalse(model.isValid());
		assertEquals("integer", encoding(source).getHeaderObject("X-Check").getSchema().getType());
		var json = Overlay.of(model).toJson();
		assertEquals(file.toUri().toURL() + "#/Check", json.at(POINTER + "/$ref").asText());
		assertEquals("integer", encoding(parser.parse(json, base)).getHeaderObject("X-Check").getSchema().getType());
	}

	@Test
	void copiesAHeaderEmbeddedInAnExternalResponse(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("common.yaml"), """
				Result:
				  description: OK
				  headers:
				    Check: {schema: {$ref: '#/Count'}}
				Count: {type: integer}
				""");
		var base = dir.resolve("api.yaml").toUri().toURL();
		String spec = SPEC.formatted("{description: original}") + """
				  responses:
				    Result: {$ref: './common.yaml#/Result'}
				Count: {type: string}
				""";
		var model = parser.parse(spec, base);
		var part = encoding(model);
		part.setHeaderObject("X-Check", model.getResponse("Result").getHeader("Check"));
		assertEquals("integer", part.getHeaderObject("X-Check").getSchema().getType());
		var reparsed = parser.parse(Overlay.of(model).toJson(), base);
		assertTrue(reparsed.isValid());
		assertEquals("integer", encoding(reparsed).getHeaderObject("X-Check").getSchema().getType());
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void copiesInlineLocalReferencesWithoutRebinding(boolean withBase, @TempDir Path dir) throws Exception {
		var sourceBase = withBase ? dir.resolve("source.yaml").toUri().toURL() : null;
		var destBase = withBase ? dir.resolve("dest.yaml").toUri().toURL() : null;
		String schemas = "  schemas:\n    Count: {type: %s}\n";
		String ref = "{$ref: '#/components/schemas/Count'}";
		var source = parser.parse(SPEC.formatted("{schema: " + ref + "}") + schemas.formatted("integer"), sourceBase);
		var dest = parser.parse(SPEC.formatted("{}") + schemas.formatted("string"), destBase);
		encoding(dest).setHeaderObject("X-Copy", encoding(source).getHeaderObject("X-Check"));
		dest.validate();
		for (var model : List.of(dest, parser.parse(Overlay.of(dest).toJson(), destBase))) {
			assertTrue(model.isValid());
			assertEquals("integer", encoding(model).getHeaderObject("X-Copy").getSchema().getType());
			assertEquals("string", model.getSchema("Count").getType());
		}
		assertEquals("#/components/schemas/Count", Overlay.of(source).toJson().at(POINTER + "/schema/$ref").asText());
	}

	@Test
	void rebasesRelativeSchemaInInlineHeader(@TempDir Path dir) throws Exception {
		var other = Files.createDirectory(dir.resolve("other"));
		Files.writeString(dir.resolve("types.yaml"), "Count: {type: integer}");
		Files.writeString(other.resolve("types.yaml"), "Count: {type: boolean}");
		var base = other.resolve("api.yaml").toUri().toURL();
		var source = parser.parse(SPEC.formatted("{schema: {$ref: './types.yaml#/Count'}}"),
				dir.resolve("api.yaml").toUri().toURL());
		var dest = parser.parse(SPEC.formatted("{}"), base);
		encoding(dest).setHeaderObject("X-Copy", encoding(source).getHeaderObject("X-Check"));
		dest.validate();
		for (var model : List.of(dest, parser.parse(Overlay.of(dest).toJson(), base))) {
			assertTrue(model.isValid());
			assertEquals("integer", encoding(model).getHeaderObject("X-Copy").getSchema().getType());
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	void validatesSchemaAddedAfterAttachment(boolean newHeader) {
		var model = parser.parse(SPEC.formatted("{description: parsed}"), null);
		var part = encoding(model);
		if (newHeader) {
			var header = HeaderImpl.create(part);
			header.setDescription("new");
			part.setHeaderObject("X-Check", header);
		}
		var schema = part.getHeaderObject("X-Check").getSchema();
		assertFalse(Overlay.of(model).toJson().at(POINTER).has("schema"));
		schema.setType("invalid");
		model.validate();
		assertFalse(model.isValid());
		assertEquals(1, model.getValidationItems().size());
		assertFalse(parser.parse(Overlay.of(model).toJson(), null).isValid());
		schema.setType("string");
		model.validate();
		assertTrue(model.isValid());
	}

	@ParameterizedTest
	@ValueSource(strings = {"Bad", "Missing"})
	void distinguishesSharedInvalidTargetsFromMissingSites(String key, @TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("common.yaml"), "Bad: broken");
		String ref = "{$ref: './common.yaml#/" + key + "'}";
		String spec = SPEC.formatted(ref + "\n                X-Other: " + ref);
		var model = parser.parse(spec, dir.resolve("api.yaml").toUri().toURL());
		assertFalse(model.isValid());
		assertEquals(key.equals("Bad") ? 1 : 2, model.getValidationItems().size());
	}

	@ParameterizedTest
	@ValueSource(strings = {"Missing", "Recursive"})
	void rejectsUnsafeLocalCopiesBeforeChangingTheDestination(String key) {
		var source = parser.parse(SPEC.formatted("{schema: {$ref: '#/components/schemas/" + key + "'}}") + """
				  schemas:
				    Recursive:
				      properties:
				        again: {$ref: '#/components/schemas/Recursive'}
				""", null);
		var dest = parser.parse(SPEC.formatted("{description: keep}"), null);
		var part = encoding(dest);
		var original = part.getHeaderObject("X-Check");
		assertThrows(IllegalArgumentException.class,
				() -> part.setHeaderObject("X-Check", encoding(source).getHeaderObject("X-Check")));
		assertSame(original, part.getHeaderObject("X-Check"));
		assertEquals("keep", Overlay.of(dest).toJson().at(POINTER + "/description").asText());
	}

	@Test
	void copiesReferencesInMapsAndListsAndPreservesExampleData() {
		String spec = SPEC.formatted("{schema: {$ref: '#/components/schemas/Wrapper'}}") + """
				  schemas:
				    Wrapper:
				      properties:
				        count:
				          allOf:
				            - {$ref: '#/components/schemas/Count'}
				      example: {data: {$ref: '#/literal'}}
				    Count: {type: integer}
				""";
		var source = parser.parse(spec, null);
		var dest = parser.parse(SPEC.formatted("{}"), null);
		encoding(dest).setHeaderObject("X-Check", encoding(source).getHeaderObject("X-Check"));
		var json = Overlay.of(dest).toJson();
		assertEquals("integer", json.at(POINTER + "/schema/properties/count/allOf/0/type").asText());
		assertEquals("#/literal", json.at(POINTER + "/schema/example/data/$ref").asText());
		assertTrue(parser.parse(json, null).isValid());
	}
}
