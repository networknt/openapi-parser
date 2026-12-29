package com.networknt.openapi;

import java.util.ArrayList;
import java.util.List;

/** Matches OpenAPI placeholders against a single raw URI segment, before percent decoding. */
public final class PathSegmentTemplate {
    private PathSegmentTemplate() {}

    static boolean isSingleParameter(String template) {
        return template.startsWith("{") && template.endsWith("}")
                && template.indexOf('}') == template.length() - 1 && template.indexOf('{', 1) < 0;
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
        if (!segment.regionMatches(true, end, template, close + 1, suffixLength)) return null;

        List<Capture> captures = new ArrayList<>();
        while (close >= 0) {
            int open = template.lastIndexOf('{', close);
            if (open < 0 || open + 1 == close) return null;
            int previous = template.lastIndexOf('}', open);
            int length = open - (previous + 1);
            int start;
            if (previous < 0) {
                if (!segment.regionMatches(true, 0, template, 0, length)) return null;
                start = length;
            } else {
                // Each placeholder needs a nonempty value. For adjacent placeholders
                // the right one takes the shortest possible value.
                start = end - 1;
                while (start > length && !segment.regionMatches(true, start - length, template, previous + 1, length)) {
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
