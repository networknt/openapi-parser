package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.networknt.jsonoverlay.JsonLoader;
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
	void nestedReferenceUsesFinalDocument(boolean validate, @TempDir Path dir) throws Exception {
		Path alias = Files.writeString(dir.resolve("a.yaml"), """
				Alias: {$ref: 'b.yaml#/Pet'}
				Name: {type: integer, title: From A}
				""");
		Files.writeString(dir.resolve("b.yaml"), """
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
			var name = model.getSchema("Pet").getProperty("name");
			assertEquals("From B", name.getTitle());
			assertEquals("string", name.getType());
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
