package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.CategoryDto;
import com.onlinelearning.dto.CatalogDtos.CategoryRequest;
import com.onlinelearning.entity.Category;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.CategoryRepository;
import com.onlinelearning.repository.CourseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final CourseRepository courses;

    public CategoryService(CategoryRepository categories, CourseRepository courses) {
        this.categories = categories;
        this.courses = courses;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listActive() {
        return categories.findByStatusIgnoreCaseOrderByNameAsc("ACTIVE").stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<CategoryDto> search(String status, String search, Pageable pageable) {
        String normStatus = blankToNull(status);
        String pattern = toSearchPattern(search);
        return categories.search(normStatus, pattern, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public CategoryDto get(Long id) {
        return toDto(categories.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id)));
    }

    @Transactional
    public CategoryDto create(CategoryRequest request) {
        String name = request.name().trim();
        if (categories.findByNameIgnoreCase(name).isPresent()) {
            throw new DuplicateResourceException("Category name already exists: " + name);
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(request.description());
        category.setStatus(request.status() == null ? "ACTIVE" : request.status().toUpperCase());
        return toDto(categories.save(category));
    }

    @Transactional
    public CategoryDto update(Long id, CategoryRequest request) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        String name = request.name().trim();
        categories.findByNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Category name already exists: " + name);
            }
        });
        category.setName(name);
        category.setDescription(request.description());
        if (request.status() != null) {
            category.setStatus(request.status().toUpperCase());
        }
        return toDto(categories.save(category));
    }

    @Transactional
    public void deactivate(Long id) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        if (courses.existsByCategoryId(id)) {
            category.setStatus("INACTIVE");
            categories.save(category);
            return;
        }
        categories.delete(category);
    }

    private CategoryDto toDto(Category c) {
        return new CategoryDto(c.getId(), c.getName(), c.getDescription(), c.getStatus());
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static String toSearchPattern(String value) {
        return (value == null || value.isBlank()) ? null : "%" + value.trim().toLowerCase() + "%";
    }
}
