package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.CourseDto;
import com.onlinelearning.dto.CatalogDtos.CourseRequest;
import com.onlinelearning.entity.Category;
import com.onlinelearning.entity.Course;
import com.onlinelearning.entity.Instructor;
import com.onlinelearning.exception.BusinessRuleException;
import com.onlinelearning.repository.CategoryRepository;
import com.onlinelearning.repository.CourseRepository;
import com.onlinelearning.repository.InstructorRepository;
import com.onlinelearning.repository.LessonRepository;
import com.onlinelearning.security.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock private CourseRepository courseRepository;
    @Mock private InstructorRepository instructorRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private LessonRepository lessonRepository;

    private CourseService courseService;

    @BeforeEach
    void setUp() {
        courseService = new CourseService(courseRepository, instructorRepository, categoryRepository, lessonRepository);
        var admin = new AuthenticatedUser(1L, "admin@example.com", "ADMIN", null, null);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, List.of())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void stubActiveInstructorAndCategory() {
        Instructor inst = new Instructor();
        inst.setId(1L);
        inst.setFirstName("Arun");
        inst.setLastName("Kumar");
        inst.setStatus("ACTIVE");
        when(instructorRepository.findById(1L)).thenReturn(Optional.of(inst));

        Category cat = new Category();
        cat.setId(1L);
        cat.setName("Networking");
        cat.setStatus("ACTIVE");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
    }

    @Test
    void createRejectsActiveCourseWithoutLessons() {
        stubActiveInstructorAndCategory();
        var req = new CourseRequest(1L, 1L, "Empty Course", "Desc", new BigDecimal("1000.00"), "ACTIVE");

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> courseService.create(req));
        assertEquals("Add at least one lesson before publishing this course.", ex.getMessage());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void createAllowsDraftAndInactiveWithoutLessons() {
        stubActiveInstructorAndCategory();
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> {
            Course c = inv.getArgument(0);
            c.setId(50L);
            return c;
        });
        when(lessonRepository.countByCourseId(50L)).thenReturn(0L);

        CourseDto draft = courseService.create(
                new CourseRequest(1L, 1L, "Draft Course", "Desc", new BigDecimal("1000.00"), "DRAFT")
        );
        assertEquals("DRAFT", draft.status());

        CourseDto inactive = courseService.create(
                new CourseRequest(1L, 1L, "Inactive Course", "Desc", new BigDecimal("1000.00"), "INACTIVE")
        );
        assertEquals("INACTIVE", inactive.status());
    }

    @Test
    void updateRejectsActivatingCourseWithZeroLessons() {
        stubActiveInstructorAndCategory();
        Course existing = new Course();
        existing.setId(21L);
        existing.setInstructorId(1L);
        existing.setCategoryId(1L);
        existing.setStatus("DRAFT");
        when(courseRepository.findById(21L)).thenReturn(Optional.of(existing));
        when(lessonRepository.countByCourseId(21L)).thenReturn(0L);

        var req = new CourseRequest(1L, 1L, "Computer Networking", "Desc", new BigDecimal("1500.00"), "ACTIVE");
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> courseService.update(21L, req));
        assertEquals("Add at least one lesson before publishing this course.", ex.getMessage());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void updateAllowsActivatingCourseWhenLessonExists() {
        stubActiveInstructorAndCategory();
        Course existing = new Course();
        existing.setId(21L);
        existing.setInstructorId(1L);
        existing.setCategoryId(1L);
        existing.setStatus("DRAFT");
        when(courseRepository.findById(21L)).thenReturn(Optional.of(existing));
        when(lessonRepository.countByCourseId(21L)).thenReturn(1L);
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));

        CourseDto updated = courseService.update(
                21L,
                new CourseRequest(1L, 1L, "Computer Networking", "Desc", new BigDecimal("1500.00"), "ACTIVE")
        );
        assertEquals("ACTIVE", updated.status());
    }
}
