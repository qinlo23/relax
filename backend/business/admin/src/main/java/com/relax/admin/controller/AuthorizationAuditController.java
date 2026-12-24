package com.relax.admin.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.relax.common.result.Result;
import com.relax.user.domain.dto.AuthorizationAuditQuery;
import com.relax.user.domain.entity.AuthorizationAuditDO;
import com.relax.user.service.AuthorizationAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** 授权审计查询，仅上帝管理员可访问。 */
@RestController
@RequestMapping("/api/admin/authorization-audits")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AuthorizationAuditController {
    private final AuthorizationAuditService audits;

    @GetMapping
    public Result<Page<AuthorizationAuditDO>> page(@ModelAttribute AuthorizationAuditQuery query) {
        return Result.success(audits.page(query));
    }
}
