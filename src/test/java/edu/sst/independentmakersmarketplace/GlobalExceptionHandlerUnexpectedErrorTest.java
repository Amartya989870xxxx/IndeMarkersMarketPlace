package edu.sst.independentmakersmarketplace;

import edu.sst.independentmakersmarketplace.controller.SellerProfileController;
import edu.sst.independentmakersmarketplace.exception.GlobalExceptionHandler;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SellerProfileController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerUnexpectedErrorTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerProfileService sellerProfileService;

    @Test
    void invalidRequestAndUnexpectedExceptionProduceSafeStandardErrorResponses() throws Exception {
        when(sellerProfileService.findById(1L))
                .thenThrow(new InvalidRequestException("Invalid business parameter"));

        mockMvc.perform(get("/api/profiles/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid business parameter"))
                .andExpect(jsonPath("$.path").value("/api/profiles/1"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)));

        when(sellerProfileService.findById(2L))
                .thenThrow(new IllegalStateException("Secret JDBC connection failure: jdbc:h2:secret_token"));

        mockMvc.perform(get("/api/profiles/2"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/profiles/2"))
                .andExpect(jsonPath("$.errors", aMapWithSize(0)))
                .andExpect(content().string(not(containsString("IllegalStateException"))))
                .andExpect(content().string(not(containsString("secret_token"))))
                .andExpect(content().string(not(containsString("JDBC"))));
    }
}
