package com.campus.share.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.mockito.ArgumentCaptor;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CloudinaryUploadClientTest {
    private final ImageUploadValidator.ValidatedImage image = new ImageUploadValidator.ValidatedImage(new byte[]{1, 2}, "png", 1, 1);
    @Test void reusesTheSdkUploaderAndSendsOnlyCanonicalImageOptions() throws Exception {
        var sdk = mock(Uploader.class); var cloud = mock(Cloudinary.class);
        when(cloud.uploader()).thenReturn(sdk);
        var creations = new java.util.concurrent.atomic.AtomicInteger();
        var client = new CloudinaryUploadClient("test-cloud", "test-key", "test-secret", 15) {
            @Override protected Cloudinary createCloudinary() { creations.incrementAndGet(); return cloud; }
        };
        try {
            client.upload(image); client.upload(image);
            assertThat(creations.get()).isEqualTo(1);
            var options = ArgumentCaptor.forClass(Map.class);
            verify(sdk, times(2)).upload(eq(image.bytes()), options.capture());
            assertThat(options.getValue()).containsEntry("resource_type", "image").containsEntry("filename", "image.png")
                    .containsEntry("folder", "campus-share/san-pham");
            assertThat(options.getValue().get("allowed_formats")).isEqualTo(java.util.List.of("jpg", "png"));
        } finally { client.close(); }
        assertThatThrownBy(() -> client.upload(image)).isInstanceOf(ResponseStatusException.class);
    }
    @Test void configurationForwardsBoundedTimeoutAndAnOwnedConnectionPoolWithoutNetwork() {
        var client = new CloudinaryUploadClient("test-cloud", "test-key", "test-secret", 17);
        try {
            var config = client.createCloudinary().config;
            assertThat(config.timeout).isEqualTo(17); assertThat(config.secure).isTrue();
            var manager = (org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager) config.properties.get("connectionManager");
            assertThat(manager.getMaxTotal()).isEqualTo(2); assertThat(manager.getDefaultMaxPerRoute()).isEqualTo(2);
        } finally { client.close(); }
    }
    @Test void invalidTimeoutFailsStartupAndMissingCredentialsFailWithoutARequest() {
        for (int timeout : new int[]{0, -1, 61}) {
            assertThatIllegalArgumentException().isThrownBy(() -> new CloudinaryUploadClient("", "", "", timeout));
        }
        var client = new CloudinaryUploadClient("", "", "", 15);
        assertThatThrownBy(() -> client.upload(image)).isInstanceOfSatisfying(ResponseStatusException.class,
                exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        client.close();
    }
}
