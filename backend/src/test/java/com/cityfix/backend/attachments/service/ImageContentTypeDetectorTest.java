package com.cityfix.backend.attachments.service;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImageContentTypeDetectorTest {

    @Test
    void detectsValidJpegAndPngSignatures() {
        byte[] jpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};

        assertThat(ImageContentTypeDetector.detectSupportedImageMime(jpeg))
                .contains(ImageContentTypeDetector.MIME_JPEG);
        assertThat(ImageContentTypeDetector.detectSupportedImageMime(png))
                .contains(ImageContentTypeDetector.MIME_PNG);
    }

    @Test
    void rejectsSpoofedOrUnsupportedFileBytes() {
        byte[] textFile = "not a real jpeg".getBytes(StandardCharsets.UTF_8);
        byte[] gifHeader = "GIF89a".getBytes(StandardCharsets.US_ASCII);
        byte[] svgPayload = "<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8);

        assertThat(ImageContentTypeDetector.detectSupportedImageMime(textFile)).isEmpty();
        assertThat(ImageContentTypeDetector.detectSupportedImageMime(gifHeader)).isEmpty();
        assertThat(ImageContentTypeDetector.detectSupportedImageMime(svgPayload)).isEmpty();
        assertThat(ImageContentTypeDetector.detectSupportedImageMime(new byte[]{1, 2})).isEmpty();
    }
}
