package com.relax.user.mapstruct;

import com.relax.user.domain.entity.BlogSettingsDO;
import com.relax.user.domain.vo.BlogAboutVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BlogSettingsConvert {

    @Mapping(target = "bio", ignore = true)
    BlogAboutVO toAboutVO(BlogSettingsDO settings);
}
