package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.CatalogDto;
import com.kmp.mephi.studsys.dto.CatalogRequest;
import com.kmp.mephi.studsys.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService service;

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDto createCategory(@Valid @RequestBody CatalogRequest request) {
        var value = service.createCategory(request.name());
        return new CatalogDto(value.getId(), value.getName());
    }

    @GetMapping("/categories")
    public List<CatalogDto> categories() {
        return service.getCategories().stream().map(v -> new CatalogDto(v.getId(), v.getName())).toList();
    }

    @GetMapping("/categories/{id}")
    public CatalogDto category(@PathVariable Long id) {
        var value = service.getCategory(id);
        return new CatalogDto(value.getId(), value.getName());
    }

    @PutMapping("/categories/{id}")
    public CatalogDto updateCategory(@PathVariable Long id, @Valid @RequestBody CatalogRequest request) {
        var value = service.updateCategory(id, request.name());
        return new CatalogDto(value.getId(), value.getName());
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long id) { service.deleteCategory(id); }

    @PostMapping("/tags")
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDto createTag(@Valid @RequestBody CatalogRequest request) {
        var value = service.createTag(request.name());
        return new CatalogDto(value.getId(), value.getName());
    }

    @GetMapping("/tags")
    public List<CatalogDto> tags() {
        return service.getTags().stream().map(v -> new CatalogDto(v.getId(), v.getName())).toList();
    }

    @GetMapping("/tags/{id}")
    public CatalogDto tag(@PathVariable Long id) {
        var value = service.getTag(id);
        return new CatalogDto(value.getId(), value.getName());
    }

    @PutMapping("/tags/{id}")
    public CatalogDto updateTag(@PathVariable Long id, @Valid @RequestBody CatalogRequest request) {
        var value = service.updateTag(id, request.name());
        return new CatalogDto(value.getId(), value.getName());
    }

    @DeleteMapping("/tags/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTag(@PathVariable Long id) { service.deleteTag(id); }
}
