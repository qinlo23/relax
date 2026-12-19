package com.relax.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import com.relax.user.domain.entity.BlogSettingsDO;

@Mapper
public interface BlogSettingsMapper extends BaseMapper<BlogSettingsDO> {
}