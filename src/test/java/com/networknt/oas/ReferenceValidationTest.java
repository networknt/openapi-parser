package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.jsonoverlay.JsonLoader;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.validator.ValidationResults.Severity;
import com.networknt.oas.validator.ValidationResults.ValidationItem;

class ReferenceValidationTest {
	private static final String SPEC = """
			openapi: 3.0.0
			info: {title: Test, version: 1.0.0}
			paths: {}
			components:
			  schemas:
			""";
	private final OpenApi3Parser parser = new OpenApi3Parser();

	private static List<ValidationItem> errors(OpenApi3 model) {
		return model.getValidationItems().stream().filter(item -> item.getSeverity() == Severity.ERROR).toList();
	}

	@ParameterizedTest
	@CsvSource({
			"./other.yaml#/Thing,base URL",
			"'#/components/schemas/Missing',not present",
			"'#bad',Invalid JSON pointer",
			"'#/components/schemas/Alias',reference cycle",
			"'#/bad%2',Malformed escape",
			"'#/%FF',UTF-8"
	})
	void reportsResolutionFailure(String ref, String reason) throws Exception {
		String spec = SPEC + "    Alias: {$ref: '" + ref + "'}\n";
		var tree = new JsonLoader().loadString(null, spec);
		for (OpenApi3 model : List.of(parser.parse(spec, null), parser.parse(tree, null))) {
			assertFalse(model.isValid(), ref);
			assertNull(model.getSchema("Alias"));
			var errors = errors(model);
			assertEquals(1, errors.size(), errors::toString);
			String message = errors.getFirst().getMsg();
			assertTrue(message.contains(ref), message);
			assertTrue(message.contains(reason), message);
		}
	}

	@Test
	void missingBaseDoesNotLoadAnExternalDocument() throws Exception {
		var loader = new JsonLoader() {
			@Override
			public JsonNode load(URL url) {
				throw new AssertionError("Unexpected document load: " + url);
			}
		};
		var tree = loader.loadString(null, SPEC + "    Alias: {$ref: './other.yaml#/Thing'}\n");
		var model = (OpenApi3) parser.parse(tree, null, true, loader);
		assertTrue(errors(model).getFirst().getMsg().contains("base URL"));
	}

	@Test
	void reportsTheReferenceSiteWithItsSourcePosition() throws Exception {
		var url = URI.create("https://example.invalid/spec.yaml").toURL();
		var model = parser.parse(SPEC + "    Alias: {$ref: '#/missing'}\n", url);
		var position = errors(model).getFirst().getPositionInfo();
		assertEquals(url.toString(), position.getDocumentUrl());
		assertEquals("/components/schemas/Alias", position.getPointer().toString());
		assertEquals(6, position.getLine());
	}

	@ParameterizedTest
	@ValueSource(strings = {"properties: {child: {$ref: '#/missing'}}", "allOf: [{$ref: '#/missing'}]",
			"items: {$ref: '#/missing'}", "additionalProperties: {$ref: '#/missing'}"})
	void checksNestedSchemas(String field) {
		var model = parser.parse(SPEC + "    Parent:\n      " + field + "\n", null);
		assertFalse(model.isValid());
		assertEquals(1, errors(model).size());
		assertTrue(errors(model).getFirst().getMsg().contains("#/missing"));
	}

