package com.onlinelearning.service;

import com.onlinelearning.dto.CatalogDtos.LearnerDto;
import com.onlinelearning.dto.CatalogDtos.LearnerRequest;
import com.onlinelearning.entity.Learner;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.LearnerRepository;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class LearnerService {

    private final LearnerRepository learners;

    public LearnerService(LearnerRepository learners) {
        this.learners = learners;
    }

    @Transactional(readOnly = true)
    public Page<LearnerDto> search(String status, String search, Pageable pageable) {
        String normStatus = (status == null || status.isBlank()) ? null : status.trim();
        String pattern = (search == null || search.isBlank()) ? null : "%" + search.trim().toLowerCase() + "%";
        return learners.search(normStatus, pattern, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public LearnerDto get(Long id) {
        SecurityUtils.requireAdminOrSelfLearner(id);
        return toDto(learners.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found: " + id)));
    }

    @Transactional
    public LearnerDto create(LearnerRequest request) {
        String email = request.email().trim().toLowerCase();
        if (learners.findByEmailIgnoreCase(email).isPresent()) {
            throw new DuplicateResourceException("Learner email already exists: " + email);
        }
        Learner learner = new Learner();
        learner.setFirstName(request.firstName().trim());
        learner.setLastName(request.lastName().trim());
        learner.setEmail(email);
        learner.setStatus(request.status() == null ? "ACTIVE" : request.status().toUpperCase());
        learner.setRegisteredAt(Instant.now());
        return toDto(learners.save(learner));
    }

    @Transactional
    public LearnerDto update(Long id, LearnerRequest request) {
        SecurityUtils.requireAdminOrSelfLearner(id);
        Learner learner = learners.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found: " + id));
        String email = request.email().trim().toLowerCase();
        learners.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Learner email already exists: " + email);
            }
        });
        learner.setFirstName(request.firstName().trim());
        learner.setLastName(request.lastName().trim());
        learner.setEmail(email);
        if (request.status() != null && SecurityUtils.currentUser().isAdmin()) {
            learner.setStatus(request.status().toUpperCase());
        }
        return toDto(learners.save(learner));
    }

    @Transactional
    public void deactivate(Long id) {
        Learner learner = learners.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Learner not found: " + id));
        learner.setStatus("INACTIVE");
        learners.save(learner);
    }

    private LearnerDto toDto(Learner l) {
        return new LearnerDto(
                l.getId(),
                l.getFirstName(),
                l.getLastName(),
                l.getFirstName() + " " + l.getLastName(),
                l.getEmail(),
                l.getRegisteredAt(),
                l.getStatus()
        );
    }
}
