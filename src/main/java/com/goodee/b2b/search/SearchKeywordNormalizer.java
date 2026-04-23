package com.goodee.b2b.search;

import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class SearchKeywordNormalizer {

    private static final int MAX_LENGTH = 50;

    public String normalize(String rawKeyword) {
        String trimmed = trim(rawKeyword);
        if (trimmed == null) {
            return null;
        }

        String normalized = trimmed
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{Nd}]", "");

        if (normalized.isBlank()) {
            return null;
        }

        return cut(normalized);
    }

    public String toDisplayKeyword(String rawKeyword) {
        String trimmed = trim(rawKeyword);
        if (trimmed == null) return null;

        String displayKeyword = trimmed
                .replaceAll("[^\\p{L}\\p{Nd}\\s]", "")
                .replaceAll("\\s+", " ")
                .trim();

        if (displayKeyword.isBlank()) return null;
        return cut(displayKeyword);
    }

    private String trim(String rawKeyword) {
        if (rawKeyword == null) {
            return null;
        }

        String trimmed = rawKeyword.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private String cut(String value) {
        return value.length() > MAX_LENGTH ? value.substring(0, MAX_LENGTH) : value;
    }
}
