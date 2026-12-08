package com.cityfix.backend.attachments.repository;

import com.cityfix.backend.attachments.entity.Attachment;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    Optional<Attachment> findByRequestId(Long requestId);

    boolean existsByRequestId(Long requestId);

    @Query("select a.request.id from Attachment a where a.request.id in :requestIds")
    Set<Long> findRequestIdsWithAttachments(@Param("requestIds") Collection<Long> requestIds);
}
