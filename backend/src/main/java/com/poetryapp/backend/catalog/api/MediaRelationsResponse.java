package com.poetryapp.backend.catalog.api;

import java.util.List;
import java.util.UUID;

public record MediaRelationsResponse(
        List<CreatorLink> authors, List<CreatorLink> performers, List<WorkLink> works) {

    public record CreatorLink(UUID id, String displayName) {}

    public record WorkLink(UUID id, String slug, String title) {}
}
