package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

public class SellerProfilePatchRequest {

    private String shopName;
    private String email;
    private String shopDescription;
    private List<String> makerCategories;

    private boolean shopNameProvided;
    private boolean emailProvided;
    private boolean shopDescriptionProvided;
    private boolean makerCategoriesProvided;

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
        this.shopNameProvided = true;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    public String getShopDescription() {
        return shopDescription;
    }

    public void setShopDescription(String shopDescription) {
        this.shopDescription = shopDescription;
        this.shopDescriptionProvided = true;
    }

    public List<String> getMakerCategories() {
        return makerCategories;
    }

    public void setMakerCategories(List<String> makerCategories) {
        this.makerCategories = makerCategories;
        this.makerCategoriesProvided = true;
    }

    @JsonIgnore
    public boolean isShopNameProvided() {
        return shopNameProvided;
    }

    @JsonIgnore
    public boolean isEmailProvided() {
        return emailProvided;
    }

    @JsonIgnore
    public boolean isShopDescriptionProvided() {
        return shopDescriptionProvided;
    }

    @JsonIgnore
    public boolean isMakerCategoriesProvided() {
        return makerCategoriesProvided;
    }
}
