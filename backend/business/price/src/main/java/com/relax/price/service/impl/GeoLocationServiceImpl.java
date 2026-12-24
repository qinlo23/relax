package com.relax.price.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.relax.price.domain.entity.GeoLocationDO;
import com.relax.price.mapper.GeoLocationMapper;
import com.relax.price.service.GeoLocationService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 地理位置表 服务实现类
 * </p>
 *
 * @author slnt23
 * @since 2026-04-12 20:43:32
 */
@Service
public class GeoLocationServiceImpl extends ServiceImpl<GeoLocationMapper, GeoLocationDO>
        implements GeoLocationService {}
