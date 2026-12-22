package ru.mpbank.crm.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.mpbank.crm.domain.Contact;
import ru.mpbank.crm.domain.Lead;
import ru.mpbank.crm.domain.LeadSource;
import ru.mpbank.crm.domain.LeadStatus;
import ru.mpbank.crm.exception.ValidationException;
import ru.mpbank.crm.repository.InMemoryContactRepository;
import ru.mpbank.crm.repository.InMemoryLeadRepository;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Тестирование LeadService.createLead")
public class LeadServiceCreateLeadTest {

    @Test
    @DisplayName("createLead: без дубля создаёт лид и новый контакт")
    void createLead_whenNoDuplicate_thenCreatesLeadWithNewContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        CreateLeadResult result = service.createLead(request(null, "new@example.com", null));

        assertThat(result).isInstanceOf(CreateLeadResult.Created.class);
        Lead lead = ((CreateLeadResult.Created) result).lead();
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(lead.getContact().getEmail()).isEqualTo("new@example.com");
        assertThat(contactRepo.findAll()).hasSize(1);
        assertThat(leadRepo.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("createLead: дубль без решения возвращает DuplicateFound и ничего не сохраняет")
    void createLead_whenDuplicateAndNoDecision_thenReturnsDuplicateFound() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);
        saveContact(contactRepo, "dup@example.com", null);

        CreateLeadResult result = service.createLead(request(null, "dup@example.com", null));

        assertThat(result).isInstanceOf(CreateLeadResult.DuplicateFound.class);
        assertThat(((CreateLeadResult.DuplicateFound) result).prompt())
                .contains("Old Contact", "dup@example.com");
        assertThat(contactRepo.findAll()).hasSize(1);
        assertThat(leadRepo.findAll()).isEmpty();
    }

    @Test
    @DisplayName("createLead: решение CANCEL не создаёт лид и контакт")
    void createLead_whenDecisionCancel_thenReturnsCancelled() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);
        saveContact(contactRepo, "dup@example.com", null);

        CreateLeadResult result = service.createLead(request(DuplicateDecision.CANCEL, "dup@example.com", null));

        assertThat(result).isInstanceOf(CreateLeadResult.Cancelled.class);
        assertThat(contactRepo.findAll()).hasSize(1);
        assertThat(leadRepo.findAll()).isEmpty();
    }

    @Test
    @DisplayName("createLead: решение LINK_EXISTING привязывает лид к найденному контакту")
    void createLead_whenDecisionLinkExisting_thenUsesExistingContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);
        Contact existing = saveContact(contactRepo, "dup@example.com", null);

        CreateLeadResult result = service.createLead(request(DuplicateDecision.LINK_EXISTING, "dup@example.com", null));

        assertThat(result).isInstanceOf(CreateLeadResult.Created.class);
        Lead lead = ((CreateLeadResult.Created) result).lead();
        assertThat(lead.getContact().getId()).isEqualTo(existing.getId());
        assertThat(contactRepo.findAll()).hasSize(1);
        assertThat(leadRepo.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("createLead: решение CREATE_NEW с другими ключами создаёт новый контакт")
    void createLead_whenDecisionCreateNewAndOtherKeys_thenCreatesNewContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);
        Contact existing = saveContact(contactRepo, "dup@example.com", null);

        CreateLeadResult result = service.createLead(request(DuplicateDecision.CREATE_NEW, "fresh@example.com", null));

        assertThat(result).isInstanceOf(CreateLeadResult.Created.class);
        Lead lead = ((CreateLeadResult.Created) result).lead();
        assertThat(lead.getContact().getId()).isNotEqualTo(existing.getId());
        assertThat(lead.getContact().getEmail()).isEqualTo("fresh@example.com");
        assertThat(contactRepo.findAll()).hasSize(2);
        assertThat(leadRepo.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("createLead: решение CREATE_NEW с тем же дублем снова возвращает DuplicateFound")
    void createLead_whenDecisionCreateNewButKeysStillDuplicate_thenReturnsDuplicateFound() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);
        saveContact(contactRepo, "dup@example.com", null);

        CreateLeadResult result = service.createLead(request(DuplicateDecision.CREATE_NEW, "dup@example.com", null));

        assertThat(result).isInstanceOf(CreateLeadResult.DuplicateFound.class);
        assertThat(contactRepo.findAll()).hasSize(1);
        assertThat(leadRepo.findAll()).isEmpty();
    }

    @Test
    @DisplayName("createLead: пустые email и телефон -> ValidationException")
    void createLead_whenNoContactKeys_thenThrowsValidationException() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        assertThatThrownBy(() -> service.createLead(request(null, null, null)))
                .isInstanceOf(ValidationException.class)
                .extracting(ex -> ((ValidationException) ex).reasons())
                .isEqualTo(java.util.List.of("email или телефон: должен быть заполнен"));
        assertThat(contactRepo.findAll()).isEmpty();
        assertThat(leadRepo.findAll()).isEmpty();
    }

    @Test
    @DisplayName("createLead: некорректный email -> ValidationException")
    void createLead_whenEmailInvalid_thenThrowsValidationException() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        assertThatThrownBy(() -> service.createLead(request(null, "invalid", null)))
                .isInstanceOf(ValidationException.class)
                .extracting(ex -> ((ValidationException) ex).reasons())
                .isEqualTo(java.util.List.of("email не соответствует формату - отсутствует @"));
        assertThat(contactRepo.findAll()).isEmpty();
        assertThat(leadRepo.findAll()).isEmpty();
    }

    @Test
    @DisplayName("createLead: некорректный телефон -> ValidationException")
    void createLead_whenPhoneInvalid_thenThrowsValidationException() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        assertThatThrownBy(() -> service.createLead(request(null, null, "+7999000")))
                .isInstanceOf(ValidationException.class)
                .extracting(ex -> ((ValidationException) ex).reasons())
                .isEqualTo(java.util.List.of("телефон не соответствует формату"));
        assertThat(contactRepo.findAll()).isEmpty();
        assertThat(leadRepo.findAll()).isEmpty();
    }

    private CreateLeadRequest request(DuplicateDecision decision, String email, String phone) {
        return new CreateLeadRequest(
                "Лид", LeadSource.WEBSITE, "Ivan", "Ivanov", email, phone, decision);
    }

    private Contact saveContact(InMemoryContactRepository repository, String email, String phone) {
        return repository.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Old")
                .lastName("Contact")
                .email(email)
                .phone(phone)
                .build());
    }
}
