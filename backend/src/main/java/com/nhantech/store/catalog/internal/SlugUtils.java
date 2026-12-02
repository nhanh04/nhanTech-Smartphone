package com.nhantech.store.catalog.internal;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

final class SlugUtils {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private SlugUtils() {
    }

    static String toSlug(String raw, String fallbackSource) {
        String source = (raw != null && !raw.isBlank()) ? raw : fallbackSource;
        if (source == null) {
            return "";
        }
        String replaced = source
            .replace('đ', 'd')
            .replace('Đ', 'D');
        String normalized = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        String withoutAccents = DIACRITICS.matcher(normalized).replaceAll("")
            .toLowerCase(Locale.ROOT);
        String slug = NON_ALNUM.matcher(withoutAccents).replaceAll("-");
        return slug.replaceAll("^-+|-+$", "");
    }
}
