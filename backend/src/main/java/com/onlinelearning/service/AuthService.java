package com.onlinelearning.service;

import com.onlinelearning.dto.AuthDtos.*;
import com.onlinelearning.entity.AppUser;
import com.onlinelearning.entity.Instructor;
import com.onlinelearning.entity.Learner;
import com.onlinelearning.exception.DuplicateResourceException;
import com.onlinelearning.exception.ResourceNotFoundException;
import com.onlinelearning.repository.AppUserRepository;
import com.onlinelearning.repository.InstructorRepository;
import com.onlinelearning.repository.LearnerRepository;
import com.onlinelearning.security.AuthenticatedUser;
import com.onlinelearning.security.JwtService;
import com.onlinelearning.security.SecurityUtils;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final AppUserRepository users;
    private final LearnerRepository learners;
    private final InstructorRepository instructors;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserRepository users,
                       LearnerRepository learners,
                       InstructorRepository instructors,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.users = users;
        this.learners = learners;
        this.instructors = instructors;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerLearner(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.findByEmailIgnoreCase(email).isPresent() || learners.findByEmailIgnoreCase(email).isPresent()) {
            throw new DuplicateResourceException("An account with this email is already registered.");
        }

        Learner learner = new Learner();
        learner.setFirstName(request.firstName().trim());
        learner.setLastName(request.lastName().trim());
        learner.setEmail(email);
        learner.setRegisteredAt(Instant.now());
        learner.setStatus("ACTIVE");
        learner = learners.saveAndFlush(learner);

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("LEARNER");
        user.setLearnerId(learner.getId());
        user.setActive("Y");
        user.setCreatedAt(Instant.now());
        user = users.saveAndFlush(user);

        String token = jwtService.generateToken(user);
        String fullName = learner.getFirstName() + " " + learner.getLastName();
        return new AuthResponse(token, user.getRole(), user.getId(), user.getEmail(),
                fullName, user.getLearnerId(), user.getInstructorId());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        AppUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!"Y".equalsIgnoreCase(user.getActive())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password.");
        }

        String token = jwtService.generateToken(user);
        String fullName = resolveFullName(user);
        return new AuthResponse(token, user.getRole(), user.getId(), user.getEmail(),
                fullName, user.getLearnerId(), user.getInstructorId());
    }

    @Transactional(readOnly = true)
    public UserProfileDto currentProfile() {
        AuthenticatedUser principal = SecurityUtils.currentUser();
        AppUser user = users.findById(principal.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return new UserProfileDto(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                resolveFullName(user),
                user.getLearnerId(),
                user.getInstructorId(),
                user.getActive()
        );
    }

    private String resolveFullName(AppUser user) {
        if (user.getLearnerId() != null) {
            return learners.findById(user.getLearnerId())
                    .map(l -> l.getFirstName() + " " + l.getLastName())
                    .orElse(user.getEmail());
        }
        if (user.getInstructorId() != null) {
            return instructors.findById(user.getInstructorId())
                    .map(i -> i.getFirstName() + " " + i.getLastName())
                    .orElse(user.getEmail());
        }
        return "Administrator";
    }
}
