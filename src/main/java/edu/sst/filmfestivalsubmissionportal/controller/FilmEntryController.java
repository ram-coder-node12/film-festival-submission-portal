package edu.sst.filmfestivalsubmissionportal.controller;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class FilmEntryController {

    private final FilmEntryService entryService;

    public FilmEntryController(FilmEntryService entryService) {
        this.entryService = entryService;
    }

    @PostMapping
    public ResponseEntity<FilmEntryResponse> create(
            @Valid @RequestBody FilmEntryCreateRequest request
    ) {
        FilmEntryResponse created = entryService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<FilmEntryResponse>> findAll() {
        return ResponseEntity.ok(entryService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FilmEntryResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(entryService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FilmEntryResponse> replace(
            @PathVariable Long id,
            @Valid @RequestBody FilmEntryReplaceRequest request
    ) {
        return ResponseEntity.ok(entryService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<FilmEntryResponse> patch(
            @PathVariable Long id,
            @RequestBody FilmEntryPatchRequest request
    ) {
        return ResponseEntity.ok(entryService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<FilmEntryResponse>> searchByTag(
            @RequestParam("tag") String tag
    ) {
        return ResponseEntity.ok(entryService.searchByTag(tag));
    }

    @GetMapping("/by-owner/{ownerId}")
    public ResponseEntity<List<FilmEntryResponse>> findByOwnerId(
            @PathVariable Long ownerId
    ) {
        return ResponseEntity.ok(entryService.findByOwnerId(ownerId));
    }
}
