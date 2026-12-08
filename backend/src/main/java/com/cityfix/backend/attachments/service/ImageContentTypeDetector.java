package com.cityfix.backend.attachments.service;

import java.util.Optional;

public final class ImageContentTypeDetector {

    public static final String MIME_JPEG = "image/jpeg";
    public static final String MIME_PNG = "image/png";

    private static final byte[] PNG_SIGNATURE = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private ImageContentTypeDetector() {
    }

    public static Optional<String> detectSupportedImageMime(byte[] bytes) {
        if (bytes == null || bytes.length < 3) {
            return Optional.empty();
        }
        if (isJpeg(bytes)) {
            return Optional.of(MIME_JPEG);
        }
        if (isPng(bytes)) {
            return Optional.of(MIME_PNG);
        }
        return Optional.empty();
    }

    public static String extensionForMime(String mimeType) {
        if (MIME_PNG.equals(mimeType)) {
            return ".png";
        }
        if (MIME_JPEG.equals(mimeType)) {
            return ".jpg";
        }
        throw new IllegalArgumentException("Unsupported MIME type: " + mimeType);
    }

    private static boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] bytes) {
        if (bytes.length < PNG_SIGNATURE.length) {
            return false;
        }
        for (int i = 0; i < PNG_SIGNATURE.length; i++) {
            if (bytes[i] != PNG_SIGNATURE[i]) {
                return false;
            }
        }
        return true;
    }
}
