package com.campus.share.config;

import com.campus.share.controller.SanPhamController;
import com.campus.share.controller.TinNhanController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiErrorHandlingTest {
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        // Binding must reject these requests before any service is invoked.
        mvc = MockMvcBuilders.standaloneSetup(new TinNhanController(null), new SanPhamController(null))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{\"loaiTinNhan\":\"UNKNOWN\"}", "{\"phongChatId\":\"invalid\"}"})
    void malformedMessageBodyIsBadRequest(String body) throws Exception {
        mvc.perform(post("/api/tin-nhan").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void missingMessageBodyIsBadRequest() throws Exception {
        mvc.perform(post("/api/tin-nhan").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void invalidPathParameterIsBadRequest() throws Exception {
        mvc.perform(get("/api/san-pham/not-a-number"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void missingSearchParameterIsBadRequest() throws Exception {
        mvc.perform(get("/api/san-pham/search"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void missingMultipartPartsAreBadRequest() throws Exception {
        mvc.perform(multipart("/api/san-pham"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void unsupportedMethodIs405WithAllowHeader() throws Exception {
        mvc.perform(patch("/api/san-pham"))
                .andExpect(status().isMethodNotAllowed()).andExpect(header().exists("Allow"));
    }

    @Test
    void unsupportedContentTypeIs415() throws Exception {
        mvc.perform(post("/api/tin-nhan").contentType(MediaType.TEXT_PLAIN).content("not-json"))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void oversizedUploadIs413WithoutInternalDetails() {
        var result = new GlobalExceptionHandler().handleOversizedUpload();
        org.assertj.core.api.Assertions.assertThat(result.getStatusCode().value()).isEqualTo(413);
        org.assertj.core.api.Assertions.assertThat(result.getBody()).containsKey("message");
    }
}
