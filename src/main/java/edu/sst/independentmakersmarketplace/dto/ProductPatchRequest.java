package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import edu.sst.independentmakersmarketplace.validation.ValidProductPatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidProductPatch
public class ProductPatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
    private String name;

    @TrimmedSize(min = 5, max = 1000, message = "Product description must be between 5 and 1000 characters")
    private String description;

    @Size(max = 10, message = "Category tags must contain at most 10 tags")
    private List<
            @NotBlank(message = "Category tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Category tag must be between 1 and 40 characters")
            String> categoryTags;

    @Positive(message = "Owner ID must be positive")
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
