package com.cityfix.backend.requests.repository;

import com.cityfix.backend.requests.entity.RequestStatus;
import com.cityfix.backend.requests.entity.ServiceRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest, Long>, JpaSpecificationExecutor<ServiceRequest> {

    @Override
    @EntityGraph(attributePaths = {"citizen", "employee", "category", "district"})
    Page<ServiceRequest> findAll(Specification<ServiceRequest> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"citizen", "employee", "category", "district"})
    Optional<ServiceRequest> findWithDetailsById(Long id);

    boolean existsByCitizenIdOrEmployeeId(Long citizenId, Long employeeId);

    @Query("select r.status as status, count(r.id) as total from ServiceRequest r group by r.status")
    List<StatusCountProjection> countGroupedByStatus();

    @Query("""
            select c.id as categoryId, c.name as categoryName, count(r.id) as total
            from Category c
            left join ServiceRequest r on r.category = c
            group by c.id, c.name
            order by count(r.id) desc, c.id asc
            """)
    List<CategoryCountProjection> countGroupedByCategory();

    interface StatusCountProjection {
        RequestStatus getStatus();

        long getTotal();
    }

    interface CategoryCountProjection {
        Long getCategoryId();

        String getCategoryName();

        long getTotal();
    }
}
