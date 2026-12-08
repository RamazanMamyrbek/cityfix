package com.cityfix.backend.requests.controller;

import com.cityfix.backend.auth.security.AuthenticatedUser;
import com.cityfix.backend.common.dto.PageResponseDto;
import com.cityfix.backend.requests.dto.CreateServiceRequestDto;
import com.cityfix.backend.requests.dto.RequestStatusHistoryResponseDto;
import com.cityfix.backend.requests.dto.ServiceRequestResponseDto;
import com.cityfix.backend.requests.dto.ServiceRequestSearchCriteria;
import com.cityfix.backend.requests.dto.StaffDashboardStatsResponseDto;
import com.cityfix.backend.requests.dto.UpdatePriorityRequestDto;
import com.cityfix.backend.requests.dto.UpdateServiceRequestDto;
import com.cityfix.backend.requests.dto.UpdateStatusRequestDto;
import com.cityfix.backend.requests.service.ServiceRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
@Tag(name = "Service Requests", description = "Citizen service requests, staff queue, history, stats, and CSV export")
@SecurityRequirement(name = "bearerAuth")
public class ServiceRequestController {

    private static final MediaType MEDIA_TYPE_CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final ServiceRequestService serviceRequestService;

    public ServiceRequestController(ServiceRequestService serviceRequestService) {
        this.serviceRequestService = serviceRequestService;
    }

    @PostMapping
    @Operation(summary = "Create a new service request (CITIZEN only)")
    @ApiResponse(responseCode = "201", description = "Request created")
    @ApiResponse(responseCode = "400", description = "Validation error or unknown catalog item")
    @ApiResponse(responseCode = "403", description = "Employees cannot create citizen requests")
    public ResponseEntity<ServiceRequestResponseDto> create(
            @Valid @RequestBody CreateServiceRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(serviceRequestService.create(request, currentUser));
    }

    @GetMapping
    @Operation(summary = "List service requests (citizen sees own; employee sees all)")
    public ResponseEntity<PageResponseDto<ServiceRequestResponseDto>> list(
            @ModelAttribute ServiceRequestSearchCriteria criteria,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.list(criteria, page, size, sort, currentUser));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get aggregated dashboard statistics by status and category (EMPLOYEE only)")
    @ApiResponse(responseCode = "200", description = "Aggregated statistics")
    @ApiResponse(responseCode = "403", description = "Citizens cannot access staff statistics")
    public ResponseEntity<StaffDashboardStatsResponseDto> getStaffStats(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.getStaffStats(currentUser));
    }

    @GetMapping("/export")
    @Operation(summary = "Export filtered service requests as UTF-8 CSV (EMPLOYEE only)")
    @ApiResponse(responseCode = "200", description = "CSV file attachment")
    @ApiResponse(responseCode = "403", description = "Citizens cannot export requests")
    public ResponseEntity<byte[]> exportCsv(
            @ModelAttribute ServiceRequestSearchCriteria criteria,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        byte[] csvBytes = serviceRequestService.exportCsv(criteria, sort, currentUser);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("cityfix-requests.csv", StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MEDIA_TYPE_CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(csvBytes);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get service request details")
    @ApiResponse(responseCode = "200", description = "Request found")
    @ApiResponse(responseCode = "403", description = "Citizen cannot view another user's request")
    @ApiResponse(responseCode = "404", description = "Request not found")
    public ResponseEntity<ServiceRequestResponseDto> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.getById(id, currentUser));
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Get status change history timeline for a service request")
    @ApiResponse(responseCode = "200", description = "Status history list")
    @ApiResponse(responseCode = "403", description = "Not authorized to view this request history")
    @ApiResponse(responseCode = "404", description = "Request not found")
    public ResponseEntity<List<RequestStatusHistoryResponseDto>> getHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.getHistory(id, currentUser));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update own unassigned NEW service request")
    @ApiResponse(responseCode = "200", description = "Request updated")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "409", description = "Request is already assigned or not NEW")
    public ResponseEntity<ServiceRequestResponseDto> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateServiceRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.update(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete own unassigned NEW service request")
    @ApiResponse(responseCode = "204", description = "Request deleted")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "409", description = "Request is already assigned or not NEW")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        serviceRequestService.delete(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/assign")
    @Operation(summary = "Claim an unassigned NEW request (EMPLOYEE only, NEW -> ACCEPTED)")
    @ApiResponse(responseCode = "200", description = "Request claimed and set to ACCEPTED")
    @ApiResponse(responseCode = "403", description = "Only employees can claim requests")
    @ApiResponse(responseCode = "409", description = "Request already claimed or optimistic lock conflict")
    public ResponseEntity<ServiceRequestResponseDto> assign(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.assignToCurrentEmployee(id, currentUser));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update status of an assigned request (assigned EMPLOYEE only)")
    @ApiResponse(responseCode = "200", description = "Status updated")
    @ApiResponse(responseCode = "400", description = "Missing resolutionNote for REJECTED or invalid payload")
    @ApiResponse(responseCode = "403", description = "Not the assigned employee")
    @ApiResponse(responseCode = "409", description = "Invalid status transition or conflict")
    public ResponseEntity<ServiceRequestResponseDto> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.updateStatus(id, request, currentUser));
    }

    @PatchMapping("/{id}/priority")
    @Operation(summary = "Set or update priority of an active request (EMPLOYEE only)")
    @ApiResponse(responseCode = "200", description = "Priority updated")
    @ApiResponse(responseCode = "403", description = "Only employees can change priority")
    @ApiResponse(responseCode = "409", description = "Closed requests cannot change priority")
    public ResponseEntity<ServiceRequestResponseDto> updatePriority(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePriorityRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(serviceRequestService.updatePriority(id, request, currentUser));
    }
}
