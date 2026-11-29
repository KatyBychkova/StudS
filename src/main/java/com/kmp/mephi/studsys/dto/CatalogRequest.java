package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CatalogRequest(@NotBlank @Size(max = 100) String name) {}
