package com.cityfix.backend.attachments.service.impl;

import com.cityfix.backend.attachments.dto.AttachmentDownload;
import com.cityfix.backend.attachments.dto.AttachmentResponseDto;
import com.cityfix.backend.attachments.entity.Attachment;
import com.cityfix.backend.attachments.repository.AttachmentRepository;
import com.cityfix.backend.attachments.service.AttachmentService;
import com.cityfix.backend.attachments.service.ImageContentTypeDetector;
import com.cityfix.backend.attachments.storage.LocalAttachmentStorage;
import com.cityfix.backend.auth.security.AuthenticatedUser;
import com.cityfix.backend.common.exception.BadRequestException;
import com.cityfix.backend.common.exception.ConflictException;
import com.cityfix.backend.common.exception.ForbiddenException;
import com.cityfix.backend.common.exception.PayloadTooLargeException;
import com.cityfix.backend.common.exception.ResourceNotFoundException;
import com.cityfix.backend.common.exception.UnsupportedMediaTypeException;
import com.cityfix.backend.requests.entity.ServiceRequest;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import java.io.IOException;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class AttachmentServiceImpl implements AttachmentService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final int MAX_ORIGINAL_NAME_LENGTH = 255;

    private final AttachmentRepository attachmentRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final LocalAttachmentStorage storage;

    public AttachmentServiceImpl(
            AttachmentRepository attachmentRepository,
            ServiceRequestRepository serviceRequestRepository,
            LocalAttachmentStorage storage
    ) {
        this.attachmentRepository = attachmentRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.storage = storage;
    }

    @Override
    @Transactional
    public AttachmentResponseDto upload(Long requestId, MultipartFile file, AuthenticatedUser currentUser) {
        ServiceRequest request = serviceRequestRepository.findWithDetailsById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found"));

        if (!currentUser.isCitizen() || !request.getCitizen().getId().equals(currentUser.id())) {
            throw new ForbiddenException("Only the request owner can upload an attachment");
        }
        if (!request.isUnassignedNew()) {
            throw new ConflictException("Attachments can only be uploaded to unassigned NEW requests");
        }
        if (attachmentRepository.existsByRequestId(requestId)) {
            throw new ConflictException("An attachment already exists for this request");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Attachment file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new PayloadTooLargeException("Attachment exceeds the maximum allowed size of 5 MB");
        }

        byte[] content = readBytes(file);
        if (content.length == 0) {
            throw new BadRequestException("Attachment file is empty");
        }
        if (content.length > MAX_FILE_SIZE_BYTES) {
            throw new PayloadTooLargeException("Attachment exceeds the maximum allowed size of 5 MB");
        }

        String verifiedMime = ImageContentTypeDetector.detectSupportedImageMime(content)
                .orElseThrow(() -> new UnsupportedMediaTypeException(
                        "Only valid JPEG and PNG image files are supported"));

        String extension = ImageContentTypeDetector.extensionForMime(verifiedMime);
        String storageKey = UUID.randomUUID() + extension;
        String safeOriginalName = sanitizeOriginalName(file.getOriginalFilename(), extension);

        storage.store(storageKey, content);
        try {
            Attachment attachment = new Attachment(
                    request,
                    storageKey,
                    safeOriginalName,
                    verifiedMime,
                    content.length
            );
            Attachment saved = attachmentRepository.saveAndFlush(attachment);
            return AttachmentResponseDto.from(saved);
        } catch (DataIntegrityViolationException ex) {
            storage.deleteQuietly(storageKey);
            throw new ConflictException("An attachment already exists for this request");
        } catch (RuntimeException ex) {
            storage.deleteQuietly(storageKey);
            throw ex;
        }
    }

    @Override
    public AttachmentDownload download(Long requestId, AuthenticatedUser currentUser) {
        ServiceRequest request = serviceRequestRepository.findWithDetailsById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found"));

        if (!currentUser.isEmployee() && !request.getCitizen().getId().equals(currentUser.id())) {
            throw new ForbiddenException("You do not have access to this attachment");
        }

        Attachment attachment = attachmentRepository.findByRequestId(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));

        Resource resource = storage.load(attachment.getStorageKey());
        if (resource == null) {
            throw new ResourceNotFoundException("Attachment file is unavailable");
        }

        return new AttachmentDownload(
                resource,
                attachment.getOriginalName(),
                attachment.getMimeType(),
                attachment.getSizeBytes()
        );
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read uploaded attachment", ex);
        }
    }

    private String sanitizeOriginalName(String rawName, String fallbackExtension) {
        if (rawName == null || rawName.isBlank()) {
            return "photo" + fallbackExtension;
        }
        String stripped = rawName.replace("\\", "/");
        int lastSlash = stripped.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? stripped.substring(lastSlash + 1) : stripped;
        baseName = baseName.replaceAll("[\\r\\n\"\\\\]", "_").trim();
        if (baseName.isEmpty()) {
            return "photo" + fallbackExtension;
        }
        if (baseName.length() > MAX_ORIGINAL_NAME_LENGTH) {
            return baseName.substring(0, MAX_ORIGINAL_NAME_LENGTH);
        }
        return baseName;
    }
}
