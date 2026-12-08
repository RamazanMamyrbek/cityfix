package com.cityfix.backend.catalogs.service.impl;

import com.cityfix.backend.catalogs.dto.CatalogItemResponseDto;
import com.cityfix.backend.catalogs.repository.CategoryRepository;
import com.cityfix.backend.catalogs.repository.DistrictRepository;
import com.cityfix.backend.catalogs.service.CatalogService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

    private final CategoryRepository categoryRepository;
    private final DistrictRepository districtRepository;

    public CatalogServiceImpl(
            CategoryRepository categoryRepository,
            DistrictRepository districtRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.districtRepository = districtRepository;
    }

    @Override
    public List<CatalogItemResponseDto> getCategories() {
        return categoryRepository.findAllByOrderByIdAsc().stream()
                .map(CatalogItemResponseDto::from)
                .toList();
    }

    @Override
    public List<CatalogItemResponseDto> getDistricts() {
        return districtRepository.findAllByOrderByIdAsc().stream()
                .map(CatalogItemResponseDto::from)
                .toList();
    }
}
