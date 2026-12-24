package com.relax.user.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;
import lombok.Data;

/** 授权审计仅追加，不提供修改或删除接口。 */
@Data
@TableName("t_user_authorization_audit")
public class AuthorizationAuditDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long operatorId;
    private String operatorName;
    private String action;
    private String targetType;
    private Long targetId;
    private String beforeValue;
    private String afterValue;
    private String traceId;
    private LocalDateTime createTime;
}
