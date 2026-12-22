package edu.sst.independentmakersmarketplace.dto;

import java.util.List;

public class SellerProfileResponse {

    private Long id;
    private String shopName;
    private String email;
    private String shopDescription;
    private List<String> makerCategories;

    public SellerProfileResponse() {
    }

    public SellerProfileResponse(
            Long id,
            String shopName,
            String email,
            String shopDescription,
            List<String> makerCategories
    ) {
        this.id = id;
        this.shopName = shopName;
        this.email = email;
        this.shopDescription = shopDescription;
        this.makerCategories = makerCategories;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
