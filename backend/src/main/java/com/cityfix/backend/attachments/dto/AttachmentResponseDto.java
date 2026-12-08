package com.cityfix.backend.attachments.dto;

import com.cityfix.backend.attachments.entity.Attachment;

public record AttachmentResponseDto(
        Long id,
        Long requestId,
        String originalName,
        String mimeType,
        long sizeBytes
) {

    public static AttachmentResponseDto from(Attachment attachment) {
        return new AttachmentResponseDto(
                attachment.getId(),
                attachment.getRequest().getId(),
                attachment.getOriginalName(),
                attachment.getMimeType(),
                attachment.getSizeBytes()
        );
    }
}
