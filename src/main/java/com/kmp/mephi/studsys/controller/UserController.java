package com.kmp.mephi.studsys.controller;

import com.kmp.mephi.studsys.dto.CreateUserRequest;
import com.kmp.mephi.studsys.dto.UpdateUserRequest;
import com.kmp.mephi.studsys.dto.UserDto;
import com.kmp.mephi.studsys.mapper.UserMapper;
import com.kmp.mephi.studsys.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final UserMapper userMapper;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @GetMapping("/me")
    public UserDto me() { return userMapper.toDto(access.currentUser()); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody CreateUserRequest request) {
        return userMapper.toDto(userService.create(
                request.name(), request.email(), request.password(), request.role()));
    }

    @GetMapping
    public List<UserDto> getAll() { return userService.getAll().stream().map(userMapper::toDto).toList(); }

    @GetMapping("/{id}")
    public UserDto get(@PathVariable Long id) { return userMapper.toDto(userService.getOrThrow(id)); }

    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userMapper.toDto(userService.update(
                id, request.name(), request.email(), request.role(), request.password()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { userService.delete(id); }
}
