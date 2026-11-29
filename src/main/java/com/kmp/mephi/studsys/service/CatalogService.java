package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.Category;
import com.kmp.mephi.studsys.entity.Tag;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.CategoryRepository;
import com.kmp.mephi.studsys.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final CategoryRepository categoryRepo;
    private final TagRepository tagRepo;

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Category createCategory(String name) {
        String normalized = name.trim();
        if (categoryRepo.existsByName(normalized)) throw new ConflictException("Category already exists: " + normalized);
        return categoryRepo.save(Category.builder().name(normalized).build());
    }

    public List<Category> getCategories() { return categoryRepo.findAll(); }

    public Category getCategory(Long id) {
        return categoryRepo.findById(id).orElseThrow(() -> new NotFoundException("Category not found: " + id));
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Category updateCategory(Long id, String name) {
        Category category = getCategory(id);
        category.setName(name.trim());
        return categoryRepo.save(category);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteCategory(Long id) {
        Category category = getCategory(id);
        if (!category.getCourses().isEmpty()) throw new ConflictException("Cannot delete a category with courses");
        categoryRepo.delete(category);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Tag createTag(String name) {
        String normalized = name.trim();
        if (tagRepo.existsByName(normalized)) throw new ConflictException("Tag already exists: " + normalized);
        return tagRepo.save(Tag.builder().name(normalized).build());
    }

    public List<Tag> getTags() { return tagRepo.findAll(); }

    public Tag getTag(Long id) {
        return tagRepo.findById(id).orElseThrow(() -> new NotFoundException("Tag not found: " + id));
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Tag updateTag(Long id, String name) {
        Tag tag = getTag(id);
        tag.setName(name.trim());
        return tagRepo.save(tag);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteTag(Long id) {
        Tag tag = getTag(id);
        tag.getCourses().forEach(course -> course.getTags().remove(tag));
        tagRepo.delete(tag);
    }
}
