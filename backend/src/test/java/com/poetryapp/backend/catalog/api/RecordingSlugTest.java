package com.poetryapp.backend.catalog.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import com.poetryapp.backend.catalog.domain.RecordingSlug;
import org.junit.jupiter.api.Test;

class RecordingSlugTest {

    @Test
    void usesLowercaseAsciiAndReservesUuidAddresses() {
        assertEquals("nie-glaskalo-nas-zycie-po-glowie", RecordingSlug.allocate(
                "  NIE głaskało nas życie po głowie! ", null, slug -> false));
        assertEquals("nagranie", RecordingSlug.allocate("…", null, slug -> false));
        String legacyId = "993b3ba6-0e47-42b4-a14f-91e0b22489b5";
        assertEquals("nagranie-" + legacyId, RecordingSlug.allocate(legacyId, null, slug -> false));
    }

    @Test
    void addsPerformerAndFindsTheNextAvailableSuffix() {
        var assigned = Set.of("laka", "laka-jan-zdzblo", "laka-jan-zdzblo-2");
        assertEquals("laka-jan-zdzblo-3", RecordingSlug.allocate("Łąka", "Jan Źdźbło", assigned::contains));
        assertEquals("laka-2", RecordingSlug.allocate("Łąka", null, assigned::contains));
    }

    @Test
    void reservesRoomForSuffixesInLongSlugs() {
        String title = "A".repeat(199) + " z";
        String base = RecordingSlug.allocate(title, null, slug -> false);
        String slug = RecordingSlug.allocate(title, "E".repeat(160), base::equals);
        assertEquals(RecordingSlug.MAX_LENGTH, slug.length());
        assertTrue(RecordingSlug.isValid(slug));
        String third = RecordingSlug.allocate(title, "E".repeat(160), Set.of(base, slug)::contains);
        assertTrue(third.endsWith("-2"));
        assertTrue(RecordingSlug.isValid(third));
    }
}
