package com.relax.owl.requirement.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/** RequirementRecord 持久化记录。 */
@Data
@TableName("t_requirement_record")
public class RequirementRecordDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long requirementId;
    private String kind;
    private String action;
    private String content;
    private String beforeValue;
    private String afterValue;
    private Integer versionNumber;
    private String operatorName;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
}
