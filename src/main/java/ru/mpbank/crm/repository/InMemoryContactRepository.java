package ru.mpbank.crm.repository;

import ru.mpbank.crm.domain.Contact;
import ru.mpbank.crm.service.exception.DuplicateContactException;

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
        String emailKey = normalizeEmail(contact.getEmail());
        String phoneKey = normalizePhoneNumberOrNull(contact.getPhone());

        // Если дубль уже есть — возвращаем существующий (upsert)
        Optional<Contact> existing = findDuplicate(contact.getEmail(), contact.getPhone());
        if (existing.isPresent()) {
            return existing.get();
        }

        // Иначе сохраняем новый
        storage.put(contact.getId(), contact);
        putIndexes(contact, emailKey, phoneKey);
        return contact;
    }

    @Override
    public Optional<Contact> findDuplicate(String email, String phone) {
        String emailKey = normalizeEmail(email);
        String phoneKey = normalizePhoneNumberOrNull(phone);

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
            throw new IllegalArgumentException("Contact not found: " + contact.getId());
        }

        String newEmailKey = normalizeEmail(contact.getEmail());
        String newPhoneKey = normalizePhoneNumberOrNull(contact.getPhone());

        // Проверяем, что новые email/телефон не заняты ДРУГИМ контактом
        assertNotOwnedByOther(findByKey(byEmail, newEmailKey), contact.getId(), "Email");
        assertNotOwnedByOther(findByKey(byPhone, newPhoneKey), contact.getId(), "Телефон");

        // Обновляем storage и индексы
        removeIndexes(old);
        storage.put(contact.getId(), contact);
        putIndexes(contact, newEmailKey, newPhoneKey);
        return contact;
    }

    // ======================= Нормализация =======================

    private String normalizeEmail(String rawEmail) {
        if (rawEmail == null) {
            return null;
        }
        String trimmed = rawEmail.trim().toLowerCase();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizePhoneNumberOrNull(String rawPhoneNumber) {
        if (rawPhoneNumber == null) {
            return null;
        }
        String digits = rawPhoneNumber.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return null;
        }
        if (digits.length() == 11 && digits.startsWith("8")) {
            digits = "7" + digits.substring(1);
        } else if (digits.length() == 10) {
            digits = "7" + digits;
        }
        if (digits.length() != 11 || !digits.startsWith("7")) {
            return null;
        }
        return "+" + digits;
    }

    // ======================= Внутренние помощники =======================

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
        String emailKey = normalizeEmail(contact.getEmail());
        if (emailKey != null) {
            byEmail.remove(emailKey);
        }
        String phoneKey = normalizePhoneNumberOrNull(contact.getPhone());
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