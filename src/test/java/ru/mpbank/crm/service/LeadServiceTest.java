package ru.mpbank.crm.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.mpbank.crm.domain.Contact;
import ru.mpbank.crm.domain.Lead;
import ru.mpbank.crm.domain.LeadSource;
import ru.mpbank.crm.domain.LeadStatus;
import ru.mpbank.crm.exception.LeadNotFoundException;
import ru.mpbank.crm.exception.ValidationException;
import ru.mpbank.crm.repository.InMemoryContactRepository;
import ru.mpbank.crm.repository.InMemoryLeadRepository;

import java.util.List;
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

        assertThat(contactRepo.findDuplicate("test@example.com", null)).isPresent()
                .get().extracting(Contact::getId).isEqualTo(saved.getId());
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

        assertThat(contactRepo.findDuplicate("Test@example.com", null)).isPresent()
                .get().extracting(Contact::getId).isEqualTo(saved.getId());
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

        assertThat(contactRepo.findDuplicate(null, "89990000001")).isPresent()
                .get().extracting(Contact::getId).isEqualTo(saved.getId());
    }

    @Test
    @DisplayName("findDuplicate: не найдено -> пустой Optional")
    void findDuplicate_whenNoMatch_thenEmpty() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        assertThat(contactRepo.findDuplicate("no@example.com", "+79990000002")).isEmpty();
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

        Lead found = service.findById(lead.getId());
        assertThat(found.getId()).isEqualTo(lead.getId());
        assertThat(service.findAll()).hasSize(1);

        service.delete(lead.getId());
        assertThat(service.findAll()).isEmpty();
        assertThatThrownBy(() -> service.findById(lead.getId()))
                .isInstanceOf(LeadNotFoundException.class);
    }

    @Test
    @DisplayName("delete: отсутствующий id -> LeadNotFoundException")
    void delete_whenNotFound_thenThrows() {
        InMemoryContactRepository contactRepo = new InMemoryContactRepository();
        InMemoryLeadRepository leadRepo = new InMemoryLeadRepository();
        LeadService service = new LeadService(leadRepo, contactRepo);

        UUID missing = UUID.randomUUID();
        assertThatThrownBy(() -> service.delete(missing))
                .isInstanceOf(LeadNotFoundException.class)
                .hasMessage("Лид с ID " + missing + " не найден");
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

        assertThat(contactRepo.findDuplicate("dup@example.com", null)).isPresent()
                .get().extracting(Contact::getId).isEqualTo(existing.getId());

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

        assertThat(contactRepo.findDuplicate(null, "89990000001")).isPresent();

        // отказ от привязки: другие ключи (другой email, телефон не указан)
        Lead lead = service.createWithNewContact("Лид другой", LeadSource.CALL,
                "Another", "Person", "fresh@example.com", "   ");

        assertThat(contactRepo.findAll()).hasSize(2);
        assertThat(lead.getContact().getId()).isNotEqualTo(existing.getId());
        assertThat(lead.getContact().getEmail()).isEqualTo("fresh@example.com");
        assertThat(lead.getContact().getPhone()).isNull();
    }
}
