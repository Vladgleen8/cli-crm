package ru.mpbank.crm.util;

public final class ContactKeyNormalizer {
    private ContactKeyNormalizer() {
    }

    public static String normalizeEmail(String rawEmail) {
        if (rawEmail == null) {
            return null;
        }
        String trimmed = rawEmail.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }

    public static String normalizePhoneNumberOrNull(String rawPhoneNumber) {
        if (rawPhoneNumber == null) {
            return null;
        }
        String digits = rawPhoneNumber.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return null;
        }
        if (digits.length() == 11 && digits.startsWith("8")) {
            digits = "7" + digits.substring(1);
        } else if (digits.length() == 10) {
            digits = "7" + digits;
        }
        if (digits.length() != 11 || !digits.startsWith("7")) {
            return null;
        }
        return "+" + digits;
    }
}
