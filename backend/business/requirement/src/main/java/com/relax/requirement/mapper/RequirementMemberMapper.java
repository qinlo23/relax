package com.relax.requirement.mapper;

import com.relax.requirement.domain.vo.RequirementMemberVO;
import java.util.List;
import org.apache.ibatis.annotations.*;

/** 候选人的能力按所有启用角色的权限并集计算。 */
@Mapper
public interface RequirementMemberMapper {
    String ORGANIZER = """
        (EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id
          WHERE ur.user_id=u.id AND r.enabled=1 AND r.role_code='SUPER_ADMIN') OR (
          EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id JOIN user_role_permission rp ON rp.role_id=r.id JOIN user_permission p ON p.id=rp.permission_id WHERE ur.user_id=u.id AND r.enabled=1 AND p.code='requirement:organize')
          AND EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id JOIN user_role_permission rp ON rp.role_id=r.id JOIN user_permission p ON p.id=rp.permission_id WHERE ur.user_id=u.id AND r.enabled=1 AND p.code='requirement:read')
          AND EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id JOIN user_role_permission rp ON rp.role_id=r.id JOIN user_permission p ON p.id=rp.permission_id WHERE ur.user_id=u.id AND r.enabled=1 AND p.code='admin:access')))
        """;
    String DEVELOPER = """
        (EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id
          WHERE ur.user_id=u.id AND r.enabled=1 AND r.role_code='SUPER_ADMIN') OR (
          EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id JOIN user_role_permission rp ON rp.role_id=r.id JOIN user_permission p ON p.id=rp.permission_id WHERE ur.user_id=u.id AND r.enabled=1 AND p.code='requirement:develop')
          AND EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id JOIN user_role_permission rp ON rp.role_id=r.id JOIN user_permission p ON p.id=rp.permission_id WHERE ur.user_id=u.id AND r.enabled=1 AND p.code='requirement:read')
          AND EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id JOIN user_role_permission rp ON rp.role_id=r.id JOIN user_permission p ON p.id=rp.permission_id WHERE ur.user_id=u.id AND r.enabled=1 AND p.code='admin:access')))
        """;
    String PROJECTION = "u.id, COALESCE(NULLIF(u.nickname,''),u.username) AS name, " + ORGANIZER + " AS organizer, "
            + DEVELOPER + " AS developer ";

    @Select("SELECT " + PROJECTION + " FROM user_account u WHERE u.status=0 AND "
            + " (#{keyword} IS NULL OR u.username LIKE CONCAT('%',#{keyword},'%') OR u.nickname LIKE CONCAT('%',#{keyword},'%'))"
            + " AND (#{capability}='' OR (#{capability}='organize' AND " + ORGANIZER
            + ") OR (#{capability}='develop' AND " + DEVELOPER + ")) ORDER BY u.id LIMIT 50")
    List<RequirementMemberVO> search(@Param("keyword") String keyword, @Param("capability") String capability);

    @Select("SELECT " + PROJECTION + " FROM user_account u WHERE u.status=0 AND u.id=#{id}")
    RequirementMemberVO find(Long id);
}
