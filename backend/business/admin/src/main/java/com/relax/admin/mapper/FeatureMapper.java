package com.relax.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.admin.domain.entity.FeatureDO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * 产品特性展示表 Mapper 接口
 * </p>
 *
 * @author slnt23
 * @since 2026-04-24 17:13:37
 */
@Mapper
public interface FeatureMapper extends BaseMapper<FeatureDO> {
    List<FeatureDO> selectLists();
}
