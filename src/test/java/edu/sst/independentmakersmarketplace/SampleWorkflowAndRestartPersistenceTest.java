package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SampleWorkflowAndRestartPersistenceTest {

    @TempDir
    Path tempDir;

    @Test
    void sampleWorkflowPersistsAcrossApplicationRestart() {
        String dbPath = tempDir.resolve("restart-db").toAbsolutePath().toString();
        String jdbcUrl = "jdbc:h2:file:" + dbPath;

        long sellerId;
        long productId;

        // First application lifecycle: create Clay Studio and Glazed tea mug
        try (ConfigurableApplicationContext firstRun = startApp(jdbcUrl)) {
            int port = getPort(firstRun);
            String baseUrl = "http://localhost:" + port;
            RestTemplate restTemplate = new RestTemplate();

            SellerProfileCreateRequest sellerRequest = new SellerProfileCreateRequest();
            sellerRequest.setShopName("Clay Studio");
            sellerRequest.setEmail("clay@example.test");
            sellerRequest.setShopDescription("Makes ceramic kitchenware");
            sellerRequest.setMakerCategories(List.of("ceramics"));

            ResponseEntity<SellerProfileResponse> createdSeller = restTemplate.postForEntity(
                    baseUrl + "/api/profiles",
                    sellerRequest,
                    SellerProfileResponse.class
            );
            assertThat(createdSeller.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(createdSeller.getBody()).isNotNull();
            sellerId = createdSeller.getBody().getId();

            ProductCreateRequest productRequest = new ProductCreateRequest();
            productRequest.setName("Glazed tea mug");
            productRequest.setDescription("Handmade blue stoneware mug");
            productRequest.setCategoryTags(List.of("drinkware"));
            productRequest.setOwnerId(sellerId);

            ResponseEntity<ProductResponse> createdProduct = restTemplate.postForEntity(
                    baseUrl + "/api/listings",
                    productRequest,
                    ProductResponse.class
            );
            assertThat(createdProduct.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(createdProduct.getBody()).isNotNull();
            productId = createdProduct.getBody().getId();
        }

        // Second application lifecycle (after restart): verify records and lookups survived
        try (ConfigurableApplicationContext secondRun = startApp(jdbcUrl)) {
            int port = getPort(secondRun);
            String baseUrl = "http://localhost:" + port;
            RestTemplate restTemplate = new RestTemplate();

            ResponseEntity<SellerProfileResponse> fetchedSeller = restTemplate.getForEntity(
                    baseUrl + "/api/profiles/" + sellerId,
                    SellerProfileResponse.class
            );
            assertThat(fetchedSeller.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(fetchedSeller.getBody()).isNotNull();
            assertThat(fetchedSeller.getBody().getShopName()).isEqualTo("Clay Studio");
            assertThat(fetchedSeller.getBody().getEmail()).isEqualTo("clay@example.test");
            assertThat(fetchedSeller.getBody().getShopDescription()).isEqualTo("Makes ceramic kitchenware");
            assertThat(fetchedSeller.getBody().getMakerCategories()).containsExactly("ceramics");

            ResponseEntity<ProductResponse> fetchedProduct = restTemplate.getForEntity(
                    baseUrl + "/api/listings/" + productId,
                    ProductResponse.class
            );
            assertThat(fetchedProduct.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(fetchedProduct.getBody()).isNotNull();
            assertThat(fetchedProduct.getBody().getName()).isEqualTo("Glazed tea mug");
            assertThat(fetchedProduct.getBody().getDescription()).isEqualTo("Handmade blue stoneware mug");
            assertThat(fetchedProduct.getBody().getCategoryTags()).containsExactly("drinkware");
            assertThat(fetchedProduct.getBody().getOwnerId()).isEqualTo(sellerId);

            ResponseEntity<SellerProfilePageResponse> sellersByTag = restTemplate.getForEntity(
                    baseUrl + "/api/profiles/search?tag=ceramics",
                    SellerProfilePageResponse.class
            );
            assertThat(sellersByTag.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(sellersByTag.getBody()).isNotNull();
            assertThat(sellersByTag.getBody().getContent()).hasSize(1);
            assertThat(sellersByTag.getBody().getContent().get(0).getId()).isEqualTo(sellerId);

            ResponseEntity<ProductPageResponse> productsByTag = restTemplate.getForEntity(
                    baseUrl + "/api/listings/search?tag=drinkware",
                    ProductPageResponse.class
            );
            assertThat(productsByTag.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(productsByTag.getBody()).isNotNull();
            assertThat(productsByTag.getBody().getContent()).hasSize(1);
            assertThat(productsByTag.getBody().getContent().get(0).getId()).isEqualTo(productId);

            ResponseEntity<ProductPageResponse> productsByOwner = restTemplate.getForEntity(
                    baseUrl + "/api/listings/by-owner/" + sellerId,
                    ProductPageResponse.class
            );
            assertThat(productsByOwner.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(productsByOwner.getBody()).isNotNull();
            assertThat(productsByOwner.getBody().getContent()).hasSize(1);
            assertThat(productsByOwner.getBody().getContent().get(0).getId()).isEqualTo(productId);
        }
    }

    private ConfigurableApplicationContext startApp(String jdbcUrl) {
        return SpringApplication.run(
                IndependentMakersMarketplaceApplication.class,
                "--server.port=0",
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.jpa.hibernate.ddl-auto=update"
        );
    }

    private int getPort(ConfigurableApplicationContext context) {
        String port = context.getEnvironment().getProperty("local.server.port");
        assertThat(port).isNotNull();
        return Integer.parseInt(port);
    }
}
