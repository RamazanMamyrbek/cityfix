package com.cityfix.backend.requests.repository;

import com.cityfix.backend.requests.entity.RequestStatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestStatusHistoryRepository extends JpaRepository<RequestStatusHistory, Long> {

    @EntityGraph(attributePaths = {"changedBy"})
    List<RequestStatusHistory> findByRequestIdOrderByCreatedAtAscIdAsc(Long requestId);

    boolean existsByChangedById(Long changedById);
}
