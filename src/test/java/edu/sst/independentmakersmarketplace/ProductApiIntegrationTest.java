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

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProductApiIntegrationTest {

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
    void createFindAllAndFindByIdWorkAndRequireExistingOwner() throws Exception {
        long ownerId = createProfile("Clay Studio", "clay@example.test");

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));

        // Missing owner returns 404
        String missingOwnerBody = """
                {
                  "name": "Glazed tea mug",
                  "description": "Handmade blue stoneware mug",
                  "categoryTags": ["drinkware"],
                  "ownerId": 99999
                }
                """;

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingOwnerBody))
                .andExpect(status().isNotFound());

        // Existing owner succeeds with 201
        String createBody = """
                {
                  "name": "Glazed tea mug",
                  "description": "Handmade blue stoneware mug",
                  "categoryTags": ["drinkware", "stoneware"],
                  "ownerId": %d
                }
                """.formatted(ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.categoryTags", containsInAnyOrder("drinkware", "stoneware")))
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andReturn();

        long productId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(productId));

        mockMvc.perform(get("/api/listings/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.ownerId").value(ownerId));

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void replaceUpdatesFullStatePreservesIdAndVerifiesOwner() throws Exception {
        long owner1 = createProfile("Clay Studio", "clay@example.test");
        long owner2 = createProfile("Stoneware Guild", "guild@example.test");
        long productId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\"]", owner1);

        // Missing owner on replace returns 404
        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated Mug",
                                  "description": "Updated handmade mug",
                                  "categoryTags": ["drinkware"],
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Valid replace updates all fields and preserves generated ID
        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Speckled tea cup",
                                  "description": "Wheel-thrown stoneware cup",
                                  "categoryTags": [],
                                  "ownerId": %d
                                }
                                """.formatted(owner2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Speckled tea cup"))
                .andExpect(jsonPath("$.description").value("Wheel-thrown stoneware cup"))
                .andExpect(jsonPath("$.categoryTags", hasSize(0)))
                .andExpect(jsonPath("$.ownerId").value(owner2));
    }

    @Test
    void patchChangesOnlySuppliedFieldsRejectsExplicitNullAndClearsTagsWithEmptyArray() throws Exception {
        long owner1 = createProfile("Clay Studio", "clay@example.test");
        long owner2 = createProfile("Kiln Works", "kiln@example.test");
        long productId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\", \"handmade\"]", owner1);

        // Patching only name preserves description, categoryTags, and ownerId
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Cobalt glazed tea mug\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.name").value("Cobalt glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.categoryTags", containsInAnyOrder("drinkware", "handmade")))
                .andExpect(jsonPath("$.ownerId").value(owner1));

        // Empty PATCH object is a valid no-op
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cobalt glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.categoryTags", containsInAnyOrder("drinkware", "handmade")));

        // Empty array [] clears categoryTags
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryTags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryTags", hasSize(0)))
                .andExpect(jsonPath("$.ownerId").value(owner1));

        // Explicit null on required details returns 400 and preserves stored data
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryTags\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryTags\": [\"\"]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cobalt glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"));

        // Unknown ownerId on patch returns 404; valid ownerId updates owner
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": 99999}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\": %d}".formatted(owner2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerId").value(owner2));
    }

    @Test
    void searchByTagAndOwnerLookupWorkAndHandleErrors() throws Exception {
        long clayId = createProfile("Clay Studio", "clay@example.test");
        long emptyOwnerId = createProfile("Empty Shop", "empty@example.test");
        long mugId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", "[\"drinkware\"]", clayId);
        long pitcherId = createProduct("Stoneware pitcher", "Tall pouring pitcher", "[\"drinkware\", \"serving\"]", clayId);

        // Mixed-case complete tag search
        mockMvc.perform(get("/api/listings/search").param("tag", "DrInKwArE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].id", containsInAnyOrder((int) mugId, (int) pitcherId)));

        // Partial tag must NOT match
        mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Unmatched tag returns 200 empty array
        mockMvc.perform(get("/api/listings/search").param("tag", "lighting"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Blank or missing tag parameter returns 400
        mockMvc.perform(get("/api/listings/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest());

        // Existing owner lookup with products
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", clayId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].id", containsInAnyOrder((int) mugId, (int) pitcherId)));

        // Existing owner with no products returns 200 empty array
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptyOwnerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Unknown owner lookup returns 404
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
                .andExpect(status().isNotFound());

        // Invalid create payload returns 400
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"ownerId\": %d}".formatted(clayId)))
                .andExpect(status().isBadRequest());
    }

    private long createProfile(String shopName, String email) throws Exception {
        String body = """
                {
                  "shopName": "%s",
                  "email": "%s",
                  "shopDescription": "Test shop",
                  "makerCategories": ["ceramics"]
                }
                """.formatted(shopName, email);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private long createProduct(String name, String description, String tagsJson, long ownerId) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "description": "%s",
                  "categoryTags": %s,
                  "ownerId": %d
                }
                """.formatted(name, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
