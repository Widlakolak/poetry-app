package com.poetryapp.backend.catalog.domain;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class RecordingSlug {

    public static final int MAX_LENGTH = 200;
    public static final String FORMAT = "[a-z0-9]+(-[a-z0-9]+)*";
    public static final String UUID_FORMAT = "[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}";
    private static final Pattern UUID_PATTERN = Pattern.compile(UUID_FORMAT);
    private static final Pattern SLUG_PATTERN = Pattern.compile(FORMAT);

    private RecordingSlug() {
    }

    public static boolean isValid(String slug) {
        return slug != null && slug.length() <= MAX_LENGTH && SLUG_PATTERN.matcher(slug).matches()
                && !UUID_PATTERN.matcher(slug).matches();
    }

    public static String allocate(String title, String performer, Predicate<String> inUse) {
        String base = truncate(normalize(title), MAX_LENGTH);
        if (base.isEmpty()) {
            base = "nagranie";
        } else if (UUID_PATTERN.matcher(base).matches()) {
            base = "nagranie-" + base;
        }
        if (!inUse.test(base)) {
            return base;
        }

        String suffix = truncate(normalize(performer), 80);
        String qualified = suffix.isEmpty() ? base : withSuffix(base, "-" + suffix);
        if (!qualified.equals(base) && isValid(qualified) && !inUse.test(qualified)) {
            return qualified;
        }

        String candidate;
        int sequence = 2;
        do {
            candidate = withSuffix(qualified, "-" + sequence++);
        } while (inUse.test(candidate) || UUID_PATTERN.matcher(candidate).matches());
        return candidate;
    }

    private static String normalize(String text) {
        return text == null ? "" : Normalizer.normalize(text, Normalizer.Form.NFKD)
                .toLowerCase(Locale.ROOT).replace('ł', 'l')
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    private static String withSuffix(String base, String suffix) {
        return truncate(base, MAX_LENGTH - suffix.length()) + suffix;
    }

    private static String truncate(String text, int length) {
        return text.substring(0, Math.min(text.length(), length)).replaceFirst("-$", "");
    }
}
