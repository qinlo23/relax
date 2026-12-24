package com.relax.requirement.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/** Requirement 持久化记录。 */
@Data
@TableName("t_requirement")
public class RequirementDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String number;
    private String title;
    private String type;
    private String originalDescription;
    private Long requesterId;
    private String requesterName;
    private Long registrarId;
    private String source;
    private String registrationReason;
    private String status;
    private String priority;
    private Long ownerId;
    private String ownerName;
    private Long developerId;
    private String developerName;
    private LocalDate expectedDate;
    private LocalDate plannedStart;
    private LocalDate plannedEnd;
    private LocalDateTime actualStart;
    private LocalDateTime actualEnd;
    private BigDecimal estimatedDays;
    private Integer progress;
    private Integer publishedVersion;
    private Integer confirmedVersion;
    private Long revision;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
}
