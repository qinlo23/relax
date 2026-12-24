package com.relax.requirement.service;

import com.relax.common.security.PermissionChecks;
import java.util.*;

/** 工单操作权限与状态约束分离，前端动作和后端执行共用此映射。 */
public final class RequirementAccess {
    public static final String READ = "requirement:read";
    public static final String CREATE = "requirement:create";
    public static final String ORGANIZE = "requirement:organize";
    public static final String ASSIGN = "requirement:assign";
    public static final String PLAN = "requirement:plan";
    public static final String DEVELOP = "requirement:develop";
    public static final String CLOSE = "requirement:close";
    public static final String COMMENT = "requirement:comment";
    public static final Set<String> WRITE = Set.of(CREATE, ORGANIZE, ASSIGN, PLAN, DEVELOP, CLOSE, COMMENT);
    private static final Map<String, String> ACTIONS = Map.ofEntries(
            Map.entry("draft", ORGANIZE),
            Map.entry("publish", ORGANIZE),
            Map.entry("metadata", ASSIGN),
            Map.entry("assess", PLAN),
            Map.entry("schedule", PLAN),
            Map.entry("start", DEVELOP),
            Map.entry("progress", DEVELOP),
            Map.entry("deliver", DEVELOP),
            Map.entry("reject", CLOSE),
            Map.entry("cancel", CLOSE),
            Map.entry("comment", COMMENT));

    private RequirementAccess() {}

    public static boolean can(String permission) {
        return PermissionChecks.has("ROLE_SUPER_ADMIN")
                || (PermissionChecks.has("admin:access")
                        && PermissionChecks.has(READ)
                        && PermissionChecks.has(permission));
    }

    public static void require(String permission) {
        RequirementService.require(can(permission), 403, "缺少工单操作权限：" + permission);
    }

    public static void requireUpload() {
        RequirementService.require(WRITE.stream().anyMatch(RequirementAccess::can), 403, "只读工单权限不能上传附件");
    }

    public static void requireAction(String action) {
        String permission = ACTIONS.get(action);
        // 本人确认和验收另由归属和状态约束控制，不能授权他人代操作。
        if (permission != null) require(permission);
        else
            RequirementService.require(
                    Set.of("confirm", "revise", "accept", "return").contains(action), 400, "未知工单操作");
    }

    public static List<String> actions(String status, boolean management, boolean requester) {
        var actions = RequirementWorkflow.actions(status, management, requester);
        return !management
                ? actions
                : actions.stream()
                        .filter(action -> !ACTIONS.containsKey(action) || can(ACTIONS.get(action)))
                        .toList();
    }
}
