package com.relax.user.service;

import com.relax.user.domain.dto.BlogSettingsDTO;
import com.relax.user.domain.vo.BlogSettingsVO;

public interface BlogSettingsService {

    BlogSettingsVO get(Long userId);

    Boolean update(BlogSettingsDTO dto, Long userId);
}
