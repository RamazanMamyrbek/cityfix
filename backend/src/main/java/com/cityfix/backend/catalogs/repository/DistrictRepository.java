package com.cityfix.backend.catalogs.repository;

import com.cityfix.backend.catalogs.entity.District;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DistrictRepository extends JpaRepository<District, Long> {

    List<District> findAllByOrderByIdAsc();
}
