package ru.mpbank.crm.service;

import ru.mpbank.crm.domain.Contact;
import ru.mpbank.crm.domain.Lead;
import ru.mpbank.crm.domain.LeadSource;
import ru.mpbank.crm.domain.LeadStatus;
import ru.mpbank.crm.repository.ContactRepository;
import ru.mpbank.crm.repository.LeadRepository;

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

    public Optional<Contact> findDuplicate(
                       String email, String phone) {
        return contactRepository.findDuplicate(email, phone);
    }

    public void createWithExistingContact(String title, LeadSource source,
                                          String firstName, String lastName,
                                          String email, String phone) {
        Optional<Contact> existing = contactRepository.findDuplicate(email, phone);

        Lead lead = Lead.builder()
                .id(UUID.randomUUID())
                .title(title)
                .source(source)
                .status(LeadStatus.NEW)
                .contact(existing.get())
                .createdAt(Instant.now())
                .build();
        leadRepository.save(lead);
    }

    public void createWithNewContact(String title, LeadSource source,
                                     String firstName, String lastName,
                                     String email, String phone) {
        Contact contact = Contact.builder()
                .id(UUID.randomUUID())
                .firstName(firstName)
                .lastName(lastName)
                .email(email == null || email.isBlank() ? null : email.trim())
                .phone(phone == null || phone.isBlank() ? null : phone.trim())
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
        leadRepository.save(lead);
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
}
