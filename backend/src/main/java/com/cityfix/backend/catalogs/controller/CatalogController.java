package com.cityfix.backend.catalogs.controller;

import com.cityfix.backend.catalogs.dto.CatalogItemResponseDto;
import com.cityfix.backend.catalogs.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Catalogs", description = "Read-only service categories and city districts")
@SecurityRequirement(name = "bearerAuth")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    @Operation(summary = "List service categories")
    public ResponseEntity<List<CatalogItemResponseDto>> getCategories() {
        return ResponseEntity.ok(catalogService.getCategories());
    }

    @GetMapping("/districts")
    @Operation(summary = "List city districts")
    public ResponseEntity<List<CatalogItemResponseDto>> getDistricts() {
        return ResponseEntity.ok(catalogService.getDistricts());
    }
}
