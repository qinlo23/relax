package com.relax.owl.requirement.mapper;

import com.relax.owl.requirement.domain.vo.RequirementMemberVO;
import org.apache.ibatis.annotations.*;
import java.util.List;

/** 仅向工单后台提供必要的有效成员信息。 */
@Mapper
public interface RequirementMemberMapper {
    @Select("""
        SELECT u.id, COALESCE(NULLIF(u.nickname,''),u.username) AS name,
          EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id
            WHERE ur.user_id=u.id AND r.role_code='SUPER_ADMIN' AND r.enabled=1) AS administrator
        FROM user_account u WHERE u.status=0 AND
          (#{keyword} IS NULL OR u.username LIKE CONCAT('%',#{keyword},'%')
           OR u.nickname LIKE CONCAT('%',#{keyword},'%'))
          AND (#{administrators}=FALSE OR EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id
            WHERE ur.user_id=u.id AND r.role_code='SUPER_ADMIN' AND r.enabled=1)) ORDER BY u.id LIMIT 50
        """)
    List<RequirementMemberVO> search(@Param("keyword") String keyword, @Param("administrators") boolean administrators);

    @Select("""
        SELECT u.id, COALESCE(NULLIF(u.nickname,''),u.username) AS name,
          EXISTS(SELECT 1 FROM user_account_role ur JOIN user_role r ON ur.role_id=r.id
            WHERE ur.user_id=u.id AND r.role_code='SUPER_ADMIN' AND r.enabled=1) AS administrator
        FROM user_account u WHERE u.status=0 AND u.id=#{id}
        """)
    RequirementMemberVO find(Long id);
}
