package com.ecommerce.service;

import com.ecommerce.entity.Category;
import com.ecommerce.exception.BadRequestException;
import com.ecommerce.exception.ConflictException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryService {

    private final CategoryRepository categoryRepository;

    // ── CREATE ────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public Category createCategory(String name, String description, String imageUrl, UUID parentId) {
        if (categoryRepository.findAll().stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name))) {
            throw new ConflictException("Category '" + name + "' already exists");
        }

        Category parent = null;
        if (parentId != null) {
            parent = categoryRepository.findById(parentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent category", parentId.toString()));
        }

        Category category = Category.builder()
                .name(name)
                .description(description)
                .imageUrl(imageUrl)
                .parent(parent)
                .active(true)
                .build();

        category = categoryRepository.save(category);
        log.info("Category created: {}", name);
        return category;
    }

    // ── READ ──────────────────────────────────────────────────────────────

    @Cacheable("categories")
    public List<Category> getAllRootCategories() {
        return categoryRepository.findByParentIsNullAndActiveTrue();
    }

    public List<Category> getSubcategories(UUID parentId) {
        return categoryRepository.findByParentIdAndActiveTrue(parentId);
    }

    public Category getCategoryById(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id.toString()));
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    // ── UPDATE ────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public Category updateCategory(UUID id, String name, String description, String imageUrl, Boolean active) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id.toString()));

        if (name != null)        category.setName(name);
        if (description != null) category.setDescription(description);
        if (imageUrl != null)    category.setImageUrl(imageUrl);
        if (active != null)      category.setActive(active);

        category = categoryRepository.save(category);
        log.info("Category {} updated", id);
        return category;
    }

    // ── DELETE ────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public void deleteCategory(UUID id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id.toString()));

        if (!category.getSubcategories().isEmpty()) {
            throw new BadRequestException("Cannot delete a category that has subcategories. Remove subcategories first.");
        }

        category.setActive(false);
        category.setDeleted(true);
        categoryRepository.save(category);
        log.info("Category {} soft-deleted", id);
    }
}
