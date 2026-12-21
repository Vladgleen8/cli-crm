package ru.mpbank.crm.service;

import ru.mpbank.crm.domain.Lead;

import java.util.List;

public sealed interface CreateLeadResult {
    record Created(Lead lead) implements CreateLeadResult {
    }

    record DuplicateFound(String prompt) implements CreateLeadResult {
    }

    record ValidationFailed(List<String> reasons) implements CreateLeadResult {
    }

    record Cancelled() implements CreateLeadResult {
    }
}
