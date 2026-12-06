package com.relax.owl.user.domain.dto;

import lombok.Data;
import java.time.LocalDate;

/** 授权审计分页筛选。 */
@Data
public class AuthorizationAuditQuery {
    private int page = 1;
    private int size = 20;
    private Long operatorId;
    private String action;
    private String targetType;
    private Long targetId;
    private LocalDate from;
    private LocalDate to;
}
