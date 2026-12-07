package com.onlinelearning.security;

public record AuthenticatedUser(
        Long userId,
        String email,
        String role,
        Long learnerId,
        Long instructorId
) {
    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }

    public boolean isInstructor() {
        return "INSTRUCTOR".equalsIgnoreCase(role);
    }

    public boolean isLearner() {
        return "LEARNER".equalsIgnoreCase(role);
    }
}
