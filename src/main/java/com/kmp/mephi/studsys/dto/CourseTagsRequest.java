package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.Set;

public record CourseTagsRequest(@NotNull Set<@NotNull @Positive Long> tagIds) {}
