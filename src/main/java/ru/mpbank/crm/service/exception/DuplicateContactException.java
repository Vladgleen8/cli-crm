package ru.mpbank.crm.service.exception;

import lombok.Getter;
import ru.mpbank.crm.domain.Contact;

@Getter
public class DuplicateContactException extends RuntimeException {
    private final Contact existingContact;

    public DuplicateContactException(Contact existingContact) {
        super("Найден существующий контакт");
        this.existingContact = existingContact;
    }

    public DuplicateContactException(String message) {
        super(message);
        this.existingContact = null;
    }

}
