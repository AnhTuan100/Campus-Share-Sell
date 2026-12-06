package com.campus.share.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import jakarta.annotation.PreDestroy;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
public class CloudinaryUploadClient {
    private final String cloudName, apiKey, apiSecret;
    private final int timeoutSeconds;
    private Uploader uploader;
    private PoolingHttpClientConnectionManager connections;
    private boolean closed;

    @Autowired
    public CloudinaryUploadClient(@Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey, @Value("${cloudinary.api-secret:}") String apiSecret,
            @Value("${cloudinary.upload-timeout-seconds:15}") int timeoutSeconds) {
        if (timeoutSeconds < 1 || timeoutSeconds > 60) throw new IllegalArgumentException("Upload timeout must be 1..60 seconds");
        this.cloudName = cloudName; this.apiKey = apiKey; this.apiSecret = apiSecret; this.timeoutSeconds = timeoutSeconds;
    }
    protected Cloudinary createCloudinary() {
        connections = PoolingHttpClientConnectionManagerBuilder.create().setMaxConnTotal(2).setMaxConnPerRoute(2).build();
        var cloudinary = new Cloudinary(Map.of("cloud_name", cloudName, "api_key", apiKey, "api_secret", apiSecret,
                "secure", true, "timeout", timeoutSeconds));
        // SDK Configuration only copies known constructor keys; transport extensions live here.
        cloudinary.config.properties.put("connectionManager", connections);
        return cloudinary;
    }
    private synchronized Uploader uploader() {
        if (closed || cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ lưu ảnh chưa sẵn sàng");
        }
        if (uploader == null) uploader = createCloudinary().uploader();
        return uploader;
    }
    public Map<?, ?> upload(ImageUploadValidator.ValidatedImage image) throws IOException {
        return uploader().upload(image.bytes(), Map.of("resource_type", "image", "folder", "campus-share/san-pham",
                "allowed_formats", List.of("jpg", "png"), "filename", "image." + image.format()));
    }
    @PreDestroy public synchronized void close() {
        closed = true;
        if (connections != null) connections.close();
    }
}
