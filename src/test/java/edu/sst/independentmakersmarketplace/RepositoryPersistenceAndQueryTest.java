package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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

        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));

        Optional<SellerProfile> emailMatch = sellerProfileRepository.findByEmailIgnoreCase("CLAY@EXAMPLE.TEST");
        assertThat(emailMatch).isPresent();
        assertThat(emailMatch.get().getId()).isEqualTo(seller.getId());

        Page<SellerProfile> sellerTagMatches = sellerProfileRepository.findDistinctByTag("CERAMICS", pageable);
        assertThat(sellerTagMatches.getContent()).hasSize(1);
        assertThat(sellerTagMatches.getContent().get(0).getId()).isEqualTo(seller.getId());

        assertThat(sellerProfileRepository.findDistinctByTag("ceramic", pageable).getContent()).isEmpty();

        Page<Product> productTagMatches = productRepository.findDistinctByTag("DrInKwArE", pageable);
        assertThat(productTagMatches.getContent()).hasSize(1);
        assertThat(productTagMatches.getContent().get(0).getId()).isEqualTo(mug.getId());

        assertThat(productRepository.findDistinctByTag("drink", pageable).getContent()).isEmpty();

        Page<Product> ownerProducts = productRepository.findByOwner_Id(seller.getId(), pageable);
        assertThat(ownerProducts.getContent()).hasSize(1);
        assertThat(ownerProducts.getContent().get(0).getName()).isEqualTo("Glazed tea mug");
    }
}
