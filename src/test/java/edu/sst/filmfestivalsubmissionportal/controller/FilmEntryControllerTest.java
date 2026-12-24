package edu.sst.filmfestivalsubmissionportal.controller;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FilmEntryController.class)
class FilmEntryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilmEntryService entryService;

    @Test
    void createReturns201AndResponseDto() throws Exception {
        FilmEntryResponse created = new FilmEntryResponse(
                10L, "Night Market", "Short documentary about an evening market", List.of("short-film"), 1L
        );
        when(entryService.create(any())).thenReturn(created);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Night Market",
                                  "synopsis": "Short documentary about an evening market",
                                  "tags": ["short-film"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Night Market"))
                .andExpect(jsonPath("$.synopsis").value("Short documentary about an evening market"))
                .andExpect(jsonPath("$.tags[0]").value("short-film"))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void createReturns400WhenRequiredFieldsMissing() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findByOwnerIdReturns200Or404() throws Exception {
        FilmEntryResponse entry = new FilmEntryResponse(
                10L, "Night Market", "Short documentary about an evening market", List.of("short-film"), 1L
        );
        when(entryService.findByOwnerId(1L)).thenReturn(List.of(entry));
        when(entryService.findByOwnerId(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found"));

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].ownerId").value(1));

        mockMvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceReturns200() throws Exception {
        FilmEntryResponse updated = new FilmEntryResponse(
                10L, "Night Market Cut", "Updated", List.of("short-film", "festival"), 1L
        );
        when(entryService.replace(eq(10L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Night Market Cut",
                                  "synopsis": "Updated",
                                  "tags": ["short-film", "festival"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Night Market Cut"));
    }

    @Test
    void patchDistinguishesExplicitNullFromOmittedFields() throws Exception {
        FilmEntryResponse updated = new FilmEntryResponse(
                10L, "Night Market", null, List.of("short-film"), 1L
        );
        when(entryService.patch(eq(10L), any())).thenReturn(updated);

        mockMvc.perform(patch("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "synopsis": null
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<FilmEntryPatchRequest> captor =
                ArgumentCaptor.forClass(FilmEntryPatchRequest.class);
        verify(entryService).patch(eq(10L), captor.capture());

        FilmEntryPatchRequest sent = captor.getValue();
        assertTrue(sent.hasSynopsis());
        assertNull(sent.getSynopsis());
        assertFalse(sent.hasTitle());
        assertFalse(sent.hasTags());
        assertFalse(sent.hasOwnerId());
    }

    @Test
    void searchByTagReturnsEmptyArrayAndHandlesMissingParam() throws Exception {
        when(entryService.searchByTag("unknown")).thenReturn(List.of());

        mockMvc.perform(get("/api/listings/search").param("tag", "unknown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findByIdReturns400OnNonNumericId() throws Exception {
        mockMvc.perform(get("/api/listings/not-a-number"))
                .andExpect(status().isBadRequest());
    }
}
