package com.onlinelearning.controller;

import com.onlinelearning.dto.CatalogDtos.LessonDto;
import com.onlinelearning.dto.CatalogDtos.LessonRequest;
import com.onlinelearning.service.LessonService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping("/api/courses/{courseId}/lessons")
    public List<LessonDto> listForCourse(@PathVariable Long courseId) {
        return lessonService.listForCourse(courseId);
    }

    @GetMapping("/api/lessons/{id}")
    public LessonDto get(@PathVariable Long id) {
        return lessonService.get(id);
    }

    @PostMapping("/api/lessons")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<LessonDto> create(@Valid @RequestBody LessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(lessonService.create(request));
    }

    @PutMapping("/api/lessons/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public LessonDto update(@PathVariable Long id, @Valid @RequestBody LessonRequest request) {
        return lessonService.update(id, request);
    }

    @DeleteMapping("/api/lessons/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        lessonService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
