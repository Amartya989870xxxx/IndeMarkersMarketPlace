package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public class ProductResponse {

    private Long id;
    private String name;
    private String description;
    private List<String> categoryTags;
    private Long ownerId;

    public ProductResponse() {
    }

    public ProductResponse(
            Long id,
            String name,
            String description,
            List<String> categoryTags,
            Long ownerId
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.categoryTags = categoryTags;
        this.ownerId = ownerId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
