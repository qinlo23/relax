package com.relax.requirement.service;

import java.util.*;

/** 显式状态机；无通用状态修改入口。 */
public final class RequirementWorkflow {
    public static final List<String> STATUSES = List.of(
            "DRAFT",
            "CONFIRMING",
            "ASSESSING",
            "SCHEDULING",
            "DEVELOPING",
            "ACCEPTING",
            "COMPLETED",
            "REJECTED",
            "CANCELLED");

    private RequirementWorkflow() {}

    public static boolean terminal(String status) {
        return Set.of("COMPLETED", "REJECTED", "CANCELLED").contains(status);
    }

    public static List<String> actions(String status, boolean admin, boolean requester) {
        if (terminal(status)) return List.of();
        var result = new ArrayList<String>();
        result.add("comment");
        if (admin) {
            result.addAll(List.of("draft", "publish", "metadata", "cancel"));
            if (List.of("DRAFT", "CONFIRMING", "ASSESSING", "SCHEDULING").contains(status)) result.add("reject");
            switch (status) {
                case "ASSESSING" -> result.add("assess");
                case "SCHEDULING" -> result.addAll(List.of("schedule", "start"));
                case "DEVELOPING" -> result.addAll(List.of("progress", "deliver"));
                default -> {}
            }
        }
        if (requester) {
            if (status.equals("CONFIRMING")) result.addAll(List.of("confirm", "revise"));
            if (status.equals("ACCEPTING")) result.addAll(List.of("accept", "return"));
            if (!admin
                    && List.of("DRAFT", "CONFIRMING", "ASSESSING", "SCHEDULING").contains(status)) result.add("cancel");
        }
        return List.copyOf(result);
    }
}
