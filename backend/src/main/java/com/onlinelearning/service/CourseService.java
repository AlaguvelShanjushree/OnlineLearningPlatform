package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.CourseDto;
import com.onlinelearning.dto.CatalogDtos.CourseRequest;
import com.onlinelearning.entity.Category;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Instructor;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.exception.UnauthorizedActionException;
import com.onlinelearning.repository.CategoryRepository;
import com.onlinelearning.repository.CourseRepository;
import com.onlinelearning.repository.InstructorRepository;
import com.onlinelearning.repository.LessonRepository;
import com.onlinelearning.security.AuthenticatedUser;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CourseService {

    private final CourseRepository courses;
    private final InstructorRepository instructors;
    private final CategoryRepository categories;
    private final LessonRepository lessons;

    public CourseService(CourseRepository courses,
                         InstructorRepository instructors,
                         CategoryRepository categories,
                         LessonRepository lessons) {
        this.courses = courses;
        this.instructors = instructors;
        this.categories = categories;
        this.lessons = lessons;
    }

    @Transactional(readOnly = true)
    public Page<CourseDto> search(String status, Long categoryId, Long instructorId,
                                  BigDecimal minPrice, BigDecimal maxPrice,
                                  String search, Pageable pageable) {
        String normStatus = (status == null || status.isBlank()) ? null : status.trim();
        String pattern = (search == null || search.isBlank()) ? null : "%" + search.trim().toLowerCase() + "%";
        Page<Course> page = courses.search(normStatus, categoryId, instructorId, minPrice, maxPrice, pattern, pageable);

        Map<Long, Instructor> instructorMap = instructors.findAllById(
                page.getContent().stream().map(Course::getInstructorId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Instructor::getId, Function.identity()));

        Map<Long, Category> categoryMap = categories.findAllById(
                page.getContent().stream().map(Course::getCategoryId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));

        return page.map(c -> toDto(c, instructorMap.get(c.getInstructorId()), categoryMap.get(c.getCategoryId())));
    }

    @Transactional(readOnly = true)
    public CourseDto get(Long id) {
        Course course = courses.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + id));
        Instructor instructor = instructors.findById(course.getInstructorId()).orElse(null);
        Category category = categories.findById(course.getCategoryId()).orElse(null);
        return toDto(course, instructor, category);
    }

    @Transactional
    public CourseDto create(CourseRequest request) {
        AuthenticatedUser user = SecurityUtils.currentUser();
        Long effectiveInstructorId = request.instructorId();
        if (user.isInstructor()) {
            if (user.instructorId() == null) {
                throw new UnauthorizedActionException("Instructor profile is not linked to this account.");
            }
            if (!user.instructorId().equals(request.instructorId())) {
                throw new UnauthorizedActionException("Instructors can only create courses under their own account.");
            }
            effectiveInstructorId = user.instructorId();
        }

        Instructor instructor = instructors.findById(effectiveInstructorId)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found: " + request.instructorId()));
        Category category = categories.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        if (!"ACTIVE".equalsIgnoreCase(instructor.getStatus())) {
            throw new BusinessRuleException("Cannot assign a course to an inactive instructor.");
        }
        if (!"ACTIVE".equalsIgnoreCase(category.getStatus())) {
            throw new BusinessRuleException("Cannot assign a course to an inactive category.");
        }

        String targetStatus = request.status() == null ? "DRAFT" : request.status().trim().toUpperCase();
        if ("ACTIVE".equals(targetStatus)) {
            throw new BusinessRuleException("Add at least one lesson before publishing this course.");
        }

        Course course = new Course();
        course.setInstructorId(instructor.getId());
        course.setCategoryId(category.getId());
        course.setTitle(request.title().trim());
        course.setDescription(request.description());
        course.setPrice(request.price());
        course.setStatus(targetStatus);
        course.setCreatedAt(Instant.now());
        course = courses.save(course);
        return toDto(course, instructor, category);
    }

    @Transactional
    public CourseDto update(Long id, CourseRequest request) {
        Course course = courses.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + id));
        enforceCourseOwnership(course);

        Instructor instructor = instructors.findById(request.instructorId())
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found: " + request.instructorId()));
        Category category = categories.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));

        if (SecurityUtils.currentUser().isInstructor()
                && !course.getInstructorId().equals(request.instructorId())) {
            throw new UnauthorizedActionException("Instructors cannot reassign a course to another instructor.");
        }

        course.setInstructorId(instructor.getId());
        course.setCategoryId(category.getId());
        course.setTitle(request.title().trim());
        course.setDescription(request.description());
        course.setPrice(request.price());
        if (request.status() != null) {
            String targetStatus = request.status().trim().toUpperCase();
            if ("ACTIVE".equals(targetStatus) && !hasValidLesson(id)) {
                throw new BusinessRuleException("Add at least one lesson before publishing this course.");
            }
            course.setStatus(targetStatus);
        }
        return toDto(courses.save(course), instructor, category);
    }

    @Transactional
    public void deactivateOrDelete(Long id) {
        Course course = courses.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + id));
        enforceCourseOwnership(course);
        course.setStatus("INACTIVE");
        courses.save(course);
    }

    public boolean hasValidLesson(Long courseId) {
        return lessons.countByCourseId(courseId) > 0;
    }

    public void enforceCourseOwnership(Course course) {
        AuthenticatedUser user = SecurityUtils.currentUser();
        if (user.isAdmin()) return;
        if (user.isInstructor() && course.getInstructorId().equals(user.instructorId())) return;
        throw new UnauthorizedActionException("You are not authorized to modify this course.");
    }

    private CourseDto toDto(Course c, Instructor i, Category cat) {
        String instructorName = i == null ? "Instructor #" + c.getInstructorId() : i.getFirstName() + " " + i.getLastName();
        String categoryName = cat == null ? "Category #" + c.getCategoryId() : cat.getName();
        long lessonCount = lessons.countByCourseId(c.getId());
        return new CourseDto(
                c.getId(), c.getInstructorId(), instructorName,
                c.getCategoryId(), categoryName,
                c.getTitle(), c.getDescription(), c.getPrice(), c.getStatus(),
                c.getCreatedAt(), lessonCount
        );
    }
}
