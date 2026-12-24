package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FilmmakerProfileServiceTest {

    @Mock
    private FilmmakerProfileRepository profileRepository;

    @InjectMocks
    private FilmmakerProfileService profileService;

    private FilmmakerProfile profileWithId(Long id, String name, String email, String bio, Set<String> tags) {
        FilmmakerProfile profile = new FilmmakerProfile(name, email, bio, tags);
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    @Test
    void createNormalizesFieldsAndReturnsResponse() {
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.empty());
        when(profileRepository.saveAndFlush(any(FilmmakerProfile.class))).thenAnswer(inv -> {
            FilmmakerProfile saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        FilmmakerProfileResponse response = profileService.create(new FilmmakerProfileCreateRequest(
                "  Mira Sen  ",
                "  Mira@Example.Test ",
                "  Independent documentary filmmaker  ",
                List.of("Documentary", "short", "documentary")
        ));

        assertEquals(1L, response.id());
        assertEquals("Mira Sen", response.name());
        assertEquals("mira@example.test", response.email());
        assertEquals("Independent documentary filmmaker", response.bio());
        assertEquals(List.of("documentary", "short"), response.tags());
    }

    @Test
    void createRejectsDuplicateEmailCaseInsensitively() {
        FilmmakerProfile existing = profileWithId(1L, "Mira Sen", "mira@example.test", "Bio", Set.of("documentary"));
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> profileService.create(new FilmmakerProfileCreateRequest(
                        "Mira Clone",
                        "MIRA@EXAMPLE.TEST",
                        "Another bio",
                        List.of("drama")
                ))
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void createMapsDataIntegrityViolationToConflict() {
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.empty());
        when(profileRepository.saveAndFlush(any(FilmmakerProfile.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> profileService.create(new FilmmakerProfileCreateRequest(
                        "Mira Sen",
                        "mira@example.test",
                        "Bio",
                        List.of("documentary")
                ))
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void createRejectsInvalidEmailAndBlankTags() {
        ResponseStatusException emailEx = assertThrows(
                ResponseStatusException.class,
                () -> profileService.create(new FilmmakerProfileCreateRequest(
                        "Mira Sen",
                        "not-an-email",
                        "Bio",
                        List.of("documentary")
                ))
        );
        assertEquals(HttpStatus.BAD_REQUEST, emailEx.getStatusCode());

        ResponseStatusException tagEx = assertThrows(
                ResponseStatusException.class,
                () -> profileService.create(new FilmmakerProfileCreateRequest(
                        "Mira Sen",
                        "mira@example.test",
                        "Bio",
                        Arrays.asList("documentary", "   ")
                ))
        );
        assertEquals(HttpStatus.BAD_REQUEST, tagEx.getStatusCode());
    }

    @Test
    void findByIdReturnsNotFoundWhenMissing() {
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> profileService.findById(99L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void replaceAllowsKeepingSameEmailAndReplacesFullState() {
        FilmmakerProfile existing = profileWithId(
                1L, "Mira Sen", "mira@example.test", "Old bio", Set.of("documentary")
        );
        when(profileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.of(existing));
        when(profileRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmmakerProfileResponse response = profileService.replace(1L, new FilmmakerProfileReplaceRequest(
                "Mira Sen-Roy",
                "MIRA@example.test",
                null,
                List.of("experimental")
        ));

        assertEquals(1L, response.id());
        assertEquals("Mira Sen-Roy", response.name());
        assertEquals("mira@example.test", response.email());
        assertNull(response.bio());
        assertEquals(List.of("experimental"), response.tags());
    }

    @Test
    void replaceRejectsAnotherProfilesEmail() {
        FilmmakerProfile current = profileWithId(1L, "Mira Sen", "mira@example.test", "Bio", Set.of("documentary"));
        FilmmakerProfile other = profileWithId(2L, "Arjun Das", "arjun@example.test", "Bio", Set.of("drama"));
        when(profileRepository.findById(1L)).thenReturn(Optional.of(current));
        when(profileRepository.findByEmailIgnoreCase("arjun@example.test")).thenReturn(Optional.of(other));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> profileService.replace(1L, new FilmmakerProfileReplaceRequest(
                        "Mira Sen",
                        "arjun@example.test",
                        "Bio",
                        List.of("documentary")
                ))
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void patchUpdatesOnlySuppliedFieldsAndPreservesOthers() {
        FilmmakerProfile existing = profileWithId(
                1L, "Mira Sen", "mira@example.test", "Independent documentary filmmaker", Set.of("documentary")
        );
        when(profileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(profileRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmmakerProfilePatchRequest patch = new FilmmakerProfilePatchRequest();
        patch.setName("Mira Sen Updated");

        FilmmakerProfileResponse response = profileService.patch(1L, patch);

        assertEquals(1L, response.id());
        assertEquals("Mira Sen Updated", response.name());
        assertEquals("mira@example.test", response.email());
        assertEquals("Independent documentary filmmaker", response.bio());
        assertEquals(List.of("documentary"), response.tags());
    }

    @Test
    void patchExplicitNullClearsOptionalBioAndRejectsRequiredNameAndTagsNull() {
        FilmmakerProfile existing = profileWithId(
                1L, "Mira Sen", "mira@example.test", "Independent documentary filmmaker", Set.of("documentary")
        );
        when(profileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(profileRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmmakerProfilePatchRequest clearBio = new FilmmakerProfilePatchRequest();
        clearBio.setBio(null);
        FilmmakerProfileResponse cleared = profileService.patch(1L, clearBio);
        assertNull(cleared.bio());
        assertEquals("Mira Sen", cleared.name());

        FilmmakerProfilePatchRequest nullName = new FilmmakerProfilePatchRequest();
        nullName.setName(null);
        ResponseStatusException nameEx = assertThrows(
                ResponseStatusException.class,
                () -> profileService.patch(1L, nullName)
        );
        assertEquals(HttpStatus.BAD_REQUEST, nameEx.getStatusCode());

        FilmmakerProfilePatchRequest nullTags = new FilmmakerProfilePatchRequest();
        nullTags.setTags(null);
        ResponseStatusException tagsEx = assertThrows(
                ResponseStatusException.class,
                () -> profileService.patch(1L, nullTags)
        );
        assertEquals(HttpStatus.BAD_REQUEST, tagsEx.getStatusCode());
    }

    @Test
    void searchByTagTrimsAndDelegatesToRepository() {
        FilmmakerProfile profile = profileWithId(
                1L, "Mira Sen", "mira@example.test", "Independent documentary filmmaker", Set.of("documentary")
        );
        when(profileRepository.findDistinctByTag("DocuMentary")).thenReturn(List.of(profile));

        List<FilmmakerProfileResponse> results = profileService.searchByTag("  DocuMentary ");

        assertEquals(1, results.size());
        assertEquals("mira@example.test", results.get(0).email());
        verify(profileRepository).findDistinctByTag("DocuMentary");
    }

    @Test
    void searchByTagRejectsBlankTag() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> profileService.searchByTag("   ")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
