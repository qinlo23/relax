package com.relax.owl.requirement.domain.dto;

import lombok.Data;
import java.time.LocalDate;

/** 列表组合筛选。 */
@Data
public class RequirementQueryDTO {
    private int page = 1;
    private int size = 20;
    private String keyword;
    private String status;
    private String type;
    private String priority;
    private Long requesterId;
    private Long ownerId;
    private Long developerId;
    private LocalDate from;
    private LocalDate to;
    private String sort = "updateTime";
    private String direction = "desc";
    private Boolean todo;
}
