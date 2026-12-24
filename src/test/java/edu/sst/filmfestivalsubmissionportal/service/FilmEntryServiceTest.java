package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FilmEntryServiceTest {

    @Mock
    private FilmEntryRepository entryRepository;

    @Mock
    private FilmmakerProfileRepository profileRepository;

    @InjectMocks
    private FilmEntryService entryService;

    private FilmmakerProfile profileWithId(Long id, String name, String email) {
        FilmmakerProfile profile = new FilmmakerProfile(name, email, "Bio", Set.of("documentary"));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    private FilmEntry entryWithId(Long id, String title, String synopsis, Set<String> tags, FilmmakerProfile owner) {
        FilmEntry entry = new FilmEntry(title, synopsis, tags, owner);
        ReflectionTestUtils.setField(entry, "id", id);
        return entry;
    }

    @Test
    void createLinksExistingOwnerAndReturnsDto() {
        FilmmakerProfile owner = profileWithId(1L, "Mira Sen", "mira@example.test");
        when(profileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(entryRepository.saveAndFlush(any(FilmEntry.class))).thenAnswer(inv -> {
            FilmEntry saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        FilmEntryResponse response = entryService.create(new FilmEntryCreateRequest(
                "  Night Market  ",
                "  Short documentary about an evening market  ",
                List.of("Short-Film", "short-film", "documentary"),
                1L
        ));

        assertEquals(10L, response.id());
        assertEquals("Night Market", response.title());
        assertEquals("Short documentary about an evening market", response.synopsis());
        assertEquals(List.of("documentary", "short-film"), response.tags());
        assertEquals(1L, response.ownerId());
    }

    @Test
    void createReturnsNotFoundWhenOwnerMissing() {
        when(profileRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> entryService.create(new FilmEntryCreateRequest(
                        "Night Market",
                        "Synopsis",
                        List.of("short-film"),
                        404L
                ))
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(entryRepository, never()).saveAndFlush(any());
    }

    @Test
    void replaceUpdatesAllEditableFieldsAndReassignsOwner() {
        FilmmakerProfile oldOwner = profileWithId(1L, "Mira Sen", "mira@example.test");
        FilmmakerProfile newOwner = profileWithId(2L, "Arjun Das", "arjun@example.test");
        FilmEntry existing = entryWithId(10L, "Night Market", "Old synopsis", Set.of("short-film"), oldOwner);

        when(entryRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(profileRepository.findById(2L)).thenReturn(Optional.of(newOwner));
        when(entryRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmEntryResponse response = entryService.replace(10L, new FilmEntryReplaceRequest(
                "Night Market (Director's Cut)",
                null,
                List.of("feature"),
                2L
        ));

        assertEquals(10L, response.id());
        assertEquals("Night Market (Director's Cut)", response.title());
        assertNull(response.synopsis());
        assertEquals(List.of("feature"), response.tags());
        assertEquals(2L, response.ownerId());
    }

    @Test
    void patchPreservesUnchangedFieldsAndHandlesExplicitNull() {
        FilmmakerProfile owner = profileWithId(1L, "Mira Sen", "mira@example.test");
        FilmEntry existing = entryWithId(
                10L, "Night Market", "Short documentary about an evening market", Set.of("short-film"), owner
        );
        when(entryRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(entryRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmEntryPatchRequest titleOnly = new FilmEntryPatchRequest();
        titleOnly.setTitle("Evening Market");
        FilmEntryResponse updated = entryService.patch(10L, titleOnly);
        assertEquals("Evening Market", updated.title());
        assertEquals("Short documentary about an evening market", updated.synopsis());
        assertEquals(List.of("short-film"), updated.tags());
        assertEquals(1L, updated.ownerId());

        FilmEntryPatchRequest clearSynopsis = new FilmEntryPatchRequest();
        clearSynopsis.setSynopsis(null);
        FilmEntryResponse cleared = entryService.patch(10L, clearSynopsis);
        assertNull(cleared.synopsis());

        FilmEntryPatchRequest nullOwner = new FilmEntryPatchRequest();
        nullOwner.setOwnerId(null);
        ResponseStatusException ownerEx = assertThrows(
                ResponseStatusException.class,
                () -> entryService.patch(10L, nullOwner)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ownerEx.getStatusCode());

        FilmEntryPatchRequest nullTags = new FilmEntryPatchRequest();
        nullTags.setTags(null);
        ResponseStatusException tagsEx = assertThrows(
                ResponseStatusException.class,
                () -> entryService.patch(10L, nullTags)
        );
        assertEquals(HttpStatus.BAD_REQUEST, tagsEx.getStatusCode());
    }

    @Test
    void findByOwnerIdChecksOwnerExistsBeforeQueryingEntries() {
        when(profileRepository.existsById(999L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> entryService.findByOwnerId(999L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(entryRepository, never()).findByOwner_Id(any());
    }

    @Test
    void findByOwnerIdReturnsEmptyListWhenOwnerExistsWithNoEntries() {
        when(profileRepository.existsById(1L)).thenReturn(true);
        when(entryRepository.findByOwner_Id(1L)).thenReturn(List.of());

        List<FilmEntryResponse> entries = entryService.findByOwnerId(1L);
        assertTrue(entries.isEmpty());
    }

    @Test
    void searchByTagDelegatesAndRejectsBlank() {
        FilmmakerProfile owner = profileWithId(1L, "Mira Sen", "mira@example.test");
        FilmEntry entry = entryWithId(10L, "Night Market", "Synopsis", Set.of("short-film"), owner);
        when(entryRepository.findDistinctByTag("SHORT-FILM")).thenReturn(List.of(entry));

        List<FilmEntryResponse> found = entryService.searchByTag(" SHORT-FILM ");
        assertEquals(1, found.size());
        assertEquals(10L, found.get(0).id());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> entryService.searchByTag(" ")
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
