package com.cityfix.backend.attachments.service;

import com.cityfix.backend.attachments.dto.AttachmentDownload;
import com.cityfix.backend.attachments.dto.AttachmentResponseDto;
import com.cityfix.backend.auth.security.AuthenticatedUser;
import org.springframework.web.multipart.MultipartFile;

public interface AttachmentService {

    AttachmentResponseDto upload(Long requestId, MultipartFile file, AuthenticatedUser currentUser);

    AttachmentDownload download(Long requestId, AuthenticatedUser currentUser);
}
