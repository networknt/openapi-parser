package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.databind.JsonNode;
import com.networknt.jsonoverlay.JsonLoader;
import com.networknt.jsonoverlay.Overlay;
import com.networknt.oas.model.OpenApi3;

class NullResolutionBaseTest {
	private static final String SPEC = """
			openapi: 3.0.0
			info: {title: Test Title, version: 1.0.0}
			paths:
			  /test:
			    get:
			      operationId: testOps
			      responses:
			        '200': {description: Successful operation}
			""";

	private final OpenApi3Parser parser = new OpenApi3Parser();

	@Test
	void missingTreeReportsAnEmptyDocument() {
		var error = assertThrows(OpenApiParser.OpenApiParserException.class, () -> parser.parse((JsonNode) null, null));
		assertEquals("Spec document is empty", error.getMessage());
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void selfContainedDocument(boolean validate) throws Exception {
		for (OpenApi3 model : parseBoth(SPEC, validate)) {
			assertEquals("Test Title", model.getInfo().getTitle());
			assertEquals(Set.of("/test"), model.getPaths().keySet());
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void localReference(boolean validate) throws Exception {
		String spec = SPEC + """
				components:
				  schemas:
				    Pet: {type: object, title: Pet}
				    Alias: {$ref: '#/components/schemas/Pet'}
				""";
		for (OpenApi3 model : parseBoth(spec, validate)) {
			assertEquals("Pet", model.getSchema("Alias").getTitle());
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void distinguishesEncodedSpaceFromLiteralPercent(boolean validate) throws Exception {
		String spec = SPEC + """
				components:
				  schemas:
				    Pet:
				      type: object
				      properties:
				        'first name': {type: string, title: Space}
				        'first%20name': {type: integer, title: Percent}
				    Space: {$ref: '#/components/schemas/Pet/properties/first%20name'}
				    Percent: {$ref: '#/components/schemas/Pet/properties/first%2520name'}
				""";
		for (OpenApi3 model : parseBoth(spec, validate)) {
			assertEquals("Space", model.getSchema("Space").getTitle());
			assertEquals("Percent", model.getSchema("Percent").getTitle());
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void malformedUtf8CannotSelectTheReplacementCharacter(boolean validate) throws Exception {
		String spec = SPEC + """
				components:
				  schemas:
				    Pet:
				      type: object
				      properties:
				        '\uFFFD': {type: string, title: Replacement}
				    Valid: {$ref: '#/components/schemas/Pet/properties/%EF%BF%BD'}
				    Invalid: {$ref: '#/components/schemas/Pet/properties/%FF'}
				""";
		for (OpenApi3 model : parseBoth(spec, validate)) {
			assertEquals("Replacement", model.getSchema("Valid").getTitle());
			assertNull(model.getSchema("Invalid"));
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void nestedReferenceUsesFinalDocument(boolean validate, @TempDir Path dir) throws Exception {
		Path alias = Files.writeString(dir.resolve("a.yaml"), """
				Alias: {$ref: 'b.yaml#/Pet'}
				Name: {type: integer, title: From A}
				""");
		Path target = Files.writeString(dir.resolve("b.yaml"), """
				Alias: {type: boolean}
				Pet:
				  type: object
				  properties:
				    name: {$ref: '#/Name'}
				Name: {type: string, title: From B}
				""");
		String spec = SPEC + """
				components:
				  schemas:
				    Pet: {$ref: '%s#/Alias'}
				""".formatted(alias.toUri());
		for (OpenApi3 model : parseBoth(spec, validate)) {
			var pet = model.getSchema("Pet");
			var position = Overlay.of(pet).getPositionInfo().orElseThrow();
			assertEquals("/Pet", position.getPointer().toString());
			assertEquals(target.toUri().toURL().toString(), position.getDocumentUrl());
			var type = Overlay.of(pet, "type", String.class).getPositionInfo().orElseThrow();
			assertEquals("/Pet/type", type.getPointer().toString());
			assertEquals(position.getDocumentUrl(), type.getDocumentUrl());
			assertEquals(3, type.getLine());

			var name = pet.getProperty("name");
			assertEquals("From B", name.getTitle());
			assertEquals("string", name.getType());

			var serialized = Overlay.of(model).toJson();
			assertEquals(alias.toUri() + "#/Alias", serialized.at("/components/schemas/Pet/$ref").asText());
			var roundTrip = parser.parse(serialized, null, validate);
			assertEquals("From B", roundTrip.getSchema("Pet").getProperty("name").getTitle());
		}
	}

	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void circularDocument(boolean validate) throws Exception {
		URL url = getClass().getResource("/models/circular.yaml");
		String spec;
		try (var stream = url.openStream()) {
			spec = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
		var paths = parser.parse(spec, url, validate).getPaths().keySet();
		assertEquals(9, paths.size());
		for (OpenApi3 model : parseBoth(spec, validate)) {
			assertEquals(paths, model.getPaths().keySet());
		}
	}

	private OpenApi3[] parseBoth(String spec, boolean validate) throws Exception {
		var tree = new JsonLoader().loadString(null, spec);
		if (validate) {
			return new OpenApi3[] { parser.parse(spec, null), parser.parse(tree, null) };
		}
		return new OpenApi3[] { parser.parse(spec, null, false), parser.parse(tree, null, false) };
	}
}
