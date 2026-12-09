package ru.mpbank.crm.exception;

public class ContactNotFoundException extends CrmException {
    public ContactNotFoundException(String message) {
        super(message);
    }
}
