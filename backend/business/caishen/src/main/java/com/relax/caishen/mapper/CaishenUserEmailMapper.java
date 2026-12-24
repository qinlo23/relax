package com.relax.caishen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.caishen.domain.entity.CaishenUserEmailDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * user 表最小映射（id + email），供定时任务批量取收件邮箱。
 *
 * @author slnt23
 * @since 2026/8/23
 */
@Mapper
public interface CaishenUserEmailMapper extends BaseMapper<CaishenUserEmailDO> {}
