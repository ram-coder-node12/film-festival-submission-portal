package edu.sst.filmfestivalsubmissionportal.controller;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmmakerProfileService;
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
@RequestMapping("/api/profiles")
public class FilmmakerProfileController {

    private final FilmmakerProfileService profileService;

    public FilmmakerProfileController(FilmmakerProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<FilmmakerProfileResponse> create(
            @Valid @RequestBody FilmmakerProfileCreateRequest request
    ) {
        FilmmakerProfileResponse created = profileService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<FilmmakerProfileResponse>> findAll() {
        return ResponseEntity.ok(profileService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FilmmakerProfileResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(profileService.findById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FilmmakerProfileResponse> replace(
            @PathVariable Long id,
            @Valid @RequestBody FilmmakerProfileReplaceRequest request
    ) {
        return ResponseEntity.ok(profileService.replace(id, request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<FilmmakerProfileResponse> patch(
            @PathVariable Long id,
            @RequestBody FilmmakerProfilePatchRequest request
    ) {
        return ResponseEntity.ok(profileService.patch(id, request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<FilmmakerProfileResponse>> searchByTag(
            @RequestParam("tag") String tag
    ) {
        return ResponseEntity.ok(profileService.searchByTag(tag));
    }
}
