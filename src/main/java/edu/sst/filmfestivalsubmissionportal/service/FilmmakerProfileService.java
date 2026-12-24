package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

@Service
public class FilmmakerProfileService {

    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final int MAX_BIO_LENGTH = 2000;
    private static final int MAX_TAG_LENGTH = 100;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final FilmmakerProfileRepository profileRepository;

    public FilmmakerProfileService(FilmmakerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        if (request == null) {
            throw badRequest("Request body must not be null");
        }
        String name = normalizeRequiredText(request.name(), "name", MAX_NAME_LENGTH);
        String email = normalizeAndValidateEmail(request.email());
        String bio = normalizeOptionalText(request.bio(), "bio", MAX_BIO_LENGTH);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, null);

        FilmmakerProfile profile = new FilmmakerProfile(name, email, bio, tags);
        FilmmakerProfile saved = saveProfile(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> findAll() {
        return profileRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        if (request == null) {
            throw badRequest("Request body must not be null");
        }
        FilmmakerProfile profile = getProfileOrThrow(id);

        String name = normalizeRequiredText(request.name(), "name", MAX_NAME_LENGTH);
        String email = normalizeAndValidateEmail(request.email());
        String bio = normalizeOptionalText(request.bio(), "bio", MAX_BIO_LENGTH);
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setBio(bio);
        profile.setTags(tags);

        return toResponse(saveProfile(profile));
    }

    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        if (request == null) {
            throw badRequest("Request body must not be null");
        }
        FilmmakerProfile profile = getProfileOrThrow(id);

        if (request.hasName()) {
            profile.setName(normalizeRequiredText(request.getName(), "name", MAX_NAME_LENGTH));
        }
        if (request.hasEmail()) {
            String email = normalizeAndValidateEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.hasBio()) {
            profile.setBio(normalizeOptionalText(request.getBio(), "bio", MAX_BIO_LENGTH));
        }
        if (request.hasTags()) {
            if (request.getTags() == null) {
                throw badRequest("Field 'tags' must not be null; pass an empty array [] to clear tags");
            }
            profile.setTags(normalizeTags(request.getTags()));
        }

        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw badRequest("Query parameter 'tag' must not be blank");
        }
        String normalizedTag = tag.trim();
        return profileRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private FilmmakerProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Filmmaker profile not found with id: " + id
                ));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        Optional<FilmmakerProfile> existing = profileRepository.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(currentProfileId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A filmmaker profile with email '" + email + "' already exists"
            );
        }
    }

    private FilmmakerProfile saveProfile(FilmmakerProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A filmmaker profile with email '" + profile.getEmail() + "' already exists",
                    ex
            );
        }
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

    private String normalizeAndValidateEmail(String value) {
        String trimmed = normalizeRequiredText(value, "email", MAX_EMAIL_LENGTH)
                .toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw badRequest("Field 'email' must be a valid email address");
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

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        List<String> sortedTags = new ArrayList<>(new TreeSet<>(profile.getTags()));
        return new FilmmakerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                sortedTags
        );
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
