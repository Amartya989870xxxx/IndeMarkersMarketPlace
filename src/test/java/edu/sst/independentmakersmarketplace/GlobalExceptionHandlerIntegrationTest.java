package edu.sst.independentmakersmarketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import jakarta.validation.Validation;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GlobalExceptionHandlerIntegrationTest {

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
    void handlesNotFoundDuplicateEmailAndValidationErrorsWithStandardErrorResponse() throws Exception {
        // Missing seller profile -> 404
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/profiles/99999"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));

        // Missing product -> 404
        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/listings/99999"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));

        // Missing owner -> 404
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/listings/by-owner/99999"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));

        // Body validation -> 400 with field details
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "shopName": " ",
                                  "email": "invalid",
                                  "shopDescription": "abc",
                                  "makerCategories": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors.shopName").isNotEmpty())
                .andExpect(jsonPath("$.errors.email").isNotEmpty())
                .andExpect(jsonPath("$.errors.shopDescription").isNotEmpty());

        // Parameter validation -> 400 with parameter details
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/profiles/search"))
                .andExpect(jsonPath("$.errors.tag").isNotEmpty());

        mockMvc.perform(get("/api/listings").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.size").isNotEmpty());

        // Duplicate email -> 409
        String validSeller = objectMapper.writeValueAsString(Map.of(
                "shopName", "Clay Studio",
                "email", "clay@example.test",
                "shopDescription", "Handmade ceramic pottery",
                "makerCategories", List.of("ceramics")
        ));
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSeller))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "shopName", "Another Clay",
                                "email", "CLAY@EXAMPLE.TEST",
                                "shopDescription", "Another pottery studio",
                                "makerCategories", List.of("ceramics")
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)))
                .andExpect(jsonPath("$.message", not(containsString("SQL"))));

        assertThat(sellerProfileRepository.count()).isEqualTo(1L);
    }

    @Test
    void handlesMalformedRequestsAndPreservesFramework405And415Statuses() throws Exception {
        // Malformed JSON -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shopName\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));

        // Wrong parameter type -> 400
        mockMvc.perform(get("/api/profiles/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles/not-a-number"))
                .andExpect(jsonPath("$.errors.id").isNotEmpty());

        // Missing mandatory query parameter -> 400
        mockMvc.perform(get("/api/listings/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/listings/search"))
                .andExpect(jsonPath("$.errors.tag").isNotEmpty());

        // Wrong HTTP method -> 405 Method Not Allowed
        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.path").value("/api/profiles/1"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));

        // Unsupported media type -> 415 Unsupported Media Type
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.path").value("/api/profiles"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));
    }

    @Test
    void translatesOnlyEmailUniqueConstraintViolationAndNotUnrelatedDatabaseConstraints() {
        SellerProfileRepository mockRepo = Mockito.mock(SellerProfileRepository.class);
        SellerProfileService service = new SellerProfileService(
                mockRepo,
                Validation.buildDefaultValidatorFactory().getValidator()
        );

        SellerProfileCreateRequest req = new SellerProfileCreateRequest();
        req.setShopName("Clay Studio");
        req.setEmail("clay@example.test");
        req.setShopDescription("Ceramic kitchenware");
        req.setMakerCategories(List.of("ceramics"));

        when(mockRepo.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.empty());

        // Email unique constraint violation -> translated to DuplicateSellerProfileEmailException
        SQLException emailSqlEx = new SQLException(
                "Unique index or primary key violation: \"UK_SELLER_PROFILES_EMAIL ON PUBLIC.SELLER_PROFILES(EMAIL)\"",
                "23505"
        );
        DataIntegrityViolationException emailConflict = new DataIntegrityViolationException(
                "could not execute statement",
                new ConstraintViolationException("unique email", emailSqlEx, "uk_seller_profiles_email")
        );
        when(mockRepo.saveAndFlush(any(SellerProfile.class))).thenThrow(emailConflict);

        assertThatThrownBy(() -> service.create(req))
                .isInstanceOf(DuplicateSellerProfileEmailException.class);

        // Unrelated DB constraint violation -> NOT misclassified as DuplicateSellerProfileEmailException
        SQLException unrelatedSqlEx = new SQLException("NULL not allowed for column \"SHOP_NAME\"", "23502");
        DataIntegrityViolationException unrelatedConflict = new DataIntegrityViolationException(
                "could not execute statement",
                new ConstraintViolationException("not null", unrelatedSqlEx, "nn_shop_name")
        );
        when(mockRepo.saveAndFlush(any(SellerProfile.class))).thenThrow(unrelatedConflict);

        assertThatThrownBy(() -> service.create(req))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
