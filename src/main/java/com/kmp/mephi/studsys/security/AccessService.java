package com.kmp.mephi.studsys.security;

import com.kmp.mephi.studsys.entity.Course;
import com.kmp.mephi.studsys.entity.Role;
import com.kmp.mephi.studsys.entity.User;
import com.kmp.mephi.studsys.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccessService {
    private final UserRepository users;

    public User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) deny();
        return users.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("User is not registered"));
    }

    public boolean isStaff() {
        Role role = currentUser().getRole();
        return role == Role.TEACHER || role == Role.ADMIN;
    }

    public void requireSelfOrAdmin(Long userId) {
        User actor = currentUser();
        if (actor.getRole() != Role.ADMIN && !actor.getId().equals(userId)) deny();
    }

    public void requireTeacher(Course course) {
        User actor = currentUser();
        if (actor.getRole() != Role.ADMIN &&
                (actor.getRole() != Role.TEACHER || !actor.getId().equals(course.getTeacher().getId()))) deny();
    }

    public void requireStudentOrTeacher(Long studentId, Course course) {
        User actor = currentUser();
        if (actor.getRole() == Role.STUDENT && actor.getId().equals(studentId)) return;
        requireTeacher(course);
    }

    private void deny() {
        throw new AccessDeniedException("Access denied");
    }
}
