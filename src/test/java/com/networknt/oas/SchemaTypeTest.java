package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.*;

import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.OpenApi3;
import com.networknt.oas.model.Schema;
import com.networknt.openapi.OpenApiHelper;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SchemaTypeTest {
	private final OpenApi3Parser parser = new OpenApi3Parser();

	private OpenApi3 parse(String version, String type) throws Exception {
		return parser.parse("""
				openapi: %s
				info: {title: Test, version: 1.0.0}
				paths: {}
				components:
				  schemas:
				    T: {type: %s}
				""".formatted(version, type), null);
	}

	@Test
	void petstoreAllowsNullableTag() throws Exception {
		String spec = Files.readString(Path.of("src/test/resources/models/petstore.yaml"))
				.replace("openapi: 3.0.0", "openapi: 3.1.0")
				.replace("tag:\n          type: string", "tag:\n          type: [string, 'null']");
		var model = new OpenApiHelper(spec).openApi3;
		assertTrue(model.isValid(), () -> model.getValidationItems().toString());
		assertEquals("[\"string\",\"null\"]", Overlay.of(model).toJson()
				.at("/components/schemas/Pet/properties/tag/type").toString());
	}

	@Test
	void roundTripsUnionAndChecksFormatAgainstEveryMember() throws Exception {
		var model = parse("3.1.2", "[string, integer, 'null'], format: int64, default: 42");
		assertTrue(model.getValidationItems().isEmpty(), () -> model.getValidationItems().toString());
		var schema = model.getSchema("T");
		assertNull(schema.getType());
		assertEquals(List.of("string", "integer", "null"), schema.getTypes());
		var copy = parser.parse(Overlay.of(model).toJson().toString(), null);
		assertTrue(copy.isValid());
		assertEquals(schema.getTypes(), copy.getSchema("T").getTypes());
		assertFalse(parse("3.1.0", "[boolean, 'null'], format: int64").getValidationItems().isEmpty());
	}

	@Test
	void replacesScalarAndArrayWithoutLeavingStaleValues() throws Exception {
		var model = parse("3.1.0", "'null'");
		var schema = model.getSchema("T");
		assertTrue(model.isValid());
		assertEquals("null", schema.getType());
		assertEquals(List.of("null"), schema.getTypes());
		schema.setTypes(List.of("boolean"));
		model.validate();
		assertTrue(model.isValid());
		assertEquals("[\"boolean\"]", Overlay.of(schema).toJson().path("type").toString());
		schema.setTypes(List.of("string", "string"));
		model.validate();
		assertFalse(model.isValid());
		schema.setType("integer");
		model.validate();
		assertTrue(model.isValid());
		assertEquals(List.of("integer"), schema.getTypes());
		assertEquals("\"integer\"", Overlay.of(schema).toJson().path("type").toString());
		schema.setTypes(null);
		assertTrue(schema.getTypes().isEmpty());
		assertFalse(Overlay.of(schema).toJson().has("type"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"[]", "[integer, integer]", "[string, null]", "[string, 1]", "[true]",
			"[[string]]", "[unknown]", "null", "false", "{}", "unknown"})
	void rejectsInvalidDeclarations(String type) throws Exception {
		assertFalse(parse("3.1.0", type).isValid());
	}

	@Test
	void validatesExternalSchemaUsingRootVersion(@TempDir Path dir) throws Exception {
		var file = Files.writeString(dir.resolve("shared.yaml"), "Pet: {type: [integer, string]}");
		String spec = """
				openapi: 3.1.0
				info: {title: Test, version: 1.0.0}
				paths: {}
				components:
				  schemas:
				    Alias: {$ref: '%s#/Pet'}
				""".formatted(file.toUri());
		var model = parser.parse(spec, null);
		assertTrue(model.isValid());
		assertEquals(List.of("integer", "string"), model.getSchema("Alias").getTypes());
		assertFalse(parser.parse(spec.replace("3.1.0", "3.0.3"), null).isValid());
	}

	@Test
	void retainsOpenApi30Rules() throws Exception {
		var model = parse("3.0.3", "string, nullable: true");
		assertTrue(model.isValid());
		assertEquals("string", model.getSchema("T").getType());
		assertTrue(model.getSchema("T").isNullable());
		assertFalse(parse("3.0.3", "[string, 'null']").isValid());
		assertFalse(parse("3.0.3", "'null'").isValid());
		model.getSchema("T").setTypes(List.of("string"));
		model.validate();
		assertFalse(model.isValid());
	}

	@ParameterizedTest
	@CsvSource({
			"3.0.3, '#/missing'", "3.0.3, '#/components/schemas/S/type'",
			"3.1.0, '#/missing'", "3.1.0, '#/components/schemas/S/type'"
	})
	void rejectsReferenceAsType(String version, String ref) throws Exception {
		var model = parser.parse("""
				openapi: %s
				info: {title: Test, version: 1.0.0}
				paths: {}
				components:
				  schemas:
				    S: {type: string}
				    T: {type: {$ref: '%s'}}
				""".formatted(version, ref), URI.create("https://example.invalid/spec.yaml").toURL());
		assertFalse(model.isValid());
		assertEquals(1, model.getValidationItems().size());
		var error = model.getValidationItems().iterator().next();
		assertTrue(error.getMsg().contains("Incorrect JSON value type"), error::getMsg);
		assertEquals("/components/schemas/T/type", error.getPositionInfo().getPointer().toString());
	}

	@Test
	void navigatesTypeMembersBeforeAndAfterEdits() throws Exception {
		var model = parse("3.1.0", "[string, 'null']");
		var root = Overlay.of(model);
		String path = "/components/schemas/T/type";
		var member = root.find(path + "/0");
		assertNotNull(member);
		assertEquals("string", Overlay.get(member));
		assertEquals(path + "/0", Overlay.of(member).getPathFromRoot());
		assertEquals("null", Overlay.get(root.find(path + "/1")));
		assertEquals("[\"string\",\"null\"]", root.toJson().at(path).toString());
		assertNull(root.find(path + "/2"));
		assertNull(root.find(path + "/0/0"));
		assertNull(root.find(path + "/-1"));
		assertNull(root.find(path + "/01"));
		var schema = model.getSchema("T");
		schema.setType("boolean");
		assertEquals("boolean", Overlay.get(root.find(path)));
		assertNull(root.find(path + "/0"));
		schema.setTypes(List.of("number"));
		assertEquals("number", Overlay.get(root.find(path + "/0")));
		assertNull(root.find(path + "/1"));
		schema.setTypes(null);
		assertNull(root.find(path + "/0"));
	}

	@Test
	void cachedTypeMembersTrackEditsWithoutPointerRefresh() throws Exception {
		var model = parse("3.1.0", "[string, 'null']");
		var schema = model.getSchema("T");
		var type = Overlay.of(schema).find("/type");
		var first = Overlay.of(type).find("/0");
		var second = Overlay.of(type).find("/1");
		schema.setTypes(List.of("boolean"));
		assertEquals("boolean", Overlay.of(type, "0", Object.class).get());
		assertEquals("boolean", Overlay.get(first));
		assertNull(Overlay.get(second));
		assertFalse(Overlay.of(second).isPresent());
		schema.setType("integer");
		assertNull(Overlay.of(type, "0", Object.class).get());
		assertFalse(Overlay.of(first).isPresent());
		schema.setTypes(List.of("number", "string"));
		assertEquals("string", Overlay.get(second));
		schema.setTypes(null);
		assertNull(Overlay.get(first));
		assertNull(Overlay.get(second));
	}

	@Test
	void scalarOnlyImplementationsInheritTypeDefaults() {
		var scalar = new AtomicReference<>("string");
		Schema legacy = (Schema) Proxy.newProxyInstance(Schema.class.getClassLoader(), new Class<?>[]{Schema.class},
				(proxy, method, args) -> {
					if (method.isDefault()) {
						return InvocationHandler.invokeDefault(proxy, method, args);
					}
					return switch (method.getName()) {
						case "getType" -> scalar.get();
						case "setType" -> scalar.getAndSet((String) args[0]);
						default -> throw new AssertionError(method);
					};
				});
		assertEquals(List.of("string"), legacy.getTypes());
		assertThrows(UnsupportedOperationException.class, () -> legacy.setTypes(List.of("string", "null")));
		assertEquals("string", legacy.getType());
		legacy.setTypes(null);
		assertTrue(legacy.getTypes().isEmpty());
	}
}
