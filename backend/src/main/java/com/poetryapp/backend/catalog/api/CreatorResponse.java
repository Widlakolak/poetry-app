package com.poetryapp.backend.catalog.api;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.poetryapp.backend.catalog.domain.Creator;

public record CreatorResponse(
        UUID id,
        String displayName,
        String biography,
        @JsonInclude(JsonInclude.Include.NON_NULL) String portraitUrl) {

    public static CreatorResponse from(Creator creator) {
        UUID id = creator.getId();
        return new CreatorResponse(
                id,
                creator.getDisplayName(),
                creator.getBiography(),
                creator.getPortraitStorageKey() == null ? null : "/api/v1/creators/" + id + "/portrait");
    }
}
