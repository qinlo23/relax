package com.relax.requirement.domain.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 创建或代登记，原始内容创建后不可变。 */
public record CreateRequirementDTO(
        @NotBlank @Size(max = 200) String title,
        @NotBlank String type,
        @NotBlank @Size(max = 20000) String description,
        LocalDate expectedDate,
        Long requesterId,
        Boolean oral,
        @Size(max = 2000) String registrationReason,
        LocalDateTime actualStart,
        @Size(max = 5) List<Long> attachmentIds) {}
