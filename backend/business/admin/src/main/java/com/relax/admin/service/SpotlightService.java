package com.relax.admin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.relax.admin.domain.dto.SpotlightDTO;
import com.relax.admin.domain.entity.SpotlightDO;
import com.relax.admin.domain.vo.SpotlightVO;
import com.relax.common.result.ResultPage;
import java.util.List;

/**
 * <p>
 * 首页焦点展示项目表 服务类
 * </p>
 *
 * @author slnt23
 * @since 2026-04-24 17:13:37
 */
public interface SpotlightService extends IService<SpotlightDO> {
    List<SpotlightVO> listByOrder();

    ResultPage<SpotlightVO> page(long pageNum, long pageSize);

    SpotlightVO getById(Long id);

    int create(SpotlightDTO dto);

    Boolean update(SpotlightDTO dto);

    Boolean deleteById(Long id);
}
