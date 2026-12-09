package ru.mpbank.crm.exception;
import java.util.List;

public class ValidationException extends CrmException {
    private final List<String> reasons;

    public ValidationException(List<String> reasons) {
        super("Валидация не пройдена: " + String.join("; ", reasons));
        this.reasons = List.copyOf(reasons);
    }

    public List<String> reasons() { return reasons; }

    public static ValidationException contactKeyRequired() {
        return new ValidationException(List.of("email или телефон: должен быть заполнен"));
    }

    public static ValidationException emailFormatIncorrect() {
        return new ValidationException(List.of("email не соответствует формату - отсутствует @"));
    }

    public static ValidationException phoneNumberFormatIncorrect() {
        return new ValidationException(List.of("телефон не соответствует формату"));
    }
}