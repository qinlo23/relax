package com.relax.price.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.relax.price.domain.entity.PriceItemMediaDO;
import com.relax.price.mapper.PriceItemMediaMapper;
import com.relax.price.service.PriceItemMediaService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 价格文件扩展表 服务实现类
 * </p>
 *
 * @author slnt23
 * @since 2026-04-24 17:35:00
 */
@Service
public class PriceItemMediaServiceImpl extends ServiceImpl<PriceItemMediaMapper, PriceItemMediaDO>
        implements PriceItemMediaService {}
