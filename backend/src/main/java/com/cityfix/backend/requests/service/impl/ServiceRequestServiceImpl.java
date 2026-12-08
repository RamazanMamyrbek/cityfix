package com.cityfix.backend.requests.service.impl;

import com.cityfix.backend.attachments.entity.Attachment;
import com.cityfix.backend.attachments.repository.AttachmentRepository;
import com.cityfix.backend.attachments.storage.LocalAttachmentStorage;
import com.cityfix.backend.auth.security.AuthenticatedUser;
import com.cityfix.backend.catalogs.entity.Category;
import com.cityfix.backend.catalogs.entity.District;
import com.cityfix.backend.catalogs.repository.CategoryRepository;
import com.cityfix.backend.catalogs.repository.DistrictRepository;
import com.cityfix.backend.common.dto.PageResponseDto;
import com.cityfix.backend.common.exception.BadRequestException;
import com.cityfix.backend.common.exception.ConflictException;
import com.cityfix.backend.common.exception.ForbiddenException;
import com.cityfix.backend.common.exception.ResourceNotFoundException;
import com.cityfix.backend.notifications.event.RequestStatusChangedEvent;
import com.cityfix.backend.requests.dto.CreateServiceRequestDto;
import com.cityfix.backend.requests.dto.ServiceRequestResponseDto;
import com.cityfix.backend.requests.dto.ServiceRequestSearchCriteria;
import com.cityfix.backend.requests.dto.UpdateServiceRequestDto;
import com.cityfix.backend.requests.dto.UpdateStatusRequestDto;
import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.ServiceRequest;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import com.cityfix.backend.requests.service.ServiceRequestService;
import com.cityfix.backend.requests.spec.builder.ServiceRequestSpecificationBuilder;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional(readOnly = true)
public class ServiceRequestServiceImpl implements ServiceRequestService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "updatedAt",
            "status",
            "title",
            "id"
    );

    private final ServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final DistrictRepository districtRepository;
    private final AttachmentRepository attachmentRepository;
    private final LocalAttachmentStorage attachmentStorage;
    private final ApplicationEventPublisher eventPublisher;

    public ServiceRequestServiceImpl(
            ServiceRequestRepository serviceRequestRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            DistrictRepository districtRepository,
            AttachmentRepository attachmentRepository,
            LocalAttachmentStorage attachmentStorage,
            ApplicationEventPublisher eventPublisher
    ) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.districtRepository = districtRepository;
        this.attachmentRepository = attachmentRepository;
        this.attachmentStorage = attachmentStorage;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public ServiceRequestResponseDto create(CreateServiceRequestDto request, AuthenticatedUser currentUser) {
        if (!currentUser.isCitizen()) {
            throw new ForbiddenException("Only citizens can create service requests");
        }

        User citizen = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        Category category = findCategoryOrThrow(request.categoryId());
        District district = findDistrictOrThrow(request.districtId());

        ServiceRequest entity = new ServiceRequest(
                request.title().trim(),
                request.description().trim(),
                request.address().trim(),
                citizen,
                category,
                district
        );

        ServiceRequest saved = serviceRequestRepository.saveAndFlush(entity);
        return ServiceRequestResponseDto.from(saved, false);
    }

    @Override
    public PageResponseDto<ServiceRequestResponseDto> list(
            ServiceRequestSearchCriteria criteria,
            int page,
            int size,
            String sort,
            AuthenticatedUser currentUser
    ) {
        Pageable pageable = buildPageable(page, size, sort);
        ServiceRequestSpecificationBuilder builder = new ServiceRequestSpecificationBuilder()
                .withStatus(criteria.status())
                .withDistrictId(criteria.districtId())
                .withCategoryId(criteria.categoryId())
                .withSearch(criteria.search());

        if (currentUser.isCitizen()) {
            builder.withCitizenId(currentUser.id());
        }

        Specification<ServiceRequest> spec = builder.build();
        Page<ServiceRequest> pageResult = serviceRequestRepository.findAll(spec, pageable);
        List<Long> ids = pageResult.getContent().stream().map(ServiceRequest::getId).toList();
        Set<Long> idsWithAttachments = ids.isEmpty()
                ? Collections.emptySet()
                : attachmentRepository.findRequestIdsWithAttachments(ids);
        Page<ServiceRequestResponseDto> mapped = pageResult
                .map(request -> ServiceRequestResponseDto.from(request, idsWithAttachments.contains(request.getId())));
        return PageResponseDto.from(mapped);
    }

    @Override
    public ServiceRequestResponseDto getById(Long id, AuthenticatedUser currentUser) {
        ServiceRequest entity = findRequestOrThrow(id);
        enforceReadAccess(entity, currentUser);
        return ServiceRequestResponseDto.from(entity, attachmentRepository.existsByRequestId(entity.getId()));
    }

    @Override
    @Transactional
    public ServiceRequestResponseDto update(
            Long id,
            UpdateServiceRequestDto request,
            AuthenticatedUser currentUser
    ) {
        ServiceRequest entity = findRequestOrThrow(id);
        enforceOwnerCanModifyUnassignedNew(entity, currentUser);

        entity.setTitle(request.title().trim());
        entity.setDescription(request.description().trim());
        entity.setAddress(request.address().trim());
        entity.setCategory(findCategoryOrThrow(request.categoryId()));
        entity.setDistrict(findDistrictOrThrow(request.districtId()));

        ServiceRequest saved = serviceRequestRepository.saveAndFlush(entity);
        return ServiceRequestResponseDto.from(saved, attachmentRepository.existsByRequestId(saved.getId()));
    }

    @Override
    @Transactional
    public void delete(Long id, AuthenticatedUser currentUser) {
        ServiceRequest entity = findRequestOrThrow(id);
        enforceOwnerCanModifyUnassignedNew(entity, currentUser);
        Optional<Attachment> existingAttachment = attachmentRepository.findByRequestId(entity.getId());
        existingAttachment.ifPresent(attachmentRepository::delete);
        serviceRequestRepository.delete(entity);
        serviceRequestRepository.flush();

        existingAttachment.ifPresent(att -> deleteFileAfterCommit(att.getStorageKey()));
    }

    @Override
    @Transactional
    public ServiceRequestResponseDto assignToCurrentEmployee(Long id, AuthenticatedUser currentUser) {
        if (!currentUser.isEmployee()) {
            throw new ForbiddenException("Only employees can claim service requests");
        }
        ServiceRequest entity = findRequestOrThrow(id);
        if (!entity.isUnassignedNew()) {
            throw new ConflictException("Service request is already assigned or no longer NEW");
        }
        User employee = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated employee not found"));

        entity.setEmployee(employee);
        entity.setStatus(RequestStatus.ACCEPTED);

        ServiceRequest saved = serviceRequestRepository.saveAndFlush(entity);
        publishStatusChange(saved);
        return ServiceRequestResponseDto.from(saved, attachmentRepository.existsByRequestId(saved.getId()));
    }

    @Override
    @Transactional
    public ServiceRequestResponseDto updateStatus(
            Long id,
            UpdateStatusRequestDto request,
            AuthenticatedUser currentUser
    ) {
        if (!currentUser.isEmployee()) {
            throw new ForbiddenException("Only employees can change service request status");
        }
        ServiceRequest entity = findRequestOrThrow(id);
        if (entity.getEmployee() == null) {
            throw new ConflictException("Service request must be claimed before changing status");
        }
        if (!entity.getEmployee().getId().equals(currentUser.id())) {
            throw new ForbiddenException("Only the assigned employee can change this request status");
        }
        RequestStatus targetStatus = request.status();
        if (!entity.getStatus().canTransitionTo(targetStatus)) {
            throw new ConflictException(
                    "Invalid status transition from " + entity.getStatus() + " to " + targetStatus);
        }
        if (targetStatus == RequestStatus.REJECTED) {
            if (request.resolutionNote() == null || request.resolutionNote().isBlank()) {
                throw new BadRequestException("Resolution note is required when rejecting a request");
            }
            entity.setResolutionNote(request.resolutionNote().trim());
        } else if (request.resolutionNote() != null && !request.resolutionNote().isBlank()) {
            entity.setResolutionNote(request.resolutionNote().trim());
        }

        entity.setStatus(targetStatus);
        ServiceRequest saved = serviceRequestRepository.saveAndFlush(entity);
        publishStatusChange(saved);
        return ServiceRequestResponseDto.from(saved, attachmentRepository.existsByRequestId(saved.getId()));
    }

    private void publishStatusChange(ServiceRequest saved) {
        eventPublisher.publishEvent(new RequestStatusChangedEvent(
                saved.getId(),
                saved.getTitle(),
                saved.getCitizen().getEmail(),
                saved.getCitizen().getName(),
                saved.getStatus(),
                saved.getResolutionNote()
        ));
    }

    private void deleteFileAfterCommit(String storageKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    attachmentStorage.deleteQuietly(storageKey);
                }
            });
        } else {
            attachmentStorage.deleteQuietly(storageKey);
        }
    }

    private ServiceRequest findRequestOrThrow(Long id) {
        return serviceRequestRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found"));
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BadRequestException("Unknown categoryId: " + categoryId));
    }

    private District findDistrictOrThrow(Long districtId) {
        return districtRepository.findById(districtId)
                .orElseThrow(() -> new BadRequestException("Unknown districtId: " + districtId));
    }

    private void enforceReadAccess(ServiceRequest entity, AuthenticatedUser currentUser) {
        if (currentUser.isEmployee()) {
            return;
        }
        if (!entity.getCitizen().getId().equals(currentUser.id())) {
            throw new ForbiddenException("You do not have access to this service request");
        }
    }

    private void enforceOwnerCanModifyUnassignedNew(ServiceRequest entity, AuthenticatedUser currentUser) {
        if (!currentUser.isCitizen() || !entity.getCitizen().getId().equals(currentUser.id())) {
            throw new ForbiddenException("Only the request owner can modify or delete this request");
        }
        if (!entity.isUnassignedNew()) {
            throw new ConflictException("Only unassigned NEW requests can be modified or deleted");
        }
    }

    private Pageable buildPageable(int page, int size, String sortParam) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        Sort sort = parseSort(sortParam);
        return PageRequest.of(page, size, sort);
    }

    private Sort parseSort(String sortParam) {
        if (sortParam == null || sortParam.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sortParam.split(",", -1);
        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new BadRequestException("Unsupported sort field: " + field);
        }
        Sort.Direction direction = Sort.Direction.DESC;
        if (parts.length > 1 && !parts[1].isBlank()) {
            String dir = parts[1].trim().toUpperCase(Locale.ROOT);
            if ("ASC".equals(dir)) {
                direction = Sort.Direction.ASC;
            } else if ("DESC".equals(dir)) {
                direction = Sort.Direction.DESC;
            } else {
                throw new BadRequestException("Unsupported sort direction: " + parts[1]);
            }
        }
        return Sort.by(direction, field);
    }
}
