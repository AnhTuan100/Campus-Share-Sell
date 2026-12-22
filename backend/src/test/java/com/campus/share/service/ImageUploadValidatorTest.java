package com.campus.share.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import static org.assertj.core.api.Assertions.*;

class ImageUploadValidatorTest {
    static byte[] image(String format, int width, int height) throws Exception {
        var buffer = new ByteArrayOutputStream();
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        try { assertThat(ImageIO.write(image, format, buffer)).isTrue(); return buffer.toByteArray(); }
        finally { image.flush(); }
    }
    private final ImageUploadValidator validator = new ImageUploadValidator();
    static byte[] pngWithChunk(String type, byte[] payload) throws Exception {
        byte[] png = image("png", 2, 2);
        var buffer = new ByteArrayOutputStream();
        var output = new java.io.DataOutputStream(buffer);
        output.write(png, 0, 33); // After signature + IHDR.
        output.writeInt(payload.length); output.writeBytes(type); output.write(payload);
        var crc = new java.util.zip.CRC32();
        crc.update(type.getBytes(java.nio.charset.StandardCharsets.US_ASCII)); crc.update(payload);
        output.writeInt((int) crc.getValue()); output.write(png, 33, png.length - 33);
        return buffer.toByteArray();
    }
    private void rejected(byte[] bytes, HttpStatus status) {
        assertThatThrownBy(() -> validator.validate(new MockMultipartFile("anh", "claimed.jpg", "image/jpeg", bytes)))
                .isInstanceOfSatisfying(ResponseStatusException.class, error -> assertThat(error.getStatusCode()).isEqualTo(status));
    }
    @Test void verifiesPixelsInsteadOfTrustingFilenameAndDeclaredMime() throws Exception {
        for (String format : Arrays.asList("png", "jpg")) {
            byte[] bytes = image(format, 3, 2);
            var valid = validator.validate(new MockMultipartFile("anh", "../../unsafe.svg", "text/html", bytes));
            assertThat(valid.format()).isEqualTo(format);
            assertThat(ImageIO.read(new java.io.ByteArrayInputStream(valid.bytes()))).isNotNull();
            assertThat(valid.width()).isEqualTo(3); assertThat(valid.height()).isEqualTo(2);
        }
    }
    @Test void rejectsEmptyAndDisguisedDocumentsWithoutDecodingThemAsImages() {
        assertThatThrownBy(() -> validator.validate(null)).isInstanceOf(ResponseStatusException.class);
        rejected(new byte[0], HttpStatus.BAD_REQUEST);
        rejected("<svg xmlns='http://www.w3.org/2000/svg'><script>bad()</script></svg>".getBytes(), HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        rejected("<html>not an image</html>".getBytes(), HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }
    @Test void rejectsActuallyDecodableButUnsupportedGif() throws Exception {
        rejected(image("gif", 2, 2), HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }
    @Test void rejectsTruncatedPngAndJpeg() throws Exception {
        for (String format : Arrays.asList("png", "jpg")) {
            byte[] bytes = image(format, 8, 8);
            rejected(Arrays.copyOf(bytes, bytes.length / 2), HttpStatus.BAD_REQUEST);
        }
    }
    @Test void rejectsMissingPngEndChunkAndCorruptedChunkCrc() throws Exception {
        byte[] png = image("png", 2, 2);
        rejected(Arrays.copyOf(png, png.length - 12), HttpStatus.BAD_REQUEST);
        png[29] ^= 1; // IHDR CRC; dimensions/data still otherwise decodable.
        rejected(png, HttpStatus.BAD_REQUEST);
    }
    @Test void rejectsAnimationControlChunksEvenWithValidCrc() throws Exception {
        rejected(pngWithChunk("acTL", new byte[]{0, 0, 0, 1, 0, 0, 0, 0}), HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }
    @Test void removesClientSuppliedPngMetadataBeforeUpload() throws Exception {
        byte[] marker = "Comment\0private-location-123".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] input = pngWithChunk("tEXt", marker);
        var valid = validator.validate(new MockMultipartFile("anh", "photo.png", "image/png", input));
        assertThat(new String(valid.bytes(), java.nio.charset.StandardCharsets.ISO_8859_1))
                .doesNotContain("private-location-123");
        assertThat(ImageIO.read(new java.io.ByteArrayInputStream(valid.bytes()))).isNotNull();
    }
    @Test void removesClientSuppliedJpegCommentBeforeUpload() throws Exception {
        byte[] jpeg = image("jpg", 2, 2);
        byte[] marker = "private-location-123".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        var output = new ByteArrayOutputStream();
        output.write(jpeg, 0, 2);
        output.write(0xff); output.write(0xfe);
        output.write((marker.length + 2) >>> 8); output.write((marker.length + 2) & 0xff);
        output.write(marker); output.write(jpeg, 2, jpeg.length - 2);
        var valid = validator.validate(new MockMultipartFile("anh", "photo.jpg", "image/jpeg", output.toByteArray()));
        assertThat(new String(valid.bytes(), java.nio.charset.StandardCharsets.ISO_8859_1))
                .doesNotContain("private-location-123");
        assertThat(ImageIO.read(new java.io.ByteArrayInputStream(valid.bytes()))).isNotNull();
    }
    @Test void acceptsAnExactlyFiveMiBValidImage() throws Exception {
        int originalLength = image("png", 2, 2).length;
        byte[] bytes = pngWithChunk("npAD", new byte[5 * 1024 * 1024 - originalLength - 12]);
        assertThat(bytes.length).isEqualTo(5 * 1024 * 1024);
        assertThat(validator.validate(new MockMultipartFile("anh", bytes)).bytes().length).isLessThanOrEqualTo(bytes.length);
    }
    @Test void rejectsJpegWhoseEndMarkerWasRemoved() throws Exception {
        byte[] jpeg = image("jpg", 5, 5);
        rejected(Arrays.copyOf(jpeg, jpeg.length - 2), HttpStatus.BAD_REQUEST);
    }
    @Test void rejectsTooManyPixelsAndExcessiveSidesBeforeFullDecode() throws Exception {
        rejected(image("png", 8193, 1), HttpStatus.PAYLOAD_TOO_LARGE);
        rejected(image("png", 4001, 4000), HttpStatus.PAYLOAD_TOO_LARGE);
    }
    @Test void rejectsOversizeEvenWhenMultipartSizeIsMisreported() {
        byte[] bytes = new byte[5 * 1024 * 1024 + 1];
        rejected(bytes, HttpStatus.PAYLOAD_TOO_LARGE);
        var lyingSize = new MockMultipartFile("anh", "small.jpg", "image/jpeg", bytes) {
            @Override public long getSize() { return 1; }
        };
        assertThatThrownBy(() -> validator.validate(lyingSize)).isInstanceOfSatisfying(
                ResponseStatusException.class, error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));
    }
}
