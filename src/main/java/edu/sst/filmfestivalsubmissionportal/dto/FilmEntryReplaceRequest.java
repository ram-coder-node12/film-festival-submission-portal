package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FilmEntryReplaceRequest(
        @NotBlank(message = "Title must not be blank")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @Size(max = 2000, message = "Synopsis must be at most 2000 characters")
        String synopsis,

        List<String> tags,

        @NotNull(message = "Owner ID must not be null")
        Long ownerId
) {
}
