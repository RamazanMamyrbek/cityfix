package com.cityfix.backend.catalogs.dto;

import com.cityfix.backend.catalogs.entity.Category;
import com.cityfix.backend.catalogs.entity.District;

public record CatalogItemResponseDto(
        Long id,
        String name
) {

    public static CatalogItemResponseDto from(Category category) {
        return new CatalogItemResponseDto(category.getId(), category.getName());
    }

    public static CatalogItemResponseDto from(District district) {
        return new CatalogItemResponseDto(district.getId(), district.getName());
    }
}
