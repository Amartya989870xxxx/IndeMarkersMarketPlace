package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "seller_profiles")
public class SellerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String shopName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(length = 2000)
    private String shopDescription;

    @ElementCollection
    @CollectionTable(
            name = "seller_profile_maker_categories",
            joinColumns = @JoinColumn(name = "seller_profile_id")
    )
    @Column(name = "category", nullable = false)
    private Set<String> makerCategories = new LinkedHashSet<>();

    public SellerProfile() {
    }

    public Long getId() {
        return id;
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

    public Set<String> getMakerCategories() {
        return makerCategories;
    }

    public void setMakerCategories(Set<String> makerCategories) {
        this.makerCategories.clear();
        if (makerCategories != null) {
            this.makerCategories.addAll(makerCategories);
        }
    }
}
