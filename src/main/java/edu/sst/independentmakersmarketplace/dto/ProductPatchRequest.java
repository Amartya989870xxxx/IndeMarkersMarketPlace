package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

public class ProductPatchRequest {

    private String name;
    private String description;
    private List<String> categoryTags;
    private Long ownerId;

    private boolean nameProvided;
    private boolean descriptionProvided;
    private boolean categoryTagsProvided;
    private boolean ownerIdProvided;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.nameProvided = true;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public List<String> getCategoryTags() {
        return categoryTags;
    }

    public void setCategoryTags(List<String> categoryTags) {
        this.categoryTags = categoryTags;
        this.categoryTagsProvided = true;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    @JsonIgnore
    public boolean isNameProvided() {
        return nameProvided;
    }

    @JsonIgnore
    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    @JsonIgnore
    public boolean isCategoryTagsProvided() {
        return categoryTagsProvided;
    }

    @JsonIgnore
    public boolean isOwnerIdProvided() {
        return ownerIdProvided;
    }
}
