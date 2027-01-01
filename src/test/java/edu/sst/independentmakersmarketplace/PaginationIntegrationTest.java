package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaginationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerProfileRepository sellerProfileRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        sellerProfileRepository.deleteAll();
    }

    @Test
    void emptyDatabaseAndEmptySearchReturn200WithExactMetadata() throws Exception {
        for (String path : List.of("/api/profiles", "/api/listings")) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(0)))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.totalPages").value(0))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }

        // Even when page > 0 with 0 matching records, first and last must both be true
        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/listings/search").param("tag", "ceramics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void paginatesSellerProfilesFindAllAndTagSearchWithAscendingIdOrderAndDistinctCount() throws Exception {
        List<Long> allSellerIds = new ArrayList<>();
        List<Long> ceramicSellerIds = new ArrayList<>();

        for (int i = 1; i <= 12; i++) {
            List<String> tags = i % 2 == 0
                    ? List.of("ceramics", "pottery")
                    : List.of("woodwork");
            long id = createSeller("Studio " + i, "studio" + i + "@example.test", tags);
            allSellerIds.add(id);
            if (i % 2 == 0) {
                ceramicSellerIds.add(id);
            }
        }

        // Default page=0, size=10 on 12 sellers
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].id").value(allSellerIds.get(0)))
                .andExpect(jsonPath("$.content[9].id").value(allSellerIds.get(9)));

        // Custom page & size: first, middle, last, out-of-range
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].id").value(allSellerIds.get(4)));

        mockMvc.perform(get("/api/profiles").param("page", "2").param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[3].id").value(allSellerIds.get(11)));

        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page").value(5))
                .andExpect(jsonPath("$.size").value(4))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // Tag search filters in DB before pagination (6 matching sellers out of 12), no duplicates
        MvcResult page0Result = mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "CeRaMiCs")
                        .param("page", "0")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].id").value(ceramicSellerIds.get(0)))
                .andExpect(jsonPath("$.content[3].id").value(ceramicSellerIds.get(3)))
                .andReturn();

        MvcResult page1Result = mockMvc.perform(get("/api/profiles/search")
                        .param("tag", "ceramics")
                        .param("page", "1")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].id").value(ceramicSellerIds.get(4)))
                .andExpect(jsonPath("$.content[1].id").value(ceramicSellerIds.get(5)))
                .andReturn();

        List<Long> returnedIds = new ArrayList<>();
        for (JsonNode node : objectMapper.readTree(page0Result.getResponse().getContentAsString()).get("content")) {
            returnedIds.add(node.get("id").asLong());
        }
        for (JsonNode node : objectMapper.readTree(page1Result.getResponse().getContentAsString()).get("content")) {
            returnedIds.add(node.get("id").asLong());
        }
        assertThat(returnedIds).containsExactlyElementsOf(ceramicSellerIds);
    }

    @Test
    void paginatesProductsFindAllTagSearchAndOwnerLookupWithValidationAnd404() throws Exception {
        long owner1 = createSeller("Clay Studio", "clay@example.test", List.of("ceramics"));
        long owner2 = createSeller("Timber Works", "timber@example.test", List.of("woodwork"));

        List<Long> owner1Products = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            owner1Products.add(createProduct("Ceramic Item " + i, "Handmade ceramic piece " + i,
                    List.of("ceramics", "handmade"), owner1));
        }
        for (int i = 1; i <= 4; i++) {
            createProduct("Wooden Bowl " + i, "Carved oak bowl " + i, List.of("woodwork"), owner2);
        }

        // Default page=0, size=10 on 11 products
        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Product tag search across pages (7 matching out of 11)
        mockMvc.perform(get("/api/listings/search").param("tag", "CERAMICS").param("page", "1").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].id").value(owner1Products.get(3)))
                .andExpect(jsonPath("$.content[2].id").value(owner1Products.get(5)));

        // Owner-specific pagination (page 0, 1, 2, out-of-range)
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1).param("page", "0").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1).param("page", "2").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].id").value(owner1Products.get(6)));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1).param("page", "4").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // Invalid page, size, owner ID -> 400; missing owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1).param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1).param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", owner1).param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/99999")).andExpect(status().isNotFound());
    }

    private long createSeller(String shopName, String email, List<String> categories) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shopName", shopName,
                                "email", email,
                                "shopDescription", "Handmade artisan studio",
                                "makerCategories", categories
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createProduct(String name, String description, List<String> tags, long ownerId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "description", description,
                                "categoryTags", tags,
                                "ownerId", ownerId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
