package com.onlinelearning.security;

import com.onlinelearning.exception.UnauthorizedActionException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static AuthenticatedUser currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new UnauthorizedActionException("Authentication is required.");
        }
        return user;
    }

    public static void requireAdminOrSelfLearner(Long learnerId) {
        AuthenticatedUser user = currentUser();
        if (user.isAdmin()) return;
        if (user.isLearner() && learnerId != null && learnerId.equals(user.learnerId())) return;
        throw new UnauthorizedActionException("You are not authorized to access this learner's resources.");
    }

    public static void requireAdminOrSelfInstructor(Long instructorId) {
        AuthenticatedUser user = currentUser();
        if (user.isAdmin()) return;
        if (user.isInstructor() && instructorId != null && instructorId.equals(user.instructorId())) return;
        throw new UnauthorizedActionException("You are not authorized to access this instructor's resources.");
    }
}
