package com.relax.requirement.domain.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 各业务动作的输入，服务端按动作校验必填条件。 */
public record RequirementActionDTO(
        @NotNull Long revision,
        Integer versionNumber,
        @Size(max = 20000) String content,
        String priority,
        Long ownerId,
        Long developerId,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        LocalDateTime actualStart,
        LocalDateTime actualEnd,
        @DecimalMin("0.01") @DecimalMax("99999") BigDecimal estimatedDays,
        @Min(0) @Max(100) Integer progress,
        @Size(max = 5) List<Long> attachmentIds) {}
