package com.searchhub.catalog.product;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Validated, normalised search input. All request validation lives here so it can be unit tested
 * without Spring.
 *
 * @param prefix   trimmed, lowercased name prefix; empty matches everything
 * @param category optional category filter, {@code null} means all
 */
public record SearchCriteria(String prefix, Category category, int page, int size) {

    public static final int MAX_QUERY_LENGTH = 80;
    public static final int DEFAULT_PAGE = 0;
    public static final int MAX_PAGE = 1000;
    public static final int DEFAULT_SIZE = 20;
    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 100;

    /** Builds criteria from raw request parameters (any of which may be null). */
    public static SearchCriteria of(String q, String category, String page, String size) {
        return new SearchCriteria(
                normalizeQuery(q),
                parseCategory(category),
                parseInt("page", page, DEFAULT_PAGE, 0, MAX_PAGE),
                parseInt("size", size, DEFAULT_SIZE, MIN_SIZE, MAX_SIZE));
    }

    static String normalizeQuery(String q) {
        if (q == null) {
            return "";
        }
        String trimmed = q.trim();
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new InvalidSearchException("q must be at most " + MAX_QUERY_LENGTH + " characters after trimming.");
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    static Category parseCategory(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Category.valueOf(trimmed); // exact, case-sensitive match
        } catch (IllegalArgumentException e) {
            String allowed = Arrays.stream(Category.values()).map(Enum::name).collect(Collectors.joining(", "));
            throw new InvalidSearchException("category must be one of: " + allowed + ".");
        }
    }

    static int parseInt(String name, String raw, int defaultValue, int min, int max) {
        if (raw == null) {
            return defaultValue;
        }
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new InvalidSearchException(name + " must be an integer.");
        }
        if (value < min || value > max) {
            throw new InvalidSearchException(name + " must be between " + min + " and " + max + ".");
        }
        return value;
    }
}
