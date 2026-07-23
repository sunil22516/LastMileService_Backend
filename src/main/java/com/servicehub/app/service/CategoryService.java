package com.servicehub.app.service;

import com.servicehub.app.dto.response.CategoryResponse;
import com.servicehub.app.entity.Category;
import com.servicehub.app.exception.DuplicateResourceException;
import com.servicehub.app.exception.ResourceNotFoundException;
import com.servicehub.app.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CategoryResponse create(String name, String description) {
        categoryRepository.findByNameIgnoreCase(name).ifPresent(c -> {
            throw new DuplicateResourceException("Category '" + name + "' already exists");
        });
        Category category = Category.builder().name(name).description(description).build();
        return toResponse(categoryRepository.save(category));
    }

    public Category getEntityById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    private CategoryResponse toResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .build();
    }
}
