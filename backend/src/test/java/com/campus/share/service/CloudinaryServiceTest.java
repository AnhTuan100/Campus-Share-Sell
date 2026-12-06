package com.campus.share.service;

import com.campus.share.config.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CloudinaryServiceTest {
    private static final String URL = "https://res.cloudinary.com/test/image/upload/v1/photo.png";
    private final CloudinaryUploadClient client = mock(CloudinaryUploadClient.class);
    private final CloudinaryService service = new CloudinaryService(new ImageUploadValidator(), client);
    private MockMultipartFile validFile() throws Exception {
        return new MockMultipartFile("anh", "../../private.png", "image/png", ImageUploadValidatorTest.image("png", 3, 2));
    }
    private void expectStatus(HttpStatus status, org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                error -> assertThat(error.getStatusCode()).isEqualTo(status));
    }
    @Test void invalidContentNeverCallsTheProvider() {
        expectStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE, () -> service.uploadAnh(new MockMultipartFile("anh", "fake.jpg", "image/jpeg", "not-image".getBytes())));
        verifyNoInteractions(client);
    }
    @Test void validImageUsesOnlyVerifiedDataAndReturnsProviderImageUrl() throws Exception {
        when(client.upload(any())).thenReturn((Map) Map.of("secure_url", URL));
        assertThat(service.uploadAnh(validFile())).isEqualTo(URL);
        var argument = org.mockito.ArgumentCaptor.forClass(ImageUploadValidator.ValidatedImage.class);
        verify(client).upload(argument.capture());
        assertThat(argument.getValue().format()).isEqualTo("png");
        assertThat(argument.getValue().width()).isEqualTo(3);
    }
    @ParameterizedTest @ValueSource(strings = {"http://res.cloudinary.com/test/image/upload/a.png", "https://evil.invalid/image/upload/a.png",
            "https://user:secret@res.cloudinary.com/test/image/upload/a.png", "https://res.cloudinary.com/test/raw/upload/a.png",
            "https://res.cloudinary.com/test/image/upload/a.png#fragment", "not a URL",
            "https://res.cloudinary.com/test/image/upload/../../raw/upload/a.png",
            "https://res.cloudinary.com/test/image/upload/%2e%2e/raw/a.png",
            "https://res.cloudinary.com/test/image/upload/a.svg"})
    void unsafeOrWrongResourceUrlsCannotReachProductStorage(String url) throws Exception {
        when(client.upload(any())).thenReturn((Map) Map.of("secure_url", url));
        expectStatus(HttpStatus.BAD_GATEWAY, () -> service.uploadAnh(validFile()));
    }
    @Test void emptyErrorOrMalformedResponsesAreRejected() throws Exception {
        for (Map<?, ?> result : java.util.Arrays.asList(null, Map.of(), Map.of("secure_url", 123), Map.of("error", "private", "secure_url", URL))) {
            when(client.upload(any())).thenReturn((Map) result);
            expectStatus(HttpStatus.BAD_GATEWAY, () -> service.uploadAnh(validFile()));
        }
    }
    @Test void transportAndSdkFailuresAreSafeAndDoNotLeakPermits() throws Exception {
        when(client.upload(any())).thenThrow(new IOException("secret-signature=do-not-log"))
                .thenThrow(new RuntimeException("private-provider-response"))
                .thenThrow(new RuntimeException(new SocketTimeoutException("private-address")))
                .thenReturn((Map) Map.of("secure_url", URL));
        expectStatus(HttpStatus.BAD_GATEWAY, () -> service.uploadAnh(validFile()));
        expectStatus(HttpStatus.BAD_GATEWAY, () -> service.uploadAnh(validFile()));
        expectStatus(HttpStatus.GATEWAY_TIMEOUT, () -> service.uploadAnh(validFile()));
        assertThat(service.uploadAnh(validFile())).isEqualTo(URL);
    }
    @Test void providerDetailsAreNotReturnedByTheHttpErrorHandler() throws Exception {
        when(client.upload(any())).thenThrow(new IOException("secret-signature-and-private-provider-body"));
        var mvc = MockMvcBuilders.standaloneSetup(new Probe(service)).setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(multipart("/upload-test").file(validFile())).andExpect(status().isBadGateway())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("secret-signature"))))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
    @Test void concurrentUploadsHaveBoundedNonblockingAdmission() throws Exception {
        var entered = new CountDownLatch(2); var release = new CountDownLatch(1);
        when(client.upload(any())).thenAnswer(call -> {
            entered.countDown(); if (!release.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Test release timed out");
            return Map.of("secure_url", URL);
        });
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> service.uploadAnh(validFile()));
            var second = executor.submit(() -> service.uploadAnh(validFile()));
            try {
                assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();
                expectStatus(HttpStatus.SERVICE_UNAVAILABLE, () -> service.uploadAnh(validFile()));
            } finally { release.countDown(); }
            assertThat(first.get(5, TimeUnit.SECONDS)).isEqualTo(URL);
            assertThat(second.get(5, TimeUnit.SECONDS)).isEqualTo(URL);
        }
    }
    @RestController @org.springframework.boot.test.context.TestComponent static class Probe {
        private final CloudinaryService service;
        Probe(CloudinaryService service) { this.service = service; }
        @PostMapping("/upload-test") String upload(@RequestPart("anh") org.springframework.web.multipart.MultipartFile image) {
            return service.uploadAnh(image);
        }
    }
}
