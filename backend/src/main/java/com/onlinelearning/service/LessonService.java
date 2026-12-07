package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.LessonDto;
import com.onlinelearning.dto.CatalogDtos.LessonRequest;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Lesson;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.CourseRepository;
import com.onlinelearning.repository.LessonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class LessonService {

    private final LessonRepository lessons;
    private final CourseRepository courses;
    private final CourseService courseService;

    public LessonService(LessonRepository lessons, CourseRepository courses, CourseService courseService) {
        this.lessons = lessons;
        this.courses = courses;
        this.courseService = courseService;
    }

    @Transactional(readOnly = true)
    public List<LessonDto> listForCourse(Long courseId) {
        if (!courses.existsById(courseId)) {
            throw new ResourceNotFoundException("Course not found: " + courseId);
        }
        return lessons.findByCourseIdOrderByLessonOrderAsc(courseId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonDto get(Long id) {
        return toDto(lessons.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + id)));
    }

    @Transactional
    public LessonDto create(LessonRequest request) {
        Course course = courses.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + request.courseId()));
        courseService.enforceCourseOwnership(course);

        if (lessons.findByCourseIdAndLessonOrder(request.courseId(), request.lessonOrder()).isPresent()) {
            throw new DuplicateResourceException("Lesson order " + request.lessonOrder() + " already exists in this course.");
        }

        Lesson lesson = new Lesson();
        lesson.setCourseId(course.getId());
        lesson.setTitle(request.title().trim());
        lesson.setDescription(request.description());
        lesson.setLessonOrder(request.lessonOrder());
        lesson.setDurationMinutes(request.durationMinutes());
        lesson.setCreatedAt(Instant.now());
        return toDto(lessons.save(lesson));
    }

    @Transactional
    public LessonDto update(Long id, LessonRequest request) {
        Lesson lesson = lessons.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + id));
        Course course = courses.findById(lesson.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + lesson.getCourseId()));
        courseService.enforceCourseOwnership(course);

        lessons.findByCourseIdAndLessonOrder(lesson.getCourseId(), request.lessonOrder())
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new DuplicateResourceException("Lesson order " + request.lessonOrder() + " already exists in this course.");
                    }
                });

        lesson.setTitle(request.title().trim());
        lesson.setDescription(request.description());
        lesson.setLessonOrder(request.lessonOrder());
        lesson.setDurationMinutes(request.durationMinutes());
        return toDto(lessons.save(lesson));
    }

    @Transactional
    public void delete(Long id) {
        Lesson lesson = lessons.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found: " + id));
        Course course = courses.findById(lesson.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found: " + lesson.getCourseId()));
        courseService.enforceCourseOwnership(course);
        if ("ACTIVE".equalsIgnoreCase(course.getStatus()) && lessons.countByCourseId(course.getId()) <= 1) {
            throw new BusinessRuleException("Cannot delete the last lesson of an ACTIVE course. Change the course status to DRAFT or INACTIVE first.");
        }
        lessons.delete(lesson);
    }

    private LessonDto toDto(Lesson l) {
        return new LessonDto(
                l.getId(), l.getCourseId(), l.getTitle(),
                l.getDescription(), l.getLessonOrder(), l.getDurationMinutes(), l.getCreatedAt()
        );
    }
}
