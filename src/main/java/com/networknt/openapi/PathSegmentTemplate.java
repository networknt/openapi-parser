package com.networknt.openapi;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** Matches OpenAPI placeholders against a single raw URI segment, before percent decoding. */
public final class PathSegmentTemplate {
    private PathSegmentTemplate() {}

    static boolean isSingleParameter(String template) {
        return template.startsWith("{") && template.endsWith("}")
                && template.indexOf('}') == template.length() - 1 && template.indexOf('{', 1) < 0;
    }

    // Both ends of a literal must fall between complete characters. A zero-length
    // literal is the split point between two adjacent placeholders.
    private static boolean matchesLiteral(String segment, int offset, String template, int from, int length) {
        return segment.regionMatches(true, offset, template, from, length)
                && isCharacterBoundary(segment, offset) && isCharacterBoundary(segment, offset + length);
    }

    private static boolean isCharacterBoundary(String segment, int boundary) {
        if (boundary == 0 || boundary == segment.length()) return true;
        if (Character.isSurrogatePair(segment.charAt(boundary - 1), segment.charAt(boundary))) return false;
        // Never split a %HH escape or start a capture at a UTF-8 continuation byte (10xxxxxx).
        if (isEscapeAt(segment, boundary - 1) || isEscapeAt(segment, boundary - 2)) return false;
        return !isEscapeAt(segment, boundary)
                || (HexFormat.fromHexDigits(segment, boundary + 1, boundary + 3) & 0xC0) != 0x80;
    }

    private static boolean isEscapeAt(String segment, int index) {
        return index >= 0 && index + 2 < segment.length() && segment.charAt(index) == '%'
                && HexFormat.isHexDigit(segment.charAt(index + 1))
                && HexFormat.isHexDigit(segment.charAt(index + 2));
    }

    public record Capture(String name, String rawValue) {}

    /**
     * Returns captures in declaration order, an empty list for a matching literal,
     * or null on mismatch. Work backwards so that report.v2.pdf matches
     * {name}.{ext} with name=report.v2. No regex or recursive backtracking.
     */
    public static List<Capture> match(String template, String segment) {
        if (isSingleParameter(template)) {
            return List.of(new Capture(template.substring(1, template.length() - 1), segment));
        }
        int close = template.lastIndexOf('}');
        if (close < 0) return template.equalsIgnoreCase(segment) ? List.of() : null;
        int suffixLength = template.length() - close - 1;
        int end = segment.length() - suffixLength;
        if (!matchesLiteral(segment, end, template, close + 1, suffixLength)) return null;

        List<Capture> captures = new ArrayList<>();
        while (close >= 0) {
            int open = template.lastIndexOf('{', close);
            if (open < 0 || open + 1 == close) return null;
            int previous = template.lastIndexOf('}', open);
            int length = open - (previous + 1);
            int start;
            if (previous < 0) {
                if (!matchesLiteral(segment, 0, template, 0, length)) return null;
                start = length;
            } else {
                // Each placeholder needs a nonempty value. For adjacent placeholders
                // the right one takes the shortest possible value.
                start = end - 1;
                while (start > length && !matchesLiteral(segment, start - length, template, previous + 1, length)) {
                    start--;
                }
                if (start <= length) return null;
            }
            if (start >= end) return null;
            captures.add(new Capture(template.substring(open + 1, close), segment.substring(start, end)));
            end = start - length;
            close = previous;
        }
        return captures.reversed();
    }
}
