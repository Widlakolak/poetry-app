package com.poetryapp.backend.media;

import java.io.IOException;
import java.util.Objects;

import com.poetryapp.backend.catalog.domain.PublicationStatus;
import com.poetryapp.backend.catalog.domain.Transcript;
import com.poetryapp.backend.catalog.domain.TranscriptStatus;
import com.poetryapp.backend.catalog.repository.LiteraryWorkRepository;
import com.poetryapp.backend.catalog.repository.MediaItemRepository;
import com.poetryapp.backend.catalog.repository.TranscriptRepository;
import com.poetryapp.backend.media.TranscriptImportFiles.Text;
import com.poetryapp.backend.media.TranscriptImportManifest.Track;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TranscriptImportService {

    private final MediaItemRepository media;
    private final LiteraryWorkRepository works;
    private final TranscriptRepository transcripts;
    private final CatalogImportLock lock;

    TranscriptImportService(MediaItemRepository media, LiteraryWorkRepository works,
            TranscriptRepository transcripts, CatalogImportLock lock) {
        this.media = media;
        this.works = works;
        this.transcripts = transcripts;
        this.lock = lock;
    }

    @Transactional(readOnly = true)
    public Result preview(Track track, TranscriptImportFiles files) {
        return process(track, files, true);
    }

    @Transactional
    public Result importTrack(Track track, TranscriptImportFiles files) {
        lock.acquire();
        return process(track, files, false);
    }

    private Result process(Track track, TranscriptImportFiles files, boolean preview) {
        var key = track.key();
        var recording = media.findById(key.mediaId()).orElse(null);
        if (recording == null) {
            return Result.error(null, "Recording not found");
        }
        String title = recording.getTitle();
        if (recording.getPublicationStatus() != PublicationStatus.PUBLISHED) {
            return Result.error(title, "Recording is " + recording.getPublicationStatus());
        }
        if (!works.existsBySlugAndRecordings_Id(track.workSlug(), key.mediaId())) {
            return Result.error(title, "Recording is not linked to workSlug");
        }

        Text text;
        try {
            text = files.readText(track.source(), track.sha256());
        } catch (IOException exception) {
            return Result.error(title, exception.getMessage());
        }

        var existing = transcripts.findByMediaItem_IdAndLanguageCode(key.mediaId(), key.language()).orElse(null);
        if (existing != null) {
            if (text.fullText().equals(existing.getFullText())
                    && Objects.equals(track.translatorName(), existing.getTranslatorName())) {
                return new Result(Status.UNCHANGED, title, text.characters(), text.lines().size(), null);
            }
            return new Result(Status.CONFLICT, title, text.characters(), text.lines().size(),
                    "Existing track differs in full text or translatorName");
        }
        if (preview) {
            return new Result(Status.PLAN, title, text.characters(), text.lines().size(), null);
        }

        var transcript = new Transcript(recording, key.language(), text.fullText(), track.translatorName(),
                TranscriptStatus.DRAFT, false);
        transcript.setStartOffsetMs(0);
        text.lines().forEach(line -> transcript.addSegment(line, null, null));
        transcripts.save(transcript);
        return new Result(Status.APPLIED, title, text.characters(), text.lines().size(), null);
    }

    enum Status { PLAN, APPLIED, UNCHANGED, CONFLICT, ERROR }

    record Result(Status status, String title, Integer characters, Integer segments, String reason) {
        static Result error(String title, String reason) {
            return new Result(Status.ERROR, title, null, null, reason);
        }
    }
}
