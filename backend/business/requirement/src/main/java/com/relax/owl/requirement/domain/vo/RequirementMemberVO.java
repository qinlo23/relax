package com.relax.owl.requirement.domain.vo;

/** 候选负责人能力来自有效权限，不依赖角色名称。 */
public record RequirementMemberVO(Long id, String name, boolean organizer, boolean developer) { }
