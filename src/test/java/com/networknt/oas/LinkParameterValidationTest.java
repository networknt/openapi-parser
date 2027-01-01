package com.networknt.oas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.networknt.jsonoverlay.JsonLoader;
import com.networknt.oas.validator.ValidationResults.Severity;

class LinkParameterValidationTest {
	@ParameterizedTest
	@CsvSource(textBlock = """
			# path in, operation in, operation name, link key, expected link diagnostic
			,    path,   id,        id,            NONE
			path, ,      ,          id,            NONE
			path, path,  id,        id,            NONE
			path, query, id,        path.id,       NONE
			path, query, id,        query.id,      NONE
			path, query, id,        id,            WARNING
			path, query, id,        unknown,       ERROR
			path, query, id,        header.id,     ERROR
			path, header,id,        header.id,     NONE
			path, cookie,id,        cookie.id,     NONE
			path, query, user.id,   user.id,       NONE
			path, query, path.id,   query.path.id, NONE
			path, query, path.id,   path.id,       NONE
			""")
	void validatesExternalLinkParameters(String inherited, String local, String name, String key,
			Severity expected, @TempDir Path dir) throws Exception {
		String spec = """
				openapi: 3.0.0
				info: {title: Test, version: 1.0.0}
				paths:
				  /pets/{id}:
				    parameters: %s
				    get:
				      operationId: getPet
				      parameters: %s
				      responses:
				        '200': {description: OK}
				components:
				  links:
				    PetLink: {$ref: './link.yaml#/Link'}
				""".formatted(parameters(inherited, "id"), parameters(local, name));
		var link = Files.writeString(dir.resolve("link.yaml"), """
				Link:
				  operationId: getPet
				  parameters:
				    %s: dog
				""".formatted(key));
		var base = dir.resolve("api.yaml").toUri().toURL();
		var parser = new OpenApi3Parser();
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, base), parser.parse(tree, base))) {
			var items = model.getValidationItems();
			assertEquals(expected != Severity.ERROR, model.isValid(), items::toString);
			var diagnostics = items.stream().filter(item -> item.getMsg().contains("Link parameter")).toList();
			assertEquals(expected == Severity.NONE ? 0 : 1, diagnostics.size(), items::toString);
			if (expected != Severity.NONE) {
				var diagnostic = diagnostics.getFirst();
				assertEquals(expected, diagnostic.getSeverity());
				assertTrue(diagnostic.getMsg().contains(key), diagnostic::getMsg);
				assertTrue(diagnostic.getMsg().contains("getPet"), diagnostic::getMsg);
				assertEquals(link.toUri().toURL().toString(), diagnostic.getPositionInfo().getDocumentUrl());
				assertEquals("/Link/parameters/" + key, diagnostic.getPositionInfo().getPointer().toString());
			}
		}
	}

	private static String parameters(String location, String name) {
		return location == null ? "[]" : "[{name: %s, in: %s, required: true, schema: {type: string}}]".formatted(name, location);
	}

	@ParameterizedTest
	@CsvSource({"subscribe,true", "onChange,true", "nested,true", "doesNotExist,false"})
	void resolvesExternalLinksThroughCallbacks(String operationId, boolean valid, @TempDir Path dir) throws Exception {
		String spec = """
				openapi: 3.0.0
				info: {title: Test, version: 1.0.0}
				paths:
				  /register:
				    post:
				      operationId: subscribe
				      responses:
				        '200':
				          description: OK
				          links:
				            Notify: {$ref: './common.yaml#/Link'}
				      callbacks:
				        changed:
				          '{$request.query.callbackUrl}':
				            post:
				              operationId: onChange
				              responses:
				                '204': {description: Received}
				              callbacks:
				                first: {$ref: '#/components/callbacks/Shared'}
				                second: {$ref: '#/components/callbacks/Shared'}
				components:
				  callbacks:
				    Shared:
				      '{$request.query.nextUrl}':
				        parameters:
				          - {name: id, in: query, schema: {type: string}}
				        post:
				          operationId: nested
				          responses:
				            '204': {description: Received}
				          callbacks:
				            again: {$ref: '#/components/callbacks/Shared'}
				""";
		String parameters = operationId.equals("nested") ? "{query.id: dog}" : "{}";
		Files.writeString(dir.resolve("common.yaml"), """
				Link:
				  operationId: %s
				  parameters: %s
				""".formatted(operationId, parameters));
		var base = dir.resolve("api.yaml").toUri().toURL();
		var parser = new OpenApi3Parser();
		var tree = new JsonLoader().loadString(null, spec);
		for (var model : List.of(parser.parse(spec, base), parser.parse(tree, base))) {
			var items = model.getValidationItems();
			assertEquals(valid, model.isValid(), items::toString);
			var errors = items.stream().filter(item -> item.getSeverity() == Severity.ERROR).toList();
			assertEquals(valid ? 0 : 1, errors.size(), items::toString);
			if (!valid) {
				assertTrue(errors.getFirst().getMsg().contains("OperationId in Link"), items::toString);
			}
		}
	}
}
