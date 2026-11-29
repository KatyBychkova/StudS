package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.ProfileDto;
import com.kmp.mephi.studsys.dto.ProfileRequest;
import com.kmp.mephi.studsys.mapper.EntityDtoMapper;
import com.kmp.mephi.studsys.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/{userId}/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService service;

    @GetMapping
    public ProfileDto get(@PathVariable Long userId) { return EntityDtoMapper.toDto(service.getByUser(userId)); }

    @PutMapping
    public ProfileDto upsert(@PathVariable Long userId, @Valid @RequestBody ProfileRequest request) {
        return EntityDtoMapper.toDto(service.upsert(userId, request.bio(), request.avatarUrl()));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long userId) { service.delete(userId); }
}
