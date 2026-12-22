package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class RepositoryPersistenceAndQueryTest {

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void repositoryQueriesMatchRequirements() {
        SellerProfile seller = new SellerProfile();
        seller.setShopName("Clay Studio");
        seller.setEmail("clay@example.test");
        seller.setShopDescription("Makes ceramic kitchenware");
        seller.setMakerCategories(Set.of("ceramics", "kitchenware"));
        seller = sellerProfileRepository.saveAndFlush(seller);

        Product mug = new Product();
        mug.setName("Glazed tea mug");
        mug.setDescription("Handmade blue stoneware mug");
        mug.setCategoryTags(Set.of("drinkware", "stoneware"));
        mug.setOwner(seller);
        mug = productRepository.saveAndFlush(mug);

        Optional<SellerProfile> emailMatch = sellerProfileRepository.findByEmailIgnoreCase("CLAY@EXAMPLE.TEST");
        assertThat(emailMatch).isPresent();
        assertThat(emailMatch.get().getId()).isEqualTo(seller.getId());

        List<SellerProfile> sellerTagMatches = sellerProfileRepository.findDistinctByTag("CERAMICS");
        assertThat(sellerTagMatches).hasSize(1);
        assertThat(sellerTagMatches.get(0).getId()).isEqualTo(seller.getId());

        assertThat(sellerProfileRepository.findDistinctByTag("ceramic")).isEmpty();

        List<Product> productTagMatches = productRepository.findDistinctByTag("DrInKwArE");
        assertThat(productTagMatches).hasSize(1);
        assertThat(productTagMatches.get(0).getId()).isEqualTo(mug.getId());

        assertThat(productRepository.findDistinctByTag("drink")).isEmpty();

        List<Product> ownerProducts = productRepository.findByOwner_Id(seller.getId());
        assertThat(ownerProducts).hasSize(1);
        assertThat(ownerProducts.get(0).getName()).isEqualTo("Glazed tea mug");
    }
}
