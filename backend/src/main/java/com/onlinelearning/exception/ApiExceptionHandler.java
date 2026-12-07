package com.onlinelearning.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fe -> fe.getDefaultMessage() == null ? "Invalid value" : fe.getDefaultMessage(),
                        (first, second) -> first
                ));
        return ResponseEntity.badRequest()
                .body(ApiErrorResponse.validation("Please check the submitted input fields.", errors));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.of(404, "Not Found", ex.getMessage()));
    }

    @ExceptionHandler({DuplicateResourceException.class, PayoutConflictException.class})
    public ResponseEntity<ApiErrorResponse> handleConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of(409, "Conflict", ex.getMessage()));
    }

    @ExceptionHandler({BusinessRuleException.class, IllegalArgumentException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiErrorResponse> handleBadRequest(Exception ex) {
        return ResponseEntity.badRequest()
                .body(ApiErrorResponse.of(400, "Bad Request", ex.getMessage()));
    }

    @ExceptionHandler({UnauthorizedActionException.class, AccessDeniedException.class})
    public ResponseEntity<ApiErrorResponse> handleForbidden(Exception ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiErrorResponse.of(403, "Forbidden", ex.getMessage()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthorized(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of(401, "Unauthorized", ex.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        return translateDatabaseError(extractRootMessage(ex), false);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleDataAccess(DataAccessException ex) {
        String dbMessage = extractRootMessage(ex);
        if (dbMessage.contains("ORA-00942")) {
            log.error("Missing table error: {}", dbMessage);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiErrorResponse.of(503, "Schema Migration Required",
                            "A required extension table (such as APP_USERS or QUIZ_QUESTIONS) has not been created yet. Please review and run database/migration_scripts/001_add_application_auth_and_quiz_support.sql."));
        }
        return translateDatabaseError(dbMessage, true);
    }

    private ResponseEntity<ApiErrorResponse> translateDatabaseError(String dbMessage, boolean fallbackServerError) {
        log.warn("Database error/trigger response: {}", dbMessage);
        if (dbMessage.contains("ORA-20001")) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(400, "Coupon Invalid", "Coupon is inactive."));
        }
        if (dbMessage.contains("ORA-20002")) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(400, "Coupon Expired", "Coupon is expired or not yet valid."));
        }
        if (dbMessage.contains("ORA-20003")) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(400, "Coupon Limit Reached", "Coupon usage limit has been exceeded."));
        }
        if (dbMessage.contains("ORA-20004")) {
            return ResponseEntity.badRequest().body(ApiErrorResponse.of(400, "Coupon Already Used", "Single-use coupon has already been used."));
        }
        if (dbMessage.contains("ORA-00001") || dbMessage.contains("UQ_")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiErrorResponse.of(409, "Duplicate Record", mapUniqueConstraintMessage(dbMessage)));
        }
        if (dbMessage.contains("ORA-02290") || dbMessage.contains("CHK_")) {
            return ResponseEntity.badRequest()
                    .body(ApiErrorResponse.of(400, "Constraint Violation", "Submitted value violates a database check constraint."));
        }
        if (dbMessage.contains("ORA-02291") || dbMessage.contains("ORA-02292")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiErrorResponse.of(409, "Reference Error", "Operation references a missing or in-use parent record."));
        }
        if (fallbackServerError) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiErrorResponse.of(500, "Database Error", "A database operation failed. Please check server logs."));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.of(409, "Database Conflict", "The request conflicts with existing database constraints."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex) {
        log.error("Unexpected server error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.of(500, "Internal Server Error", "An unexpected error occurred."));
    }

    private String mapUniqueConstraintMessage(String msg) {
        if (msg.contains("UQ_LEARNER_COURSE")) return "Learner is already enrolled in this course.";
        if (msg.contains("UQ_COURSE_LESSON_ORDER")) return "A lesson with this order number already exists for this course.";
        if (msg.contains("UQ_CERTIFICATE_LEARNER_COURSE")) return "A certificate has already been issued for this learner and course.";
        if (msg.contains("UQ_INSTRUCTOR_MONTH")) return "A payout record already exists for this instructor and month.";
        if (msg.contains("UQ_LEARNER_LESSON")) return "Progress already exists for this learner and lesson.";
        return "A record with the same unique identifier already exists.";
    }

    private String extractRootMessage(Throwable ex) {
        Throwable curr = ex;
        StringBuilder sb = new StringBuilder();
        while (curr != null) {
            if (curr instanceof SQLException sqlEx && sqlEx.getMessage() != null) {
                sb.append(sqlEx.getMessage()).append(' ');
            } else if (curr.getMessage() != null) {
                sb.append(curr.getMessage()).append(' ');
            }
            curr = curr.getCause();
        }
        return sb.toString();
    }
}
