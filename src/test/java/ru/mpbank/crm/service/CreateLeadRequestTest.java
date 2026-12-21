package ru.mpbank.crm.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.mpbank.crm.domain.LeadSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Тестирование CreateLeadRequest")
public class CreateLeadRequestTest {

    @Test
    @DisplayName("withDecision: меняет только решение сценария")
    void withDecision_changesOnlyDecision() {
        CreateLeadRequest original = new CreateLeadRequest(
                "Лид", LeadSource.CALL, "Ivan", "Ivanov", "old@example.com", null, null);

        CreateLeadRequest changed = original.withDecision(DuplicateDecision.LINK_EXISTING);

        assertThat(changed.decision()).isEqualTo(DuplicateDecision.LINK_EXISTING);
        assertThat(changed.title()).isEqualTo(original.title());
        assertThat(changed.source()).isEqualTo(original.source());
        assertThat(changed.firstName()).isEqualTo(original.firstName());
        assertThat(changed.lastName()).isEqualTo(original.lastName());
        assertThat(changed.email()).isEqualTo(original.email());
        assertThat(changed.phone()).isEqualTo(original.phone());
    }

    @Test
    @DisplayName("withContacts: меняет email/телефон и сохраняет остальные поля")
    void withContacts_changesOnlyContacts() {
        CreateLeadRequest original = new CreateLeadRequest(
                "Лид", LeadSource.CALL, "Ivan", "Ivanov", "old@example.com", null,
                DuplicateDecision.CREATE_NEW);

        CreateLeadRequest changed = original.withContacts("fresh@example.com", "+79990000002");

        assertThat(changed.email()).isEqualTo("fresh@example.com");
        assertThat(changed.phone()).isEqualTo("+79990000002");
        assertThat(changed.decision()).isEqualTo(DuplicateDecision.CREATE_NEW);
        assertThat(changed.title()).isEqualTo(original.title());
        assertThat(changed.source()).isEqualTo(original.source());
        assertThat(changed.firstName()).isEqualTo(original.firstName());
        assertThat(changed.lastName()).isEqualTo(original.lastName());
    }
}
