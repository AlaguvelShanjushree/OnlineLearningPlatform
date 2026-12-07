package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.InstructorDto;
import com.onlinelearning.dto.CatalogDtos.InstructorRequest;
import com.onlinelearning.entity.Instructor;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.InstructorRepository;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstructorService {

    private final InstructorRepository instructors;

    public InstructorService(InstructorRepository instructors) {
        this.instructors = instructors;
    }

    @Transactional(readOnly = true)
    public Page<InstructorDto> search(String status, String search, Pageable pageable) {
        String normStatus = (status == null || status.isBlank()) ? null : status.trim();
        String pattern = (search == null || search.isBlank()) ? null : "%" + search.trim().toLowerCase() + "%";
        return instructors.search(normStatus, pattern, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public InstructorDto get(Long id) {
        SecurityUtils.requireAdminOrSelfInstructor(id);
        return toDto(instructors.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found: " + id)));
    }

    @Transactional
    public InstructorDto create(InstructorRequest request) {
        String email = request.email().trim().toLowerCase();
        if (instructors.findByEmailIgnoreCase(email).isPresent()) {
            throw new DuplicateResourceException("Instructor email already exists: " + email);
        }
        Instructor instructor = new Instructor();
        instructor.setFirstName(request.firstName().trim());
        instructor.setLastName(request.lastName().trim());
        instructor.setEmail(email);
        instructor.setRevenueSharePct(request.revenueSharePct());
        instructor.setStatus(request.status() == null ? "ACTIVE" : request.status().toUpperCase());
        return toDto(instructors.save(instructor));
    }

    @Transactional
    public InstructorDto update(Long id, InstructorRequest request) {
        Instructor instructor = instructors.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found: " + id));
        String email = request.email().trim().toLowerCase();
        instructors.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Instructor email already exists: " + email);
            }
        });
        instructor.setFirstName(request.firstName().trim());
        instructor.setLastName(request.lastName().trim());
        instructor.setEmail(email);
        instructor.setRevenueSharePct(request.revenueSharePct());
        if (request.status() != null) {
            instructor.setStatus(request.status().toUpperCase());
        }
        return toDto(instructors.save(instructor));
    }

    @Transactional
    public void deactivate(Long id) {
        Instructor instructor = instructors.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor not found: " + id));
        instructor.setStatus("INACTIVE");
        instructors.save(instructor);
    }

    private InstructorDto toDto(Instructor i) {
        return new InstructorDto(
                i.getId(),
                i.getFirstName(),
                i.getLastName(),
                i.getFirstName() + " " + i.getLastName(),
                i.getEmail(),
                i.getRevenueSharePct(),
                i.getStatus()
        );
    }
}
