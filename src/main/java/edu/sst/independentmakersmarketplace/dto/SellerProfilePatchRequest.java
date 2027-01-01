package edu.sst.independentmakersmarketplace.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import edu.sst.independentmakersmarketplace.validation.TrimmedSize;
import edu.sst.independentmakersmarketplace.validation.ValidSellerProfilePatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

@ValidSellerProfilePatch
public class SellerProfilePatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "Shop name must be between 2 and 100 characters")
    private String shopName;

    @Email(message = "Contact email must be valid")
    @Size(max = 254, message = "Contact email must be at most 254 characters")
    private String email;

    @TrimmedSize(min = 5, max = 1000, message = "Shop description must be between 5 and 1000 characters")
    private String shopDescription;

    @Size(max = 10, message = "Maker categories must contain at most 10 tags")
    private List<
            @NotBlank(message = "Maker category tag must not be blank")
            @TrimmedSize(min = 1, max = 40, message = "Maker category tag must be between 1 and 40 characters")
            String> makerCategories;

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
