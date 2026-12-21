package ru.mpbank.crm.service;

import ru.mpbank.crm.domain.LeadSource;

public record CreateLeadRequest(
        String title,
        LeadSource source,
        String firstName,
        String lastName,
        String email,
        String phone,
        DuplicateDecision decision
) {
    public CreateLeadRequest withDecision(DuplicateDecision newDecision) {
        return new CreateLeadRequest(title, source, firstName, lastName, email, phone, newDecision);
    }

    public CreateLeadRequest withContacts(String newEmail, String newPhone) {
        return new CreateLeadRequest(title, source, firstName, lastName, newEmail, newPhone, decision);
    }
}
