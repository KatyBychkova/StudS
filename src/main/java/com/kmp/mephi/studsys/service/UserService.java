package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.Role;
import com.kmp.mephi.studsys.entity.User;
import com.kmp.mephi.studsys.error.BadRequestException;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.CourseRepository;
import com.kmp.mephi.studsys.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public User create(String name, String email, String password, Role role) {
        String normalizedEmail = normalizeEmail(email);
        validateRole(role);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email is already in use: " + normalizedEmail);
        }
        User user = User.builder()
                .name(name.trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .build();
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User getOrThrow(Long id) {
        access.requireSelfOrAdmin(id);
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<User> getAll() {
        return userRepository.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public User update(Long id, String name, String email, Role role, String password) {
        User user = getOrThrow(id);
        String normalizedEmail = normalizeEmail(email);
        validateRole(role);
        userRepository.findByEmail(normalizedEmail)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new ConflictException("Email is already in use: " + normalizedEmail); });
        user.setName(name.trim());
        user.setEmail(normalizedEmail);
        if (role == Role.STUDENT && courseRepository.existsByTeacher_Id(id)) {
            throw new ConflictException("Reassign the teacher courses before changing role to STUDENT");
        }
        user.setRole(role);
        if (password != null && !password.isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(password));
        }
        return userRepository.save(user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void delete(Long id) {
        User user = getOrThrow(id);
        if (courseRepository.existsByTeacher_Id(id)) {
            throw new ConflictException("Cannot delete a teacher who is assigned to a course");
        }
        userRepository.delete(user);
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BadRequestException("Email must not be blank");
        }
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private void validateRole(Role role) {
        if (role == null || role == Role.UNKNOWN) {
            throw new BadRequestException("Role must be STUDENT, TEACHER or ADMIN");
        }
    }
}
