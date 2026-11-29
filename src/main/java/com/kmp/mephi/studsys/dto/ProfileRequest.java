package com.kmp.mephi.studsys.dto;

import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 2000) String bio,
        @Size(max = 1000) String avatarUrl
) {}
