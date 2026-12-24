package com.relax.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.relax.user.domain.entity.GalleryDO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 画廊表 Mapper 接口
 * </p>
 *
 * @author slnt23
 * @since 2026-09-02
 */
@Mapper
public interface GalleryMapper extends BaseMapper<GalleryDO> {

    List<GalleryDO> selectListByUserId(@Param("userId") Long userId);
}
