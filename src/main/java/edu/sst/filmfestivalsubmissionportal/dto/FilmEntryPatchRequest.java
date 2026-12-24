package edu.sst.filmfestivalsubmissionportal.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

public class FilmEntryPatchRequest {

    private String title;
    private boolean titleProvided;

    private String synopsis;
    private boolean synopsisProvided;

    private List<String> tags;
    private boolean tagsProvided;

    private Long ownerId;
    private boolean ownerIdProvided;

    public FilmEntryPatchRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titleProvided = true;
    }

    @JsonIgnore
    public boolean hasTitle() {
        return titleProvided;
    }

    public String getSynopsis() {
        return synopsis;
    }

    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis;
        this.synopsisProvided = true;
    }

    @JsonIgnore
    public boolean hasSynopsis() {
        return synopsisProvided;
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

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    @JsonIgnore
    public boolean hasOwnerId() {
        return ownerIdProvided;
    }
}
