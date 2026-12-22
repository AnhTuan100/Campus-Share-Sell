package com.campus.share.service;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.IIOImage;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;

@Component
public class ImageUploadValidator {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
    public static final int MAX_SIDE = 8192;
    public static final long MAX_PIXELS = 16_000_000;
    public record ValidatedImage(byte[] bytes, String format, int width, int height) {}
    public ValidatedImage validate(MultipartFile file) {
        if (file == null || file.isEmpty()) throw invalid(HttpStatus.BAD_REQUEST, "Vui lòng chọn ảnh sản phẩm");
        if (file.getSize() > MAX_BYTES) throw invalid(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh tối đa 5 MB");
        final byte[] bytes;
        try (var stream = file.getInputStream()) { bytes = stream.readNBytes(MAX_BYTES + 1); }
        catch (IOException exception) { throw invalid(HttpStatus.BAD_REQUEST, "Không đọc được dữ liệu ảnh"); }
        if (bytes.length > MAX_BYTES) throw invalid(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh tối đa 5 MB");
        if (bytes.length == 0) throw invalid(HttpStatus.BAD_REQUEST, "Ảnh không có dữ liệu");
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Chỉ hỗ trợ ảnh JPEG hoặc PNG");
            ImageReader reader = readers.next();
            BufferedImage decoded = null;
            try {
                String format = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "jpeg", "jpg" -> "jpg";
                    case "png" -> "png";
                    default -> throw invalid(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Chỉ hỗ trợ ảnh JPEG hoặc PNG");
                };
                if (format.equals("png")) validatePngContainer(bytes);
                var warned = new AtomicBoolean();
                reader.addIIOReadWarningListener((source, warning) -> warned.set(true));
                reader.setInput(input, true, true); // Ignore metadata; never use ImageIO's disk-cache factory.
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width <= 0 || height <= 0) throw invalid(HttpStatus.BAD_REQUEST, "Kích thước ảnh không hợp lệ");
                if (width > MAX_SIDE || height > MAX_SIDE || (long) width * height > MAX_PIXELS) {
                    throw invalid(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh tối đa 8192 px mỗi chiều và 16 triệu pixel");
                }
                decoded = reader.read(0);
                if (decoded == null || warned.get()) throw invalid(HttpStatus.BAD_REQUEST, "Ảnh bị lỗi hoặc không đầy đủ");
                return new ValidatedImage(stripMetadata(decoded, format), format, width, height);
            } finally {
                if (decoded != null) decoded.flush();
                reader.dispose();
            }
        } catch (ResponseStatusException exception) { throw exception; }
        catch (IOException | RuntimeException exception) {
            throw invalid(HttpStatus.BAD_REQUEST, "Ảnh bị lỗi hoặc không đầy đủ");
        }
    }
    private static byte[] stripMetadata(BufferedImage decoded, String format) throws IOException {
        var writers = ImageIO.getImageWritersByFormatName(format);
        if (!writers.hasNext()) throw invalid(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Không thể xử lý định dạng ảnh");
        var writer = writers.next();
        try (var output = new ByteArrayOutputStream(); var imageOutput = new MemoryCacheImageOutputStream(output)) {
            writer.setOutput(imageOutput);
            writer.write(null, new IIOImage(decoded, null, null), writer.getDefaultWriteParam());
            imageOutput.flush();
            byte[] cleaned = output.toByteArray();
            if (cleaned.length > MAX_BYTES) throw invalid(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh sau xử lý vượt quá 5 MB");
            return cleaned;
        } finally { writer.dispose(); }
    }
    private static void validatePngContainer(byte[] bytes) {
        int offset = 8; // Signature was recognized by the ImageIO reader.
        var crc = new CRC32();
        while (offset + 12 <= bytes.length) {
            long length = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset, 4).getInt());
            if (length > bytes.length - offset - 12) break;
            int size = (int) length;
            String type = new String(bytes, offset + 4, 4, StandardCharsets.US_ASCII);
            crc.reset(); crc.update(bytes, offset + 4, size + 4);
            long expected = Integer.toUnsignedLong(ByteBuffer.wrap(bytes, offset + 8 + size, 4).getInt());
            if (crc.getValue() != expected) throw invalid(HttpStatus.BAD_REQUEST, "Ảnh PNG bị lỗi");
            if (type.equals("acTL") || type.equals("fcTL") || type.equals("fdAT")) {
                throw invalid(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Không hỗ trợ ảnh PNG động");
            }
            if (type.equals("IEND")) {
                if (size == 0 && offset + 12 == bytes.length) return;
                break;
            }
            offset += size + 12;
        }
        throw invalid(HttpStatus.BAD_REQUEST, "Ảnh PNG bị lỗi hoặc không đầy đủ");
    }
    private static ResponseStatusException invalid(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
