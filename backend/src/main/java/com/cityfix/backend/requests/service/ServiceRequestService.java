package com.cityfix.backend.requests.service;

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
import java.util.List;

public interface ServiceRequestService {

    ServiceRequestResponseDto create(CreateServiceRequestDto request, AuthenticatedUser currentUser);

    PageResponseDto<ServiceRequestResponseDto> list(
            ServiceRequestSearchCriteria criteria,
            int page,
            int size,
            String sort,
            AuthenticatedUser currentUser
    );

    ServiceRequestResponseDto getById(Long id, AuthenticatedUser currentUser);

    ServiceRequestResponseDto update(Long id, UpdateServiceRequestDto request, AuthenticatedUser currentUser);

    void delete(Long id, AuthenticatedUser currentUser);

    ServiceRequestResponseDto assignToCurrentEmployee(Long id, AuthenticatedUser currentUser);

    ServiceRequestResponseDto updateStatus(Long id, UpdateStatusRequestDto request, AuthenticatedUser currentUser);

    ServiceRequestResponseDto updatePriority(
            Long id,
            UpdatePriorityRequestDto request,
            AuthenticatedUser currentUser
    );

    List<RequestStatusHistoryResponseDto> getHistory(Long id, AuthenticatedUser currentUser);

    StaffDashboardStatsResponseDto getStaffStats(AuthenticatedUser currentUser);

    byte[] exportCsv(ServiceRequestSearchCriteria criteria, String sort, AuthenticatedUser currentUser);
}
