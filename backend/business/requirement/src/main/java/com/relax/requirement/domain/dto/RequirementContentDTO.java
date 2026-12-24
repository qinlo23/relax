package com.relax.requirement.domain.dto;

import jakarta.validation.constraints.*;

/** 正式需求草稿与发布内容。 */
public record RequirementContentDTO(
        @NotNull Long revision,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 20000) String background,
        @Size(max = 20000) String goal,
        @Size(max = 20000) String users,
        @Size(max = 20000) String scenario,
        @Size(max = 20000) String features,
        @Size(max = 20000) String rules,
        @Size(max = 20000) String exceptions,
        @Size(max = 20000) String acceptance,
        @Size(max = 2000) String reason) {}
