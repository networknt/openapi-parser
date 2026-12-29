package com.networknt.openapi;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.networknt.openapi.PathSegmentTemplate.*;
import static org.junit.jupiter.api.Assertions.*;

class PathSegmentTemplateTest {
    @Test
    void singleParameterAccessorNeverCombinesNames() {
        var path = new ApiNormalisedPath("/{id}/{name}.{ext}", "");
        assertEquals("id", path.paramName(1));
        assertFalse(path.isParam(2));
        assertNull(path.paramName(2));
    }

    @Test
    void matchesFixedTextAndCapturesInOrder() {
        assertEquals(List.of(new Capture("name", "report.v2"), new Capture("ext", "pdf")),
                match("file+{name}.{ext}.bak", "FILE+report.v2.pdf.BAK"));
        assertEquals(List.of(new Capture("a", "x"), new Capture("b", "y"), new Capture("c", "z")),
                match("{a}--{b}--{c}", "x--y--z"));
        assertEquals(List.of(new Capture("id", "a%2Eb")), match("{id}.json", "a%2Eb.json"));
    }

    @Test
    void routeRequiresLiteralsAndNonemptyCaptures() {
        var helper = new OpenApiHelper("""
                openapi: 3.0.3
                info: {title: Files, version: '1'}
                paths:
                  /files/{name}.{ext}:
                    get:
                      responses:
                        '200': {description: OK}
                  /reports/report-{id}.json:
                    get:
                      responses:
                        '200': {description: OK}
                """);
        for (String uri : List.of("/files/a.b.png", "/reports/report-42.json")) {
            assertTrue(helper.findMatchingApiPath(new ApiNormalisedPath(uri, "")).isPresent(), uri);
        }
        for (String uri : List.of("/files/plain", "/files/.png", "/files/a.", "/files/a%2Epdf",
                "/reports/42.json", "/reports/report-42.xml", "/reports/report-.json")) {
            assertTrue(helper.findMatchingApiPath(new ApiNormalisedPath(uri, "")).isEmpty(), uri);
        }
    }
}
