package com.kmp.mephi.studsys.service;

import com.kmp.mephi.studsys.entity.*;
import com.kmp.mephi.studsys.error.ConflictException;
import com.kmp.mephi.studsys.error.NotFoundException;
import com.kmp.mephi.studsys.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courseRepo;
    private final CategoryRepository categoryRepo;
    private final UserRepository userRepo;
    private final ModuleRepository moduleRepo;
    private final LessonRepository lessonRepo;
    private final TagRepository tagRepo;
    private final com.kmp.mephi.studsys.security.AccessService access;

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Course createCourse(String title, String description, Long categoryId, Long teacherId) {
        access.requireSelfOrAdmin(teacherId);
        String normalizedTitle = title.trim();
        if (courseRepo.existsByTitle(normalizedTitle)) {
            throw new ConflictException("Course title already exists: " + normalizedTitle);
        }
        Course course = Course.builder()
                .title(normalizedTitle)
                .description(description)
                .category(getCategory(categoryId))
                .teacher(getTeacher(teacherId))
                .build();
        Course saved = courseRepo.save(course);
        log.info("Created course id={}, title={}", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional(readOnly = true)
    public Course getCourseGraph(Long id) {
        Course course = courseRepo.fetchGraphById(id)
                .orElseThrow(() -> new NotFoundException("Course not found: " + id));
        course.getModules().forEach(module -> module.getLessons().size());
        course.getTags().size();
        return course;
    }

    @Transactional(readOnly = true)
    public List<Course> getCourses(String category) {
        return category == null || category.isBlank()
                ? courseRepo.findAllByOrderByTitleAsc()
                : courseRepo.findAllByCategory_Name(category.trim());
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Course updateCourse(Long id, String title, String description, Long categoryId, Long teacherId) {
        Course course = getCourse(id);
        access.requireTeacher(course);
        String normalizedTitle = title.trim();
        courseRepo.findByTitle(normalizedTitle)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new ConflictException("Course title already exists: " + normalizedTitle); });
        course.setTitle(normalizedTitle);
        course.setDescription(description);
        course.setCategory(getCategory(categoryId));
        access.requireSelfOrAdmin(teacherId);
        course.setTeacher(getTeacher(teacherId));
        course.getTags().size();
        return courseRepo.save(course);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteCourse(Long id) {
        Course course = getCourse(id);
        access.requireTeacher(course);
        courseRepo.delete(course);
        log.info("Deleted course id={} with its learning content", id);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public ModuleEntity addModule(Long courseId, String title, int order) {
        Course course = getCourse(courseId);
        access.requireTeacher(course);
        ModuleEntity module = ModuleEntity.builder()
                .course(course).title(title).orderIndex(order).build();
        course.getModules().add(module);
        return moduleRepo.save(module);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public ModuleEntity updateModule(Long id, String title, int order) {
        ModuleEntity module = getModule(id);
        access.requireTeacher(module.getCourse());
        module.setTitle(title);
        module.setOrderIndex(order);
        return moduleRepo.save(module);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteModule(Long id) {
        ModuleEntity module = getModule(id);
        access.requireTeacher(module.getCourse());
        module.getCourse().getModules().remove(module);
        moduleRepo.delete(module);
    }

    @Transactional(readOnly = true)
    public ModuleEntity getModule(Long id) {
        ModuleEntity module = moduleRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Module not found: " + id));
        module.getLessons().size();
        return module;
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Lesson addLesson(Long moduleId, String title, String content, String videoUrl) {
        ModuleEntity module = getModule(moduleId);
        access.requireTeacher(module.getCourse());
        Lesson lesson = Lesson.builder()
                .module(module).title(title).content(content).videoUrl(videoUrl).build();
        module.getLessons().add(lesson);
        return lessonRepo.save(lesson);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Lesson updateLesson(Long id, String title, String content, String videoUrl) {
        Lesson lesson = getLesson(id);
        access.requireTeacher(lesson.getModule().getCourse());
        lesson.setTitle(title);
        lesson.setContent(content);
        lesson.setVideoUrl(videoUrl);
        return lessonRepo.save(lesson);
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public void deleteLesson(Long id) {
        Lesson lesson = getLesson(id);
        access.requireTeacher(lesson.getModule().getCourse());
        lesson.getModule().getLessons().remove(lesson);
        lessonRepo.delete(lesson);
    }

    @Transactional(readOnly = true)
    public Lesson getLesson(Long id) {
        return lessonRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Lesson not found: " + id));
    }

    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @Transactional
    public Course replaceTags(Long id, java.util.Set<Long> tagIds) {
        Course course = getCourse(id);
        access.requireTeacher(course);
        List<Tag> tags = tagRepo.findAllById(tagIds);
        if (tags.size() != tagIds.size()) throw new NotFoundException("One or more tags not found");
        course.getTags().clear();
        course.getTags().addAll(tags);
        return course;
    }

    private Course getCourse(Long id) {
        return courseRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Course not found: " + id));
    }

    private Category getCategory(Long id) {
        return categoryRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));
    }

    private User getTeacher(Long id) {
        User teacher = userRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Teacher not found: " + id));
        if (teacher.getRole() != Role.TEACHER && teacher.getRole() != Role.ADMIN) {
            throw new ConflictException("User " + id + " cannot teach courses");
        }
        return teacher;
    }
}
