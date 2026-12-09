package ru.mpbank.crm.exception;

public class ValidationException extends IllegalArgumentException {
    public static final String FIELD_EMAIL_OR_PHONE = "email или телефон";
    public static final String REASON_REQUIRED = "должен быть заполнен";
    public static final String MSG_CONTACT_KEY_REQUIRED =
            "Поле " + FIELD_EMAIL_OR_PHONE + ": " + REASON_REQUIRED;

    public ValidationException(String field, String reason) {
        super("Поле " + field + ": " + reason);
    }

    public ValidationException(String message) {
        super(message);
    }

    public static ValidationException contactKeyRequired() {
        return new ValidationException(FIELD_EMAIL_OR_PHONE, REASON_REQUIRED);
    }
}
