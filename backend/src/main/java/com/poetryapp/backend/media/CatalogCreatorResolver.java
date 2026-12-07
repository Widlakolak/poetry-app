package com.poetryapp.backend.media;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.media.CatalogImportManifest.Person;
import org.springframework.stereotype.Component;

@Component
class CatalogCreatorResolver {

    private final CreatorRepository creators;

    CatalogCreatorResolver(CreatorRepository creators) {
        this.creators = creators;
    }

    Optional<Creator> resolve(Person person) {
        validate(person);
        String expected = exact(person.name());
        if (person.id() != null) {
            Creator existing = creators.findById(person.id())
                    .orElseThrow(() -> new IllegalArgumentException("Creator not found: " + person.id()));
            if (!exact(existing.getDisplayName()).equals(expected)) {
                throw new IllegalArgumentException("Name of creator " + person.id() + " differs from " + person.name());
            }
            return Optional.of(existing);
        }

        List<Creator> candidates = creators.findAll();
        List<Creator> matches = candidates.stream()
                .filter(creator -> exact(creator.getDisplayName()).equals(expected))
                .toList();
        if (matches.size() == 1) {
            return Optional.of(matches.getFirst());
        }
        if (matches.isEmpty()) {
            String hint = searchable(person.name());
            matches = candidates.stream()
                    .filter(creator -> searchable(creator.getDisplayName()).equals(hint))
                    .toList();
        }
        if (!matches.isEmpty()) {
            throw new IllegalArgumentException("Review creator identity for " + person.name() + ": " + matches.stream()
                    .map(creator -> creator.getDisplayName() + " [" + creator.getId() + "]").toList());
        }
        return Optional.empty();
    }

    static void validate(Person person) {
        if (person == null || person.name() == null || person.name().isBlank() || person.name().strip().length() > 160
                || person.name().chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("A confirmed display name of 1 to 160 characters is required");
        }
    }

    static String exact(String value) {
        return Normalizer.normalize(value.strip(), Form.NFC).toLowerCase(Locale.ROOT).replaceAll("\\p{Z}+", " ");
    }

    static String searchable(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(exact(value).replace('ł', 'l'), Form.NFD)
                .replaceAll("\\p{M}+", "").replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }
}
