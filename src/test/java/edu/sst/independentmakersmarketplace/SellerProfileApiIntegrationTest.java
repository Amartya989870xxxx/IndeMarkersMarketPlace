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
class SellerProfileApiIntegrationTest {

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
    void createFindAllAndFindByIdWorkAndReturnDtoFields() throws Exception {
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));

        String body = """
                {
                  "shopName": "Clay Studio",
                  "email": "clay@example.test",
                  "shopDescription": "Makes ceramic kitchenware",
                  "makerCategories": ["ceramics", "pottery"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.makerCategories", containsInAnyOrder("ceramics", "pottery")))
                .andReturn();

        long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(id));

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.shopName").value("Clay Studio"))
                .andExpect(jsonPath("$.email").value("clay@example.test"));
    }

    @Test
    void duplicateEmailReturns409CaseInsensitivelyOnCreateReplaceAndPatch() throws Exception {
        long firstId = createProfile("Clay Studio", "clay@example.test", "Ceramic kitchenware", "[\"ceramics\"]");
        long secondId = createProfile("Wood Craft", "wood@example.test", "Handcrafted woodwork", "[\"woodwork\"]");

        String duplicateCreate = """
                {
                  "shopName": "Duplicate Shop",
                  "email": "CLAY@EXAMPLE.TEST",
                  "shopDescription": "Other pottery studio",
                  "makerCategories": ["ceramics"]
                }
                """;

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateCreate))
                .andExpect(status().isConflict());

        String conflictingReplace = """
                {
                  "shopName": "Wood Craft",
                  "email": "Clay@Example.Test",
                  "shopDescription": "Updated",
                  "makerCategories": ["woodwork"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictingReplace))
                .andExpect(status().isConflict());

        String conflictingPatch = """
                {
                  "email": "CLAY@example.test"
                }
                """;

        mockMvc.perform(patch("/api/profiles/{id}", secondId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictingPatch))
                .andExpect(status().isConflict());

        // Replacing or patching with own email (even with different case) succeeds
        String sameOwnerReplace = """
                {
                  "shopName": "Clay Studio Renamed",
                  "email": "CLAY@example.test",
                  "shopDescription": "Updated desc",
                  "makerCategories": ["ceramics"]
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sameOwnerReplace))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio Renamed"))
                .andExpect(jsonPath("$.email").value("CLAY@example.test"));
    }

    @Test
    void replaceReplacesFullEditableStateAndPreservesId() throws Exception {
        long id = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\"]");

        String replaceBody = """
                {
                  "shopName": "Clay Collective",
                  "email": "collective@example.test",
                  "shopDescription": "Hand-thrown stoneware studio",
                  "makerCategories": []
                }
                """;

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.shopName").value("Clay Collective"))
                .andExpect(jsonPath("$.email").value("collective@example.test"))
                .andExpect(jsonPath("$.shopDescription").value("Hand-thrown stoneware studio"))
                .andExpect(jsonPath("$.makerCategories", hasSize(0)));
    }

    @Test
    void patchChangesOnlySuppliedFieldsRejectsExplicitNullAndClearsTagsWithEmptyArray() throws Exception {
        long id = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\", \"tableware\"]");

        // Patching only shopName preserves email, shopDescription, makerCategories
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": \"Clay Studio North\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.shopName").value("Clay Studio North"))
                .andExpect(jsonPath("$.email").value("clay@example.test"))
                .andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.makerCategories", containsInAnyOrder("ceramics", "tableware")));

        // Empty PATCH object is a valid no-op
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio North"))
                .andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.makerCategories", containsInAnyOrder("ceramics", "tableware")));

        // Empty array [] clears makerCategories while preserving other fields
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"makerCategories\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio North"))
                .andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"))
                .andExpect(jsonPath("$.makerCategories", hasSize(0)));

        // Explicit null on required details returns 400 Bad Request and leaves stored data unchanged
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopDescription\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"makerCategories\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": \"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"makerCategories\": [\"\"]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Clay Studio North"))
                .andExpect(jsonPath("$.shopDescription").value("Makes ceramic kitchenware"));
    }

    @Test
    void searchByTagIsCompleteCaseInsensitiveAndReturnsEmptyArrayWhenNoMatch() throws Exception {
        long id = createProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "[\"ceramics\", \"tableware\"]");
        createProfile("Linen Loom", "linen@example.test", "Woven goods", "[\"textiles\"]");

        // Mixed-case exact match
        mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(id));

        // Partial/substring tag must NOT match
        mockMvc.perform(get("/api/profiles/search").param("tag", "ceramic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // No match returns 200 with empty array
        mockMvc.perform(get("/api/profiles/search").param("tag", "glassware"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Blank or missing tag parameter returns 400
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidInputAndMissingRecordsReturn400And404() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": \"\", \"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": \"Valid\", \"email\": \"valid@example.test\", \"makerCategories\": [\"\"]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/not-a-number"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/profiles/9999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": "Valid Studio",
                                  "email": "valid@example.test",
                                  "shopDescription": "Valid studio description",
                                  "makerCategories": []
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/profiles/9999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": \"Valid\"}"))
                .andExpect(status().isNotFound());
    }

    private long createProfile(String shopName, String email, String description, String categoriesJson) throws Exception {
        String body = """
                {
                  "shopName": "%s",
                  "email": "%s",
                  "shopDescription": "%s",
                  "makerCategories": %s
                }
                """.formatted(shopName, email, description, categoriesJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
