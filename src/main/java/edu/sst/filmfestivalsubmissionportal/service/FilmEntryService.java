package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

@Service
public class FilmEntryService {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_SYNOPSIS_LENGTH = 2000;
    private static final int MAX_TAG_LENGTH = 100;

    private final FilmEntryRepository entryRepository;
    private final FilmmakerProfileRepository profileRepository;

    public FilmEntryService(
            FilmEntryRepository entryRepository,
            FilmmakerProfileRepository profileRepository
    ) {
        this.entryRepository = entryRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        if (request == null) {
            throw badRequest("Request body must not be null");
        }
        String title = normalizeRequiredText(request.title(), "title", MAX_TITLE_LENGTH);
        String synopsis = normalizeOptionalText(request.synopsis(), "synopsis", MAX_SYNOPSIS_LENGTH);
        Set<String> tags = normalizeTags(request.tags());
        FilmmakerProfile owner = getOwnerOrThrow(request.ownerId());

        FilmEntry entry = new FilmEntry(title, synopsis, tags, owner);
        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findAll() {
        return entryRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmEntryResponse findById(Long id) {
        return toResponse(getEntryOrThrow(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        if (request == null) {
            throw badRequest("Request body must not be null");
        }
        FilmEntry entry = getEntryOrThrow(id);

        String title = normalizeRequiredText(request.title(), "title", MAX_TITLE_LENGTH);
        String synopsis = normalizeOptionalText(request.synopsis(), "synopsis", MAX_SYNOPSIS_LENGTH);
        Set<String> tags = normalizeTags(request.tags());
        FilmmakerProfile owner = getOwnerOrThrow(request.ownerId());

        entry.setTitle(title);
        entry.setSynopsis(synopsis);
        entry.setTags(tags);
        entry.setOwner(owner);

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        if (request == null) {
            throw badRequest("Request body must not be null");
        }
        FilmEntry entry = getEntryOrThrow(id);

        if (request.hasTitle()) {
            entry.setTitle(normalizeRequiredText(request.getTitle(), "title", MAX_TITLE_LENGTH));
        }
        if (request.hasSynopsis()) {
            entry.setSynopsis(normalizeOptionalText(request.getSynopsis(), "synopsis", MAX_SYNOPSIS_LENGTH));
        }
        if (request.hasTags()) {
            if (request.getTags() == null) {
                throw badRequest("Field 'tags' must not be null; pass an empty array [] to clear tags");
            }
            entry.setTags(normalizeTags(request.getTags()));
        }
        if (request.hasOwnerId()) {
            if (request.getOwnerId() == null) {
                throw badRequest("Field 'ownerId' must not be null");
            }
            entry.setOwner(getOwnerOrThrow(request.getOwnerId()));
        }

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw badRequest("Query parameter 'tag' must not be blank");
        }
        String normalizedTag = tag.trim();
        return entryRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Filmmaker profile not found with id: " + ownerId
            );
        }
        return entryRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private FilmEntry getEntryOrThrow(Long id) {
        return entryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Film entry not found with id: " + id
                ));
    }

    private FilmmakerProfile getOwnerOrThrow(Long ownerId) {
        if (ownerId == null) {
            throw badRequest("Field 'ownerId' must not be null");
        }
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Filmmaker profile not found with id: " + ownerId
                ));
    }

    private String normalizeRequiredText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw badRequest("Field '" + fieldName + "' must not be null or blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw badRequest("Field '" + fieldName + "' must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    private String normalizeOptionalText(String value, String fieldName, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw badRequest("Field '" + fieldName + "' must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        Set<String> normalized = new TreeSet<>();
        if (rawTags == null) {
            return normalized;
        }
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw badRequest("Tags must not contain null or blank values");
            }
            String trimmed = tag.trim().toLowerCase(Locale.ROOT);
            if (trimmed.length() > MAX_TAG_LENGTH) {
                throw badRequest("Each tag must be at most " + MAX_TAG_LENGTH + " characters");
            }
            normalized.add(trimmed);
        }
        return normalized;
    }

    private FilmEntryResponse toResponse(FilmEntry entry) {
        List<String> sortedTags = new ArrayList<>(new TreeSet<>(entry.getTags()));
        return new FilmEntryResponse(
                entry.getId(),
                entry.getTitle(),
                entry.getSynopsis(),
                sortedTags,
                entry.getOwner().getId()
        );
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
