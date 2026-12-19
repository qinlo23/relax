package com.relax.user.mapstruct;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import com.relax.user.domain.entity.BlogSettingsDO;
import com.relax.user.domain.vo.BlogAboutVO;

@Mapper(componentModel = "spring")
public interface BlogSettingsConvert {

    @Mapping(target = "bio", ignore = true)
    BlogAboutVO toAboutVO(BlogSettingsDO settings);
}