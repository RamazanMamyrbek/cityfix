package com.cityfix.backend.attachments.controller;

import com.cityfix.backend.attachments.dto.AttachmentDownload;
import com.cityfix.backend.attachments.dto.AttachmentResponseDto;
import com.cityfix.backend.attachments.service.AttachmentService;
import com.cityfix.backend.auth.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/requests/{id}/attachment")
@Tag(name = "Attachments", description = "Secure photo upload and download for service requests")
@SecurityRequirement(name = "bearerAuth")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload one JPEG/PNG photo (max 5 MB) for an unassigned NEW request")
    @ApiResponse(responseCode = "201", description = "Attachment uploaded")
    @ApiResponse(responseCode = "403", description = "Only request owner can upload")
    @ApiResponse(responseCode = "409", description = "Request not NEW/unassigned or attachment already exists")
    @ApiResponse(responseCode = "413", description = "File exceeds 5 MB")
    @ApiResponse(responseCode = "415", description = "Unsupported file type (must be valid JPEG or PNG)")
    public ResponseEntity<AttachmentResponseDto> upload(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attachmentService.upload(id, file, currentUser));
    }

    @GetMapping
    @Operation(summary = "Download request photo with role and ownership authorization")
    @ApiResponse(responseCode = "200", description = "Image binary content")
    @ApiResponse(responseCode = "403", description = "Not authorized to access this attachment")
    @ApiResponse(responseCode = "404", description = "Request or attachment not found")
    public ResponseEntity<Resource> download(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        AttachmentDownload download = attachmentService.download(id, currentUser);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(download.originalName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.mimeType()))
                .contentLength(download.sizeBytes())
                .cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(download.resource());
    }
}
