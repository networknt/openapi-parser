package com.networknt.openapi;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.networknt.openapi.PathSegmentTemplate.*;
import static org.junit.jupiter.api.Assertions.*;

class PathSegmentTemplateTest {
    @Test
    void adjacentPlaceholdersKeepUtf8CharactersIntact() {
        for (String character : List.of("%C3%A9", "%e2%82%ac", "%F0%9F%98%80", "😀")) {
            assertEquals(List.of(new Capture("a", "foo"), new Capture("b", character)),
                    match("{a}{b}", "foo" + character));
            assertNull(match("{a}{b}", character));
        }
        assertEquals(List.of(new Capture("a", "%C3%A9"), new Capture("b", "%E2%82%AC")),
                match("{a}{b}", "%C3%A9%E2%82%AC"));
    }

    @Test
    void concretePathWinsEvenWhenDeclaredAfterCompositeTemplate() {
        var helper = new OpenApiHelper("""
                openapi: 3.0.3
                info: {title: Files, version: '1'}
                paths:
                  /files/{name}.json:
                    get:
                      responses:
                        '200': {description: OK}
                  /files/index.json:
                    get:
                      responses:
                        '200': {description: OK}
                  /files/{name}:
                    get:
                      responses:
                        '200': {description: OK}
                """);
        assertEquals("/files/index.json", helper.findMatchingApiPath(
                new ApiNormalisedPath("/files/index.json", "")).orElseThrow().original());
        assertEquals("/files/{name}.json", helper.findMatchingApiPath(
                new ApiNormalisedPath("/files/other.json", "")).orElseThrow().original());
    }

    @Test
    void separatorsCannotSplitEncodedOctets() {
        assertEquals(List.of(new Capture("a", "foo"), new Capture("b", "bar%20baz")),
                match("{a}2{b}", "foo2bar%20baz"));
        assertNull(match("{a}0{b}", "foo%20baz"));
        assertNull(match("{a}x%2{b}", "foox%20baz"));
        assertNull(match("{a}a", "foo%3A"));
        assertNull(match("x%{b}", "x%2fbaz"));
        assertEquals(List.of(new Capture("a", "foo%2f"), new Capture("b", "bar")),
                match("{a}2{b}", "foo%2f2bar"));
    }

    @Test
    void adjacentPlaceholdersSplitOnlyBetweenOctets() {
        assertEquals(List.of(new Capture("a", "foo"), new Capture("b", "%2F")),
                match("{a}{b}", "foo%2F"));
        assertNull(match("{a}{b}", "%20"));
    }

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
