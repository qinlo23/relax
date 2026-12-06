package com.relax.owl.requirement.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/** RequirementVersion 持久化记录。 */
@Data
@TableName("t_requirement_version")
public class RequirementVersionDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long requirementId;
    private Integer versionNumber;
    private String title;
    private String background;
    private String goal;
    private String users;
    private String scenario;
    private String features;
    private String rules;
    private String exceptions;
    private String acceptance;
    private String reason;
    private Boolean published;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
}
