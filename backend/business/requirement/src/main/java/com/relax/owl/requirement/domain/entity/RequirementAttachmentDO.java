package com.relax.owl.requirement.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/** RequirementAttachment 持久化记录。 */
@Data
@TableName("t_requirement_attachment")
public class RequirementAttachmentDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long requirementId;
    private Long recordId;
    private String fileName;
    private String objectName;
    private Long fileSize;
    private String contentType;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
}
