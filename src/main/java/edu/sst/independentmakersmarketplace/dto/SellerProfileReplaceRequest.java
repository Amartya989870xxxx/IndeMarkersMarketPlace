package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class SellerProfileReplaceRequest {

    @NotBlank(message = "Shop name is required")
    private String shopName;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Contact email must be valid")
    private String email;

    private String shopDescription;

    private List<@NotBlank(message = "Maker category tag must not be blank") String> makerCategories;

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getShopDescription() {
        return shopDescription;
    }

    public void setShopDescription(String shopDescription) {
        this.shopDescription = shopDescription;
    }

    public List<String> getMakerCategories() {
        return makerCategories;
    }

    public void setMakerCategories(List<String> makerCategories) {
        this.makerCategories = makerCategories;
    }
}
