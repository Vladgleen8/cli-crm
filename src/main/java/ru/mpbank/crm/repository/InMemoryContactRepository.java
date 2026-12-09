package ru.mpbank.crm.repository;

import ru.mpbank.crm.domain.Contact;
import ru.mpbank.crm.exception.ContactNotFoundException;
import ru.mpbank.crm.exception.DuplicateContactException;
import ru.mpbank.crm.util.ContactKeyNormalizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;


public class InMemoryContactRepository implements ContactRepository {

    private final Map<UUID, Contact> storage = new HashMap<>();
    private final Map<String, Contact> byEmail = new HashMap<>();
    private final Map<String, Contact> byPhone = new HashMap<>();

    @Override
    public Contact save(Contact contact) {
        String emailKey = ContactKeyNormalizer.normalizeEmail(contact.getEmail());
        String phoneKey = ContactKeyNormalizer.normalizePhoneNumber(contact.getPhone());

        Optional<Contact> existing = findDuplicate(contact.getEmail(), contact.getPhone());
        if (existing.isPresent()) {
            throw new DuplicateContactException("Такой контакт уже есть");
        }

        storage.put(contact.getId(), contact);
        putIndexes(contact, emailKey, phoneKey);
        return contact;
    }

    @Override
    public Optional<Contact> findDuplicate(String email, String phone) {
        String emailKey = ContactKeyNormalizer.normalizeEmail(email);
        String phoneKey = ContactKeyNormalizer.normalizePhoneNumber(phone);

        Optional<Contact> byEmailOpt = findByKey(byEmail, emailKey);
        if (byEmailOpt.isPresent()) {
            return byEmailOpt;
        }
        return findByKey(byPhone, phoneKey);
    }

    @Override
    public Optional<Contact> findById(UUID uuid) {
        return Optional.ofNullable(storage.get(uuid));
    }

    @Override
    public List<Contact> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public boolean deleteById(UUID id) {
        return storage.remove(id, storage.get(id));
    }

    @Override
    public Contact update(Contact contact) {
        Contact old = storage.get(contact.getId());
        if (old == null) {
            throw new ContactNotFoundException("Contact not found: " + contact.getId());
        }

        String newEmailKey = ContactKeyNormalizer.normalizeEmail(contact.getEmail());
        String newPhoneKey = ContactKeyNormalizer.normalizePhoneNumber(contact.getPhone());

        assertNotOwnedByOther(findByKey(byEmail, newEmailKey), contact.getId(), "Email");
        assertNotOwnedByOther(findByKey(byPhone, newPhoneKey), contact.getId(), "Телефон");

        removeIndexes(old);
        storage.put(contact.getId(), contact);
        putIndexes(contact, newEmailKey, newPhoneKey);
        return contact;
    }

    private Optional<Contact> findByKey(Map<String, Contact> index, String key) {
        if (key == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(index.get(key));
    }

    private void putIndexes(Contact contact, String emailKey, String phoneKey) {
        if (emailKey != null) {
            byEmail.put(emailKey, contact);
        }
        if (phoneKey != null) {
            byPhone.put(phoneKey, contact);
        }
    }

    private void removeIndexes(Contact contact) {
        String emailKey = ContactKeyNormalizer.normalizeEmail(contact.getEmail());
        if (emailKey != null) {
            byEmail.remove(emailKey);
        }
        String phoneKey = ContactKeyNormalizer.normalizePhoneNumber(contact.getPhone());
        if (phoneKey != null) {
            byPhone.remove(phoneKey);
        }
    }

    private void assertNotOwnedByOther(Optional<Contact> found, UUID currentId, String field) {
        found.ifPresent(c -> {
            if (!c.getId().equals(currentId)) {
                throw new DuplicateContactException(
                        field + " уже занят контактом " + c.getId());
            }
        });
    }
}