package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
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

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RequestValidationIntegrationTest {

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
    void validatesSellerProfileCreateAndRejectsInvalidFieldsWithoutPersisting() throws Exception {
        // Valid seller creation (with whitespace-padded boundaries that are valid after trimming)
        String validPayload = objectMapper.writeValueAsString(Map.of(
                "shopName", "   " + "A".repeat(100) + "   ",
                "email", "clay@example.test",
                "shopDescription", "  " + "D".repeat(5) + "  ",
                "makerCategories", List.of("  " + "T".repeat(40) + "  ")
        ));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shopName").value("A".repeat(100)))
                .andExpect(jsonPath("$.shopDescription").value("D".repeat(5)))
                .andExpect(jsonPath("$.makerCategories[0]").value("T".repeat(40)));

        long countAfterValid = sellerProfileRepository.count();

        // Blank shop name
        postProfileExpect400(Map.of(
                "shopName", "   ",
                "email", "a@example.test",
                "shopDescription", "Valid description",
                "makerCategories", List.of()
        ));

        // Shop name below minimum length after trimming (3 chars raw, 1 char trimmed)
        postProfileExpect400(Map.of(
                "shopName", " A ",
                "email", "b@example.test",
                "shopDescription", "Valid description",
                "makerCategories", List.of()
        ));

        // Shop name above maximum length (101 chars)
        postProfileExpect400(Map.of(
                "shopName", "A".repeat(101),
                "email", "c@example.test",
                "shopDescription", "Valid description",
                "makerCategories", List.of()
        ));

        // Invalid email and email > 254 chars
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "not-an-email",
                "shopDescription", "Valid description",
                "makerCategories", List.of()
        ));
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "a".repeat(243) + "@example.com",
                "shopDescription", "Valid description",
                "makerCategories", List.of()
        ));

        // Invalid description: blank, < 5 trimmed ("  abcd  "), > 1000 trimmed
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "d@example.test",
                "shopDescription", "   ",
                "makerCategories", List.of()
        ));
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "e@example.test",
                "shopDescription", "  abcd  ",
                "makerCategories", List.of()
        ));
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "f@example.test",
                "shopDescription", "D".repeat(1001),
                "makerCategories", List.of()
        ));

        // Invalid tags: missing array, > 10 tags, blank tag, tag > 40 chars
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "g@example.test",
                "shopDescription", "Valid description"
        ));
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "h@example.test",
                "shopDescription", "Valid description",
                "makerCategories", List.of("t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8", "t9", "t10", "t11")
        ));
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "i@example.test",
                "shopDescription", "Valid description",
                "makerCategories", List.of("   ")
        ));
        postProfileExpect400(Map.of(
                "shopName", "Valid Shop",
                "email", "j@example.test",
                "shopDescription", "Valid description",
                "makerCategories", List.of("T".repeat(41))
        ));

        assertThat(sellerProfileRepository.count()).isEqualTo(countAfterValid);
    }

    @Test
    void validatesProductCreatePutAndPatchAndPreservesStoredDataOnFailure() throws Exception {
        long ownerId = createValidSeller("Clay Studio", "clay@example.test");

        // Valid product creation
        MvcResult created = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Glazed tea mug",
                                "description", "Handmade blue stoneware mug",
                                "categoryTags", List.of("ceramics", "drinkware"),
                                "ownerId", ownerId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long productId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Missing ownerId and non-positive ownerId rejected
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bowl",
                                "description", "Stoneware bowl",
                                "categoryTags", List.of("ceramics")
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bowl",
                                "description", "Stoneware bowl",
                                "categoryTags", List.of("ceramics"),
                                "ownerId", 0
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bowl",
                                "description", "Stoneware bowl",
                                "categoryTags", List.of("ceramics"),
                                "ownerId", -5
                        ))))
                .andExpect(status().isBadRequest());

        assertThat(productRepository.count()).isEqualTo(1L);

        // Invalid PUT rejected without modifying product
        mockMvc.perform(put("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", " X ",
                                "description", "Short",
                                "categoryTags", List.of(),
                                "ownerId", ownerId
                        ))))
                .andExpect(status().isBadRequest());

        // Invalid PATCH values and explicit nulls rejected without modifying product
        List<String> invalidPatches = List.of(
                "{\"name\": \" X \"}",
                "{\"name\": null}",
                "{\"description\": \"abc\"}",
                "{\"description\": null}",
                "{\"categoryTags\": null}",
                "{\"categoryTags\": [\"   \"]}",
                "{\"categoryTags\": [\"" + "T".repeat(41) + "\"]}",
                "{\"ownerId\": null}",
                "{\"ownerId\": 0}"
        );
        for (String invalidPatch : invalidPatches) {
            mockMvc.perform(patch("/api/listings/{id}", productId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidPatch))
                    .andExpect(status().isBadRequest());
        }

        // Verify stored product remained completely untouched
        Product untouched = productRepository.findById(productId).orElseThrow();
        assertThat(untouched.getName()).isEqualTo("Glazed tea mug");
        assertThat(untouched.getDescription()).isEqualTo("Handmade blue stoneware mug");
        assertThat(untouched.getOwner().getId()).isEqualTo(ownerId);

        // Empty PATCH object is a valid no-op
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.categoryTags.length()").value(2));

        // Empty tag array in PATCH clears tags while preserving omitted fields
        mockMvc.perform(patch("/api/listings/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryTags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Glazed tea mug"))
                .andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
                .andExpect(jsonPath("$.categoryTags.length()").value(0));
    }

    @Test
    void validatesSellerPatchRulesAndPreservesStoredDataOnFailure() throws Exception {
        long sellerId = createValidSeller("Clay Studio", "clay@example.test");

        List<String> invalidPatches = List.of(
                "{\"shopName\": \" A \"}",
                "{\"shopName\": null}",
                "{\"email\": \"\"}",
                "{\"email\": \"bad\"}",
                "{\"email\": null}",
                "{\"shopDescription\": \"abcd\"}",
                "{\"shopDescription\": null}",
                "{\"makerCategories\": null}",
                "{\"makerCategories\": [\"   \"]}",
                "{\"makerCategories\": [\"t1\",\"t2\",\"t3\",\"t4\",\"t5\",\"t6\",\"t7\",\"t8\",\"t9\",\"t10\",\"t11\"]}"
        );
        for (String body : invalidPatches) {
            mockMvc.perform(patch("/api/profiles/{id}", sellerId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        SellerProfile stored = sellerProfileRepository.findById(sellerId).orElseThrow();
        assertThat(stored.getShopName()).isEqualTo("Clay Studio");
        assertThat(stored.getEmail()).isEqualTo("clay@example.test");
    }

    @Test
    void validatesRouteIdsSearchTagAndPaginationParameters() throws Exception {
        // Non-positive route IDs
        mockMvc.perform(get("/api/profiles/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/-1")).andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/profiles/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/profiles/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/-3")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/-2")).andExpect(status().isBadRequest());

        // Invalid search tag (missing, blank, > 40 trimmed)
        mockMvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", "   ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles/search").param("tag", "T".repeat(41))).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/search")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "   ")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search").param("tag", "T".repeat(41))).andExpect(status().isBadRequest());

        // Valid 40-char tag padded with whitespace succeeds
        mockMvc.perform(get("/api/profiles/search").param("tag", "  " + "T".repeat(40) + "  "))
                .andExpect(status().isOk());

        // Invalid page and size parameters
        mockMvc.perform(get("/api/profiles").param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles").param("size", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles").param("size", "101")).andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings").param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings").param("size", "0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings").param("size", "101")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/1").param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/by-owner/1").param("size", "101")).andExpect(status().isBadRequest());
    }

    private void postProfileExpect400(Map<String, Object> body) throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    private long createValidSeller(String shopName, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shopName", shopName,
                                "email", email,
                                "shopDescription", "Handmade ceramic pottery studio",
                                "makerCategories", List.of("ceramics")
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
