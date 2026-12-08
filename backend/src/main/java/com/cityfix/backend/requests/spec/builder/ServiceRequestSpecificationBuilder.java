package com.cityfix.backend.requests.spec.builder;

import com.cityfix.backend.requests.entity.RequestPriority;
import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.ServiceRequest;
import com.cityfix.backend.requests.spec.ServiceRequestSpecification;
import org.springframework.data.jpa.domain.Specification;

public class ServiceRequestSpecificationBuilder {

    private Specification<ServiceRequest> spec = (root, query, cb) -> cb.conjunction();

    public ServiceRequestSpecificationBuilder withCitizenId(Long citizenId) {
        Specification<ServiceRequest> next = ServiceRequestSpecification.hasCitizenId(citizenId);
        if (next != null) {
            spec = spec.and(next);
        }
        return this;
    }

    public ServiceRequestSpecificationBuilder withStatus(RequestStatus status) {
        Specification<ServiceRequest> next = ServiceRequestSpecification.hasStatus(status);
        if (next != null) {
            spec = spec.and(next);
        }
        return this;
    }

    public ServiceRequestSpecificationBuilder withPriority(RequestPriority priority) {
        Specification<ServiceRequest> next = ServiceRequestSpecification.hasPriority(priority);
        if (next != null) {
            spec = spec.and(next);
        }
        return this;
    }

    public ServiceRequestSpecificationBuilder withDistrictId(Long districtId) {
        Specification<ServiceRequest> next = ServiceRequestSpecification.hasDistrictId(districtId);
        if (next != null) {
            spec = spec.and(next);
        }
        return this;
    }

    public ServiceRequestSpecificationBuilder withCategoryId(Long categoryId) {
        Specification<ServiceRequest> next = ServiceRequestSpecification.hasCategoryId(categoryId);
        if (next != null) {
            spec = spec.and(next);
        }
        return this;
    }

    public ServiceRequestSpecificationBuilder withSearch(String search) {
        Specification<ServiceRequest> next = ServiceRequestSpecification.searchTitleOrDescription(search);
        if (next != null) {
            spec = spec.and(next);
        }
        return this;
    }

    public Specification<ServiceRequest> build() {
        return spec;
    }
}
