package com.onlinelearning.controller;

import com.onlinelearning.dto.CatalogDtos.CategoryDto;
import com.onlinelearning.dto.CatalogDtos.CategoryRequest;
import com.onlinelearning.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/api/categories")
    public List<CategoryDto> listPublicActive() {
        return categoryService.listActive();
    }

    @GetMapping("/api/admin/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<CategoryDto> listAdmin(@RequestParam(required = false) String status,
                                       @RequestParam(required = false) String search,
                                       @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return categoryService.search(status, search, pageable);
    }

    @GetMapping("/api/admin/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryDto get(@PathVariable Long id) {
        return categoryService.get(id);
    }

    @PostMapping("/api/admin/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryDto> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }

    @PutMapping("/api/admin/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryDto update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(id, request);
    }

    @DeleteMapping("/api/admin/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        categoryService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
