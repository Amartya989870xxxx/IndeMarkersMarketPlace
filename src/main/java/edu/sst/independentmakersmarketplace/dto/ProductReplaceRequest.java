package edu.sst.independentmakersmarketplace.dto;

import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProductReplaceRequest {

    @NotBlank(message = "Product name is required")
    @TrimmedSize(min = 2, max = 100, message = "Product name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Product description is required")
    @TrimmedSize(min = 5, max = 1000, message = "Product description must be between 5 and 1000 characters")
    private String description;

    @NotNull(message = "Category tags are required")
    @Size(max = 10, message = "Category tags must contain at most 10 tags")
    private List<
            @NotBlank(message = "Category tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Category tag must be between 1 and 40 characters")
            String> categoryTags;

    @NotNull(message = "Owner ID is required")
    @Positive(message = "Owner ID must be positive")
    private Long ownerId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getCategoryTags() {
        return categoryTags;
    }

    public void setCategoryTags(List<String> categoryTags) {
        this.categoryTags = categoryTags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
