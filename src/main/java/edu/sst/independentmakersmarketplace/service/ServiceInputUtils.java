package edu.sst.independentmakersmarketplace.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class ServiceInputUtils {

    private ServiceInputUtils() {
    }

    static String normalizeOptionalText(String value) {
        return value == null ? null : value.trim();
    }

    static Set<String> normalizeTags(List<String> rawTags) {
        Set<String> normalized = new LinkedHashSet<>();
        if (rawTags == null) {
            return normalized;
        }
        Set<String> seenLower = new LinkedHashSet<>();
        for (String rawTag : rawTags) {
            if (rawTag == null || rawTag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag values must not be null or blank");
            }
            String trimmed = rawTag.trim();
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }

    static String requireNonBlankTagQuery(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag query parameter must not be blank");
        }
        return tag.trim();
    }
}
