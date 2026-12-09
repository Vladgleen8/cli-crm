package ru.mpbank.crm.exception;

import lombok.Getter;
import ru.mpbank.crm.domain.Contact;

@Getter
public class DuplicateContactException extends CrmException {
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
