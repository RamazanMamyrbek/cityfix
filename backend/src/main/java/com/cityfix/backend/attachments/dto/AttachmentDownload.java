package com.cityfix.backend.attachments.dto;

import org.springframework.core.io.Resource;

public record AttachmentDownload(
        Resource resource,
        String originalName,
        String mimeType,
        long sizeBytes
) {
}
