package com.poetryapp.backend.media;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.poetryapp.backend.catalog.domain.Creator;
import com.poetryapp.backend.catalog.domain.CreatorRole;
import com.poetryapp.backend.catalog.domain.LiteraryWork;
import com.poetryapp.backend.catalog.domain.MediaItem;
import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.repository.CreatorRepository;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.media.CatalogImportManifest.InventoryHint;
import com.poetryapp.backend.media.CatalogImportManifest.Person;
import com.poetryapp.backend.media.CatalogImportManifest.Recording;
import com.poetryapp.backend.media.MediaImportService.PreparedSource;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.poetryapp.backend.media.CatalogCreatorResolver.exact;
import static com.poetryapp.backend.media.CatalogCreatorResolver.searchable;

@Service
class CatalogRecordingImportService {

    private final MediaImportService importer;
    private final CatalogImportLock lock;
    private final CatalogCreatorResolver resolver;
    private final CreatorRepository creators;
    private final LiteraryWorkRepository works;
    private final MediaItemRepository media;

    CatalogRecordingImportService(MediaImportService importer, CatalogImportLock lock, CatalogCreatorResolver resolver,
            CreatorRepository creators, LiteraryWorkRepository works, MediaItemRepository media) {
        this.importer = importer;
        this.lock = lock;
        this.resolver = resolver;
        this.creators = creators;
        this.works = works;
        this.media = media;
    }

