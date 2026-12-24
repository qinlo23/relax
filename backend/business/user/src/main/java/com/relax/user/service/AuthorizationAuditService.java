package com.relax.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.relax.common.exception.BizException;
import com.relax.common.result.ResultStatus;
import com.relax.common.security.CurrentUserContext;
import com.relax.user.domain.dto.AuthorizationAuditQuery;
import com.relax.user.domain.entity.AuthorizationAuditDO;
import com.relax.user.mapper.AuthorizationAuditMapper;
import com.relax.user.mapper.AuthorizationMapper;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** 成功审计与授权业务处于同一事务，写入失败即回滚授权变更。 */
@Service
@RequiredArgsConstructor
public class AuthorizationAuditService {
    private final AuthorizationAuditMapper audits;
    private final AuthorizationMapper authorization;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String action, String targetType, Long targetId, Object before, Object after) {
        var audit = new AuthorizationAuditDO();
        audit.setOperatorId(CurrentUserContext.getUserId());
        audit.setOperatorName(authorization.operatorName(audit.getOperatorId()));
        audit.setAction(action);
        audit.setTargetType(targetType);
        audit.setTargetId(targetId);
        // 调用方只传明确的角色元数据、角色编号或权限编码，禁止传账号对象和凭据。
        try {
            var json = JsonMapper.builder().build();
            audit.setBeforeValue(json.writeValueAsString(before));
            audit.setAfterValue(json.writeValueAsString(after));
        } catch (com.fasterxml.jackson.core.JsonProcessingException error) {
            throw new IllegalStateException("授权审计序列化失败", error);
        }
        String trace = MDC.get("traceId");
        audit.setTraceId(trace == null ? null : trace.substring(0, Math.min(trace.length(), 64)));
        audit.setCreateTime(LocalDateTime.now());
        audits.insert(audit);
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(readOnly = true)
    public Page<AuthorizationAuditDO> page(AuthorizationAuditQuery query) {
        if (query.getFrom() != null && query.getTo() != null && query.getTo().isBefore(query.getFrom()))
            throw new BizException(ResultStatus.PARAMS_INVALID);
        var filter = new LambdaQueryWrapper<AuthorizationAuditDO>()
                .eq(query.getOperatorId() != null, AuthorizationAuditDO::getOperatorId, query.getOperatorId())
                .eq(
                        query.getAction() != null && !query.getAction().isBlank(),
                        AuthorizationAuditDO::getAction,
                        query.getAction())
                .eq(
                        query.getTargetType() != null && !query.getTargetType().isBlank(),
                        AuthorizationAuditDO::getTargetType,
                        query.getTargetType())
                .eq(query.getTargetId() != null, AuthorizationAuditDO::getTargetId, query.getTargetId())
                .ge(query.getFrom() != null, AuthorizationAuditDO::getCreateTime, query.getFrom())
                .lt(
                        query.getTo() != null,
                        AuthorizationAuditDO::getCreateTime,
                        query.getTo() == null ? null : query.getTo().plusDays(1))
                .orderByDesc(AuthorizationAuditDO::getCreateTime)
                .orderByDesc(AuthorizationAuditDO::getId);
        return audits.selectPage(new Page<>(Math.max(1, query.getPage()), Math.clamp(query.getSize(), 1, 100)), filter);
    }
}
