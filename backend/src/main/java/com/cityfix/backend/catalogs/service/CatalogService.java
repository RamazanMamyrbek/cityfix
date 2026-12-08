package com.cityfix.backend.catalogs.service;

import com.cityfix.backend.catalogs.dto.CatalogItemResponseDto;
import java.util.List;

public interface CatalogService {

    List<CatalogItemResponseDto> getCategories();

    List<CatalogItemResponseDto> getDistricts();
}
