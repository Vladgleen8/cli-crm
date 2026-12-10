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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Тестирование LeadService")
public class LeadServiceTest {

    @Test
    @DisplayName("findDuplicate: возвращает контакт при совпадении по email")
    void findDuplicate_whenEmailMatches_thenReturnsContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Contact saved = contactRepo.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Ivan")
                .lastName("Ivanov")
                .email("test@example.com")
                .phone(null)
                .build());

        Optional<Contact> found = service.findDuplicate("test@example.com", null);
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("findDuplicate: находит дубликат контакта при вводе email в другом регистре")
    void findDuplicate_whenEmailInAnotherRegistry_thenReturnsContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Contact saved = contactRepo.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Ivan")
                .lastName("Ivanov")
                .email("test@example.com")
                .phone(null)
                .build());

        Optional<Contact> found = service.findDuplicate("Test@example.com", null);
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("findDuplicate: возвращает контакт при совпадении по телефону")
    void findDuplicate_whenPhoneMatches_thenReturnsContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Contact saved = contactRepo.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Petr")
                .lastName("Petrov")
                .email(null)
                .phone("+79990000001")
                .build());

        Optional<Contact> found = service.findDuplicate(null, "89990000001");
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("findDuplicate: не найдено -> пустой Optional")
    void findDuplicate_whenNoMatch_thenEmpty() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Optional<Contact> found = service.findDuplicate("no@example.com", "+79990000002");
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("createWithNewContact: создаёт контакт и лид, статус NEW, лид привязан к сохранённому контакту")
    void createWithNewContact_thenCreatesContactAndLead() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        service.createWithNewContact("Лид 1", LeadSource.WEBSITE, "Ivan", "Ivanov", "ivan@example.com", "89990000003");

        assertThat(contactRepo.findAll()).hasSize(1);
        List<Lead> leads = leadRepo.findAll();
        assertThat(leads).hasSize(1);
        Lead lead = leads.get(0);
        assertThat(lead.getTitle()).isEqualTo("Лид 1");
        assertThat(lead.getSource()).isEqualTo(LeadSource.WEBSITE);
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(lead.getContact()).isNotNull();
        assertThat(lead.getContact().getId()).isNotNull();
        assertThat(contactRepo.findById(lead.getContact().getId())).isPresent();
    }

    @Test
    @DisplayName("createWithNewContact: нормализует email/phone (trim, пустые -> null)")
    void createWithNewContact_thenNormalizesEmailAndPhone() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        service.createWithNewContact("Лид 2", LeadSource.CALL, "Petr", "Petrov", "  PETR@EXAMPLE.COM  ", "   ");

        Contact contact = contactRepo.findAll().get(0);
        assertThat(contact.getEmail()).isEqualTo("PETR@EXAMPLE.COM".toLowerCase());
        assertThat(contact.getPhone()).isNull();
    }

    @Test
    @DisplayName("createWithExistingContact: создаёт лид, привязанный к существующему контакту (новый контакт не создаётся)")
    void createWithExistingContact_thenBindsExistingContactAndDoesNotCreateNewContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Contact existing = contactRepo.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Old")
                .lastName("Contact")
                .email("dup@example.com")
                .phone(null)
                .build());

        service.createWithExistingContact("Лид дубль", LeadSource.PARTNER,  "dup@example.com", null);

        assertThat(contactRepo.findAll()).hasSize(1);
        List<Lead> leads = leadRepo.findAll();
        assertThat(leads).hasSize(1);
        assertThat(leads.get(0).getContact().getId()).isEqualTo(existing.getId());
    }

    @Test
    @DisplayName("findById/findAll/delete: работают через репозитории")
    void findByIdFindAllDelete_thenWorkCorrectly() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        service.createWithNewContact("Лид A", LeadSource.REFERRAL, "A", "B", "a@ex.com", null);
        Lead lead = leadRepo.findAll().get(0);

        Optional<Lead> found = service.findById(lead.getId());
        assertThat(found).isPresent();
        assertThat(service.findAll()).hasSize(1);

        boolean deleted = service.delete(lead.getId());
        assertThat(deleted).isTrue();
        assertThat(service.findAll()).isEmpty();
        assertThat(service.findById(lead.getId())).isEmpty();
    }

    @Test
    @DisplayName("delete: отсутствующий id -> false")
    void delete_whenNotFound_thenFalse() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        boolean deleted = service.delete(UUID.randomUUID());
        assertThat(deleted).isFalse();
    }

    @Test
    @DisplayName("createWithNewContact: без email и телефона -> ValidationException")
    void createWithNewContact_whenNoEmailAndNoPhone_thenValidationException() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        assertThatThrownBy(() -> service.createWithNewContact("Лид", LeadSource.WEBSITE, "A", "B", null, null))
                .isInstanceOf(ValidationException.class)
                .extracting(ex -> ((ValidationException) ex).reasons())
                .isEqualTo(List.of("email или телефон: должен быть заполнен"));

        assertThat(contactRepo.findAll()).isEmpty();
        assertThat(leadRepo.findAll()).isEmpty();
    }

    @Test
    @DisplayName("createWithExistingContact: без email и телефона -> ValidationException")
    void createWithExistingContact_whenNoEmailAndNoPhone_thenValidationException() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        assertThatThrownBy(() -> service.createWithExistingContact("Лид", LeadSource.WEBSITE,  null, null))
                .isInstanceOf(ValidationException.class)
                .extracting(ex -> ((ValidationException) ex).reasons())
                .isEqualTo(List.of("email или телефон: должен быть заполнен"));
    }

    @Test
    @DisplayName("дедуп: найден дубль по email, отказ от привязки -> другие ключи -> создаётся новый контакт")
    void dedup_foundThenRefuseThenOtherKeys_createsNewContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Contact existing = contactRepo.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Old")
                .lastName("Contact")
                .email("dup@example.com")
                .phone("+79990000001")
                .build());

        Optional<Contact> duplicate = service.findDuplicate("dup@example.com", null);
        assertThat(duplicate).isPresent();
        assertThat(duplicate.get().getId()).isEqualTo(existing.getId());

        // отказ от привязки: создаём лид с другими ключами -> должен создаться новый контакт
        Lead lead = service.createWithNewContact("Новый лид", LeadSource.WEBSITE,
                "New", "Person", "other@example.com", "+79990000002");

        assertThat(contactRepo.findAll()).hasSize(2);
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(lead.getContact().getId()).isNotEqualTo(existing.getId());
        assertThat(lead.getContact().getEmail()).isEqualTo("other@example.com");
        assertThat(lead.getContact().getPhone()).isEqualTo("+79990000002");
        assertThat(contactRepo.findById(existing.getId())).isPresent();
    }

    @Test
    @DisplayName("дедуп: найден дубль по телефону, отказ от привязки -> ввод только другого email -> создаётся новый контакт")
    void dedup_foundByPhoneThenRefuseThenOtherEmail_createsNewContact() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        Contact existing = contactRepo.save(Contact.builder()
                .id(UUID.randomUUID())
                .firstName("Old")
                .lastName("Contact")
                .email(null)
                .phone("+79990000001")
                .build());

        Optional<Contact> duplicate = service.findDuplicate(null, "89990000001");
        assertThat(duplicate).isPresent();

        // отказ от привязки: другие ключи (другой email, телефон не указан)
        Lead lead = service.createWithNewContact("Лид другой", LeadSource.CALL,
                "Another", "Person", "fresh@example.com", "   ");

        assertThat(contactRepo.findAll()).hasSize(2);
        assertThat(lead.getContact().getId()).isNotEqualTo(existing.getId());
        assertThat(lead.getContact().getEmail()).isEqualTo("fresh@example.com");
        assertThat(lead.getContact().getPhone()).isNull();
    }
}