    @Transactional(rollbackFor = IOException.class)
    public String process(Recording entry, PreparedSource source, boolean dryRun) throws IOException {
        MediaImportService.validateTitle(entry.title());
        if (entry.slug() == null || entry.slug().length() > 160 || !entry.slug().matches("[a-z0-9]+(-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("Expected a lowercase ASCII work slug");
        }
        if (!entry.confirmed() || entry.durationMs() == null || entry.durationMs() <= 0 || entry.artists().isEmpty()) {
            throw new IllegalArgumentException("Confirmed metadata, positive duration and at least one artist are required");
        }
        if (!dryRun) {
            lock.acquire();
        }

        Map<String, CreditTarget> people = new LinkedHashMap<>();
        CreditTarget author = match(entry.author(), people);
        List<CreditTarget> artists = entry.artists().stream().map(person -> match(person, people)).toList();
        if (new LinkedHashSet<>(artists).size() != artists.size()) {
            throw new IllegalArgumentException("Artist listed more than once");
        }
        LiteraryWork work = findWork(entry, author.existing());
        MediaItem item = findRecording(entry, source, work);
        boolean linkNeeded = item == null || work == null ||
                work.getRecordings().stream().noneMatch(recording -> recording.getId().equals(item.getId()));
        boolean publishWork = work == null || !work.isPublished();

        if (item != null && item.getCredits().stream().anyMatch(credit ->
                credit.getCreditRole() == CreatorRole.ARTIST && artists.stream().noneMatch(artist ->
                        artist.existing() != null && artist.existing().getId().equals(credit.getCreator().getId())))) {
            throw new IllegalArgumentException("Recording " + item.getId() + " already has different artist credits");
        }
        List<String> creditPlan = new ArrayList<>();
        creditPlan.add(describeCredit(item, author, CreatorRole.POET));
        artists.forEach(artist -> creditPlan.add(describeCredit(item, artist, CreatorRole.ARTIST)));
        String workPlan = work == null ? "create work " + entry.slug()
                : "reuse work " + work.getSlug() + " [" + work.getId() + "]";
        String mediaPlan = item == null ? "create and publish recording"
                : "reuse recording [" + item.getId() + "] " + item.getTitle() + " (" + item.getPublicationStatus() + ")";
        long duration = item != null && item.getDurationMs() != null ? item.getDurationMs() : entry.durationMs();
        String plan = mediaPlan + ", " + workPlan + ", " + (linkNeeded ? "link recording" : "keep work link")
                + (publishWork ? ", publish work" : "") + ", duration " + duration + " ms, " + creditPlan;
        if (dryRun) {
            return plan;
        }

        Map<CreditTarget, Creator> saved = new LinkedHashMap<>();
        for (CreditTarget person : people.values()) {
            Creator creator = person.existing() != null ? person.existing()
                    : creators.save(new Creator(Normalizer.normalize(person.person().name().strip(),
                            Normalizer.Form.NFC), null));
            saved.put(person, creator);
        }
        String performer = artists.stream().map(saved::get).map(Creator::getDisplayName)
                .filter(name -> !name.strip().equalsIgnoreCase("Nieznany"))
                .sorted().findFirst().orElse(null);
        MediaItem recording = item != null ? item : importer.prepareCatalogItem(source, entry.title().strip(),
                entry.durationMs(), performer);
        recording.completeLocalMetadata(source.sha256(), source.source().size(), entry.durationMs());
        addCredit(recording, saved.get(author), CreatorRole.POET);
        artists.forEach(artist -> addCredit(recording, saved.get(artist), CreatorRole.ARTIST));
        if (recording.getPublicationStatus() != PublicationStatus.PUBLISHED) {
            recording.publish();
        }
        if (item == null) {
            media.save(recording);
        }

        LiteraryWork linkedWork = work != null ? work
                : works.save(new LiteraryWork(entry.slug(), entry.title().strip(), null, saved.get(author)));
        if (linkNeeded) {
            linkedWork.addRecording(recording);
        }
        linkedWork.publish();
        return plan + ", recording UUID=" + recording.getId() + ", work UUID=" + linkedWork.getId();
    }

    private CreditTarget match(Person person, Map<String, CreditTarget> people) {
        CatalogCreatorResolver.validate(person);
        String key = exact(person.name());
        CreditTarget match = people.get(key);
        if (match != null) {
            if (person.id() != null && (match.existing() == null || !person.id().equals(match.existing().getId()))) {
                throw new IllegalArgumentException("Conflicting UUIDs for " + person.name());
            }
            return match;
        }
        CreditTarget target = new CreditTarget(person, resolver.resolve(person).orElse(null));
        people.put(key, target);
        return target;
    }

    private LiteraryWork findWork(Recording entry, Creator author) {
        Optional<LiteraryWork> slugMatch = works.findBySlug(entry.slug());
        if (slugMatch.isPresent()) {
            LiteraryWork work = slugMatch.get();
            if (author == null || !author.getId().equals(work.getAuthor().getId())
                    || !exact(entry.title()).equals(exact(work.getTitle()))) {
                throw new IllegalArgumentException("Work slug already belongs to " + work.getTitle()
                        + " by " + work.getAuthor().getDisplayName() + " [" + work.getId() + "]");
            }
            return work;
        }
        if (author == null) {
            return null;
        }
        List<LiteraryWork> titleMatches = works.findAllByAuthor_Id(author.getId()).stream()
                .filter(work -> exact(work.getTitle()).equals(exact(entry.title())))
                .toList();
        if (titleMatches.size() > 1) {
            throw new IllegalArgumentException("Ambiguous existing work. Review slugs: "
                    + titleMatches.stream().map(LiteraryWork::getSlug).toList());
        }
        return titleMatches.isEmpty() ? null : titleMatches.getFirst();
    }

    private MediaItem findRecording(Recording entry, PreparedSource source, LiteraryWork work) throws IOException {
        MediaItem item = media.findBySha256(source.sha256()).orElse(null);
        if (entry.existingMediaId() != null) {
            if (item != null && !entry.existingMediaId().equals(item.getId())) {
                throw new IllegalArgumentException("Source checksum is already assigned to recording " + item.getId());
            }
            item = media.findById(entry.existingMediaId())
                    .orElseThrow(() -> new IllegalArgumentException("Recording UUID not found: " + entry.existingMediaId()));
            if (item.getSha256() != null && !source.sha256().equals(item.getSha256())) {
                throw new IllegalArgumentException("Source checksum differs from the selected recording");
            }
        }
        if (item == null) {
            if (!entry.allowNewVersion()) {
                Set<UUID> candidates = new LinkedHashSet<>();
                String filename = source.source().filename();
                List<String> terms = new ArrayList<>(entry.reviewHints());
                terms.add(entry.title());
                terms.add(filename);
                matchingMedia(terms, null).forEach(candidate -> candidates.add(candidate.getId()));
                if (work != null) {
                    work.getRecordings().forEach(candidate -> candidates.add(candidate.getId()));
                }
                if (!candidates.isEmpty()) {
                    throw new IllegalArgumentException("Review possible existing versions " + candidates
                            + " before allowing a new recording");
                }
            }
            return null;
        }
        if (item.getPublicationStatus() == PublicationStatus.ARCHIVED
                || item.getPublicationStatus() == PublicationStatus.ERROR) {
            throw new IllegalArgumentException("Identical or selected recording " + item.getId()
                    + " is " + item.getPublicationStatus());
        }
        List<LiteraryWork> linkedWorks = works.findAllByRecordings_Id(item.getId());
        if (linkedWorks.stream().anyMatch(link -> work == null || !work.getId().equals(link.getId()))) {
            throw new IllegalArgumentException("Recording already linked to other works: "
                    + linkedWorks.stream().map(LiteraryWork::getSlug).toList());
        }
        importer.verifyStored(item, source);
        return item;
    }

    private static String describeCredit(MediaItem item, CreditTarget target, CreatorRole role) {
        Creator creator = target.existing();
        boolean alreadyCredited = item != null && item.getCredits().stream().anyMatch(credit ->
                credit.getCreditRole() == role && creator != null && credit.getCreator().getId().equals(creator.getId()));
        if (item != null && role == CreatorRole.POET && item.getCredits().stream().anyMatch(credit ->
                credit.getCreditRole() == role && (creator == null || !credit.getCreator().getId().equals(creator.getId())))) {
            throw new IllegalArgumentException("Recording " + item.getId() + " already has a different poet credit");
        }
        return (alreadyCredited ? "keep " : "add ") + role + " " + target.person().name()
                + (creator == null ? " (new creator)" : " [" + creator.getId() + "]");
    }

    private static void addCredit(MediaItem item, Creator creator, CreatorRole role) {
        if (item.getCredits().stream().noneMatch(credit -> credit.getCreditRole() == role
                && credit.getCreator().getId().equals(creator.getId()))) {
            item.addCredit(creator, role);
        }
    }

    @Transactional(readOnly = true)
    public List<String> inventory(InventoryHint hint) {
        return matchingMedia(hint.terms(), hint.durationMs()).stream().map(item ->
                item.getId() + " | " + item.getPublicationStatus() + " | " + item.getTitle()
                        + " | source=" + Objects.toString(item.getOriginalFilename(), item.getSourceType().toString())
                        + " | durationMs=" + item.getDurationMs() + " | sha256=" + item.getSha256()
                        + " | credits=" + item.getCredits().stream()
                                .map(credit -> credit.getCreditRole() + " " + credit.getCreator().getDisplayName()
                                        + " [" + credit.getCreator().getId() + "]").sorted().toList()
                        + " | works=" + works.findAllByRecordings_Id(item.getId()).stream()
                                .map(LiteraryWork::getSlug).sorted().toList()).toList();
    }

    @Transactional(readOnly = true)
    public String exactMatch(PreparedSource source) {
        return media.findBySha256(source.sha256())
                .map(item -> item.getId() + " (" + item.getPublicationStatus() + ") " + item.getTitle())
                .orElse("no recording with this SHA-256");
    }

    private List<MediaItem> matchingMedia(List<String> terms, Long durationMs) {
        List<String> search = terms.stream().map(CatalogCreatorResolver::searchable)
                .filter(term -> !term.isEmpty()).map(term -> " " + term + " ").toList();
        return media.findAll(Sort.by("title", "id")).stream().filter(item -> {
            String title = " " + searchable(item.getTitle()) + " ";
            String filename = " " + searchable(item.getOriginalFilename()) + " ";
            return search.stream().anyMatch(term -> title.contains(term) || filename.contains(term))
                    || (durationMs != null && item.getDurationMs() != null
                            && Math.abs(item.getDurationMs() - durationMs) <= 2000);
        }).toList();
    }

    private record CreditTarget(Person person, Creator existing) {}
}
