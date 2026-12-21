package ru.mpbank.crm.service;

import ru.mpbank.crm.domain.Contact;
import ru.mpbank.crm.domain.Lead;
import ru.mpbank.crm.domain.LeadSource;
import ru.mpbank.crm.domain.LeadStatus;
import ru.mpbank.crm.exception.ContactNotFoundException;
import ru.mpbank.crm.exception.ValidationException;
import ru.mpbank.crm.repository.ContactRepository;
import ru.mpbank.crm.repository.LeadRepository;
import ru.mpbank.crm.util.ContactKeyNormalizer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class LeadService {

    private final LeadRepository leadRepository;
    private final ContactRepository contactRepository;

    public LeadService(LeadRepository leadRepository, ContactRepository contactRepository) {
        this.leadRepository = leadRepository;
        this.contactRepository = contactRepository;
    }

    public Optional<Contact> findDuplicate(String email, String phone) {
        return contactRepository.findDuplicate(email, phone);
    }

    public CreateLeadResult createLead(CreateLeadRequest request) {
        if (request.decision() == DuplicateDecision.CANCEL) {
            return new CreateLeadResult.Cancelled();
        }

        try {
            String effEmail = ContactKeyNormalizer.normalizeEmail(request.email());
            String effPhone = ContactKeyNormalizer.normalizePhoneNumber(request.phone());

            validateEmail(effEmail);
            validatePhoneNumber(effPhone);
            validateContactKeys(effEmail, effPhone);

            Optional<Contact> duplicate = contactRepository.findDuplicate(effEmail, effPhone);
            if (duplicate.isPresent() && request.decision() == null) {
                return new CreateLeadResult.DuplicateFound(duplicatePrompt(duplicate.get()));
            }

            if (duplicate.isPresent() && request.decision() == DuplicateDecision.LINK_EXISTING) {
                return new CreateLeadResult.Created(createWithExistingContact(
                        request.title(), request.source(), request.email(), request.phone()));
            }

            return new CreateLeadResult.Created(createWithNewContact(
                    request.title(), request.source(), request.firstName(), request.lastName(),
                    request.email(), request.phone()));
        } catch (ValidationException e) {
            return new CreateLeadResult.ValidationFailed(e.reasons());
        }
    }

    private String duplicatePrompt(Contact contact) {
        String emailPart = contact.getEmail() == null ? "" : ", " + contact.getEmail();
        return "Найден существующий контакт " + contact.getFirstName() + " " + contact.getLastName() + emailPart
                + " — связать лид с ним? [y/n, 0 — отмена]";
    }

    public Lead createWithExistingContact(String title, LeadSource source,
                                          String email, String phone) {
        String effEmail = ContactKeyNormalizer.normalizeEmail(email);
        String effPhone = ContactKeyNormalizer.normalizePhoneNumber(phone);

        validateEmail(effEmail);
        validatePhoneNumber(effPhone);
        validateContactKeys(effEmail, effPhone);
        Optional<Contact> existing = contactRepository.findDuplicate(effEmail, effPhone);
        if (existing.isEmpty()) {
            throw new ContactNotFoundException("Контакт с таким email/телефон не найден");
        }

        Lead lead = Lead.builder()
                .id(UUID.randomUUID())
                .title(title)
                .source(source)
                .status(LeadStatus.NEW)
                .contact(existing.get())
                .createdAt(Instant.now())
                .build();
        return leadRepository.save(lead);
    }

    public Lead createWithNewContact(String title, LeadSource source,
                                     String firstName, String lastName,
                                     String email, String phone) {
        String effEmail = ContactKeyNormalizer.normalizeEmail(email);
        String effPhone = ContactKeyNormalizer.normalizePhoneNumber(phone);

        validateEmail(effEmail);
        validatePhoneNumber(effPhone);

        validateContactKeys(effEmail, effPhone);

        Contact contact = Contact.builder()
                .id(UUID.randomUUID())
                .firstName(firstName)
                .lastName(lastName)
                .email(effEmail)
                .phone(effPhone)
                .build();

        contact = contactRepository.save(contact);

        Lead lead = Lead.builder()
                .id(UUID.randomUUID())
                .title(title)
                .source(source)
                .status(LeadStatus.NEW)
                .contact(contact)
                .createdAt(Instant.now())
                .build();
        return leadRepository.save(lead);
    }

    private void validateContactKeys(String effEmail, String effPhone) {
        if (effEmail == null && effPhone == null) {
            throw ValidationException.contactKeyRequired();
        }
    }

    public Optional<Lead> findById(UUID id) {
        return leadRepository.findById(id);
    }

    public List<Lead> findAll() {
        return leadRepository.findAll();
    }

    public boolean delete(UUID id) {
        return leadRepository.deleteById(id);
    }

    public void validateEmail(String email) {
        if (email != null && !email.contains("@")) {
            throw ValidationException.emailFormatIncorrect();
        }
    }

    public void validatePhoneNumber(String phone) {
        if (phone != null && (phone.length() != 12 || phone.charAt(1) != '7')) {
            throw ValidationException.phoneNumberFormatIncorrect();
        }
    }
}