	@Test
	void reportsMissingMediaTypeSchemaWithoutDereferencingIt() {
		var model = parser.parse(SPEC + """
				    {}
				  responses:
				    Response:
				      description: OK
				      content:
				        application/json:
				          schema: {$ref: '#/missing'}
				""", null);
		assertEquals(1, errors(model).size());
		assertTrue(errors(model).getFirst().getMsg().contains("#/missing"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"responses", "requestBodies", "parameters", "headers"})
	void checksSchemaInsideSharedExternalComponent(String component, @TempDir Path dir) throws Exception {
		boolean hasContent = component.equals("responses") || component.equals("requestBodies");
		String fields = switch (component) {
			case "parameters" -> "name: id, in: query, schema: {$ref: '#/Missing'}";
			case "headers" -> "schema: {$ref: '#/Missing'}";
			default -> "description: OK, content: {application/json: {schema: {$ref: '#/Missing'}}}";
		};
		var shared = Files.writeString(dir.resolve("shared.yaml"), "Thing: {" + fields + "}\n");
		var base = dir.resolve("api.yaml").toUri().toURL();
		String spec = SPEC + """
				    {}
				  %s:
				    A: {$ref: './shared.yaml#/Thing'}
				    B: {$ref: './shared.yaml#/Thing'}
				""".formatted(component);
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, base), parser.parse(tree, base))) {
			assertFalse(model.isValid(), component);
			var errors = errors(model);
			assertEquals(1, errors.size(), errors::toString);
			var error = errors.getFirst();
			assertTrue(error.getMsg().contains("#/Missing"), error::getMsg);
			var position = error.getPositionInfo();
			assertEquals(shared.toUri().toURL().toString(), position.getDocumentUrl());
			assertEquals(hasContent ? "/Thing/content/application~1json/schema" : "/Thing/schema",
					position.getPointer().toString());
		}
	}

	@Test
	void externalObjectsCanUseRootOperationsAndSecuritySchemes(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("shared.yaml"), """
				Path:
				  get:
				    operationId: getPet
				    security:
				      - token: []
				    responses:
				      '200': {$ref: '#/Response'}
				Response:
				  description: OK
				  links:
				    self: {operationId: getPet}
				""");
		var model = parser.parse("""
				openapi: 3.0.0
				info: {title: Test, version: 1.0.0}
				paths:
				  /pet: {$ref: './shared.yaml#/Path'}
				components:
				  securitySchemes:
				    token: {type: apiKey, in: header, name: X-Token}
				""", dir.resolve("api.yaml").toUri().toURL());
		assertTrue(model.isValid(), () -> errors(model).toString());
	}

	@Test
	void externalLinkValidationToleratesUnresolvedPathsAndParameters(@TempDir Path dir) throws Exception {
		Files.writeString(dir.resolve("shared.yaml"), """
				Link:
				  operationId: getPet
				  parameters: {id: 1}
				""");
		var model = parser.parse("""
				openapi: 3.0.0
				info: {title: Test, version: 1.0.0}
				paths:
				  /missing: {$ref: '#/MissingPath'}
				  /pet:
				    get:
				      operationId: getPet
				      parameters: [{$ref: '#/MissingParameter'}]
				      responses:
				        '200': {description: OK}
				components:
				  links:
				    self: {$ref: './shared.yaml#/Link'}
				""", dir.resolve("api.yaml").toUri().toURL());
		var errors = errors(model);
		assertTrue(errors.stream().anyMatch(e -> e.getMsg().contains("#/MissingPath")), errors::toString);
		assertTrue(errors.stream().anyMatch(e -> e.getMsg().contains("#/MissingParameter")), errors::toString);
		assertTrue(errors.stream().anyMatch(e -> e.getMsg().contains("Link parameter")), errors::toString);
	}

	@ParameterizedTest
	@CsvSource({"maxLength, non-negative", "multipleOf, positive"})
	void describesNumericConstraint(String field, String constraint) {
		var model = parser.parse(SPEC + "    Pet: {" + field + ": -1}\n", null);
		assertEquals("Value -1 must be " + constraint, errors(model).getFirst().getMsg());
	}

	@Test
	void reportsOneErrorAtTheSharedExternalSchema(@TempDir Path dir) throws Exception {
		var file = Files.writeString(dir.resolve("shared.yaml"), """
				Pet:
				  type: object
				  properties:
				    name: {$ref: '#/Missing'}
				""");
		var model = parser.parse(SPEC + """
				    A: {$ref: '%1$s#/Pet'}
				    B: {$ref: '%1$s#/Pet'}
				""".formatted(file.toUri()), null);
		assertEquals(1, errors(model).size());
		var error = errors(model).getFirst();
		assertTrue(error.getMsg().contains("#/Missing"));
		assertEquals(file.toUri().toURL().toString(), error.getPositionInfo().getDocumentUrl());
		assertEquals("/Pet/properties/name", error.getPositionInfo().getPointer().toString());
	}

	@ParameterizedTest
	@ValueSource(strings = {"type: 123", "format: 42", "pattern: 42", "maxLength: 'ten'"})
	void rejectedScalarInExternalSchema(String field, @TempDir Path dir) throws Exception {
		var file = Files.writeString(dir.resolve("shared.yaml"), "Pet: {" + field + "}\n");
		var model = parser.parse(SPEC + "    Alias: {$ref: '" + file.toUri() + "#/Pet'}\n", null);
		assertTypeError(model, "/Pet/" + field.split(":")[0]);
	}

	@ParameterizedTest
	@ValueSource(strings = {"type: 123", "format: 42", "pattern: 42", "maxLength: 'ten'"})
	void rejectedScalarInAdditionalProperties(String field) throws Exception {
		var url = URI.create("https://example.invalid/spec.yaml").toURL();
		var model = parser.parse(SPEC + "    Parent:\n      additionalProperties: {" + field + "}\n", url);
		assertTypeError(model, "/components/schemas/Parent/additionalProperties/" + field.split(":")[0]);
	}

	private static void assertTypeError(OpenApi3 model, String pointer) {
		assertFalse(model.isValid());
		var errors = errors(model);
		assertEquals(1, errors.size(), errors::toString);
		var error = errors.getFirst();
		assertTrue(error.getMsg().contains("Incorrect JSON value type"), error::getMsg);
		assertEquals(pointer, error.getPositionInfo().getPointer().toString());
	}

	@Test
	void acceptsRecursiveSchemaWithConcreteTarget() {
		var model = parser.parse(SPEC + """
				    Node:
				      type: object
				      additionalProperties: false
				      properties:
				        next: {$ref: '#/components/schemas/Node'}
				""", null);
		assertTrue(model.isValid(), () -> errors(model).toString());
		assertSame(model.getSchema("Node"), model.getSchema("Node").getProperty("next"));
	}

	@Test
	void validationCanBeDeferredUntilAfterEditing() throws Exception {
		String spec = SPEC + "    Alias: {$ref: './other.yaml#/Thing'}\n";
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, null, false), parser.parse(tree, null, false))) {
			assertNull(model.getSchema("Alias"));
			// isValid() runs validation lazily if parsing did not already cache the result.
			model.removeSchema("Alias");
			assertTrue(model.isValid(), () -> errors(model).toString());
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = {false, true})
	void reportsMissingParameterNameOnce(boolean external, @TempDir Path dir) throws Exception {
		String parameter = "{in: query, schema: {type: string}}";
		Files.writeString(dir.resolve("common.yaml"), "Param: " + parameter);
		String spec = """
				openapi: 3.0.0
				info: {title: Test, version: 1.0.0}
				paths: {}
				components:
				  parameters:
				    Param: %s
				""".formatted(external ? "{$ref: './common.yaml#/Param'}" : parameter);
		var model = parser.parse(spec, dir.resolve("api.yaml").toUri().toURL());
		assertEquals(List.of("Required field 'name' is missing"),
				errors(model).stream().map(ValidationItem::getMsg).toList());
	}
}
