package com.campus.share.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.net.URI;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeoutException;

@Service
public class CloudinaryService {
    private final ImageUploadValidator validator;
    private final CloudinaryUploadClient client;
    private final Semaphore slots = new Semaphore(2);

    public CloudinaryService(ImageUploadValidator validator, CloudinaryUploadClient client) {
        this.validator = validator; this.client = client;
    }
    public String uploadAnh(MultipartFile file) {
        if (!slots.tryAcquire()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ lưu ảnh đang bận");
        try {
            var image = validator.validate(file);
            final java.util.Map<?, ?> result;
            try { result = client.upload(image); }
            catch (ResponseStatusException exception) { throw exception; }
            catch (IOException | RuntimeException exception) {
                throw new ResponseStatusException(isTimeout(exception) ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.BAD_GATEWAY,
                        "Không tải được ảnh lên dịch vụ lưu trữ");
            }
            if (result == null || result.containsKey("error") || !(result.get("secure_url") instanceof String url)
                    || !validDeliveryUrl(url)) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Dịch vụ lưu ảnh trả kết quả không hợp lệ");
            }
            return url;
        } finally { slots.release(); }
    }
    private static boolean isTimeout(Throwable exception) {
        Throwable cause = exception;
        for (int depth = 0; depth < 16 && cause != null; depth++) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException
                    || cause instanceof TimeoutException
                    || cause instanceof org.apache.hc.core5.http.ConnectionRequestTimeoutException) return true;
            if (cause.getCause() == cause) break;
            cause = cause.getCause();
        }
        return false;
    }
    private static boolean validDeliveryUrl(String url) {
        if (url.length() > 255) return false; // Existing product column is varchar(255).
        try {
            URI uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && "res.cloudinary.com".equalsIgnoreCase(uri.getHost())
                    && uri.getUserInfo() == null && uri.getRawFragment() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443)
                    && uri.getRawPath() != null && !uri.getRawPath().contains("%")
                    && uri.getRawPath().equals(uri.normalize().getRawPath())
                    && uri.getRawPath().matches("/[^/]+/image/upload/.+\\.(?:jpg|jpeg|png)");
        } catch (IllegalArgumentException exception) { return false; }
    }
}
