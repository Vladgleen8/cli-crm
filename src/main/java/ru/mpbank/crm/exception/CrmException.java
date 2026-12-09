package ru.mpbank.crm.exception;

import java.util.UUID;

public class CrmException extends RuntimeException {
    public CrmException(String message) { super(message); }
    public CrmException(String message, Throwable cause) { super(message, cause); }
}
