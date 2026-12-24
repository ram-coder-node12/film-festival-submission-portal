package edu.sst.filmfestivalsubmissionportal.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

public class FilmmakerProfilePatchRequest {

    private String name;
    private boolean nameProvided;

    private String email;
    private boolean emailProvided;

    private String bio;
    private boolean bioProvided;

    private List<String> tags;
    private boolean tagsProvided;

    public FilmmakerProfilePatchRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    @JsonIgnore
    public boolean hasName() {
        return nameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    @JsonIgnore
    public boolean hasEmail() {
        return emailProvided;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        this.bioProvided = true;
    }

    @JsonIgnore
    public boolean hasBio() {
        return bioProvided;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsProvided = true;
    }

    @JsonIgnore
    public boolean hasTags() {
        return tagsProvided;
    }
}
