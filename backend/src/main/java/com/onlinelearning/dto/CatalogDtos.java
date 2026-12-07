package com.onlinelearning.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class CatalogDtos {
    private CatalogDtos() {}

    public record CategoryRequest(
            @NotBlank(message = "Category name is required") @Size(max = 100) String name,
            @Size(max = 500) String description,
            @Pattern(regexp = "ACTIVE|INACTIVE", message = "Status must be ACTIVE or INACTIVE") String status
    ) {}

    public record CategoryDto(Long id, String name, String description, String status) {}

    public record InstructorRequest(
            @NotBlank @Size(max = 50) String firstName,
            @NotBlank @Size(max = 50) String lastName,
            @Email @NotBlank @Size(max = 150) String email,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal revenueSharePct,
            @Pattern(regexp = "ACTIVE|INACTIVE", message = "Status must be ACTIVE or INACTIVE") String status
    ) {}

    public record InstructorDto(
            Long id,
            String firstName,
            String lastName,
            String fullName,
            String email,
            BigDecimal revenueSharePct,
            String status
    ) {}

    public record LearnerRequest(
            @NotBlank @Size(max = 50) String firstName,
            @NotBlank @Size(max = 50) String lastName,
            @Email @NotBlank @Size(max = 150) String email,
            @Pattern(regexp = "ACTIVE|INACTIVE", message = "Status must be ACTIVE or INACTIVE") String status
    ) {}

    public record LearnerDto(
            Long id,
            String firstName,
            String lastName,
            String fullName,
            String email,
            Instant registeredAt,
            String status
    ) {}

    public record CourseRequest(
            @NotNull(message = "Instructor ID is required") Long instructorId,
            @NotNull(message = "Category ID is required") Long categoryId,
            @NotBlank(message = "Course title is required") @Size(max = 200) String title,
            @Size(max = 1000) String description,
            @NotNull(message = "Price is required") @DecimalMin("0.00") BigDecimal price,
            @Pattern(regexp = "ACTIVE|INACTIVE|DRAFT", message = "Course status must be ACTIVE, INACTIVE, or DRAFT")
            String status
    ) {}

    public record CourseDto(
            Long id,
            Long instructorId,
            String instructorName,
            Long categoryId,
            String categoryName,
            String title,
            String description,
            BigDecimal price,
            String status,
            Instant createdAt,
            long lessonCount
    ) {}

    public record LessonRequest(
            @NotNull(message = "Course ID is required") Long courseId,
            @NotBlank(message = "Lesson title is required") @Size(max = 200) String title,
            @Size(max = 1000) String description,
            @NotNull(message = "Lesson order is required") @Min(1) Integer lessonOrder,
            @NotNull(message = "Duration is required") @Min(1) Integer durationMinutes
    ) {}

    public record LessonDto(
            Long id,
            Long courseId,
            String title,
            String description,
            Integer lessonOrder,
            Integer durationMinutes,
            Instant createdAt
    ) {}

    public record CouponRequest(
            @NotBlank @Size(max = 50) String code,
            @NotNull @DecimalMin("0.01") @DecimalMax("100.00") BigDecimal discountPct,
            @NotNull LocalDate validFrom,
            @NotNull LocalDate validUntil,
            @NotNull @Min(1) Integer usageLimit,
            @Pattern(regexp = "Y|N", message = "Single use must be Y or N") String singleUse,
            @Pattern(regexp = "ACTIVE|INACTIVE", message = "Coupon status must be ACTIVE or INACTIVE") String status
    ) {}

    public record CouponDto(
            Long id,
            String code,
            BigDecimal discountPct,
            LocalDate validFrom,
            LocalDate validUntil,
            Integer usageLimit,
            Integer timesUsed,
            String singleUse,
            String status
    ) {}

    public record CouponValidationDto(
            boolean valid,
            String code,
            BigDecimal discountPct,
            BigDecimal discountAmount,
            BigDecimal finalAmount,
            String message
    ) {}
}
