package com.cityfix.backend.requests.spec;

import com.cityfix.backend.requests.entity.RequestPriority;
import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.ServiceRequest;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ServiceRequestSpecification {

    private static final char ESCAPE_CHAR = '\\';

    private ServiceRequestSpecification() {
    }

    public static Specification<ServiceRequest> hasCitizenId(Long citizenId) {
        if (citizenId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("citizen").get("id"), citizenId);
    }

    public static Specification<ServiceRequest> hasStatus(RequestStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<ServiceRequest> hasPriority(RequestPriority priority) {
        if (priority == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    public static Specification<ServiceRequest> hasDistrictId(Long districtId) {
        if (districtId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("district").get("id"), districtId);
    }

    public static Specification<ServiceRequest> hasCategoryId(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<ServiceRequest> searchTitleOrDescription(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String escaped = escapeLike(search.trim().toLowerCase(Locale.ROOT));
        String pattern = "%" + escaped + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, ESCAPE_CHAR),
                cb.like(cb.lower(root.get("description")), pattern, ESCAPE_CHAR)
        );
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
