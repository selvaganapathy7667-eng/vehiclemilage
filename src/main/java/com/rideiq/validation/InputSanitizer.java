package com.rideiq.validation;

/**
 * Input sanitization and normalization helpers to protect against XSS and unsafe characters.
 */
public final class InputSanitizer {

    private InputSanitizer() {
    }

    public static String cleanText(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        // Strip HTML tags and control characters while keeping normal punctuation
        return trimmed
                .replaceAll("<[^>]*>", "")
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                .trim();
    }

    public static String cleanAndCap(String input, int maxLength) {
        String cleaned = cleanText(input);
        if (cleaned == null) {
            return null;
        }
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    public static String normalizeRegistrationNumber(String reg) {
        if (reg == null) {
            return null;
        }
        return cleanText(reg).toUpperCase().replaceAll("\\s+", " ");
    }
}
