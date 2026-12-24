package com.relax.requirement.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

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
