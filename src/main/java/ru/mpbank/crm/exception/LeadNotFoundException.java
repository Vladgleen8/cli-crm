package ru.mpbank.crm.exception;

import java.util.UUID;

public class LeadNotFoundException extends CrmException {
    public LeadNotFoundException(UUID id) { super("Лид с ID " + id + " не найден"); }
}