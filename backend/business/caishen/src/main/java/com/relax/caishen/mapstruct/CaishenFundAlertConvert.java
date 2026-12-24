package com.relax.caishen.mapstruct;

import com.relax.caishen.domain.entity.CaishenFundAlertDO;
import com.relax.caishen.domain.vo.FundAlertVO;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 提醒规则与 VO 转换。fundCode / fundName 由 service 关联查询后填充。
 *
 * @author slnt23
 * @since 2026/8/23
 */
@Mapper(componentModel = "spring")
public interface CaishenFundAlertConvert {

    @Mapping(target = "fundCode", ignore = true)
    @Mapping(target = "fundName", ignore = true)
    FundAlertVO toVO(CaishenFundAlertDO alert);

    List<FundAlertVO> toVOList(List<CaishenFundAlertDO> alerts);
}
