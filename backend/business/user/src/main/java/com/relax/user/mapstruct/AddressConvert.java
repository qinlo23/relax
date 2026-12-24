package com.relax.user.mapstruct;

import com.relax.user.domain.entity.UserAddressDO;
import com.relax.user.domain.vo.AddressVO;
import java.util.List;
import org.mapstruct.Mapper;

/**
 * [UPGRADE] 地址实体转换器。
 */
@Mapper(componentModel = "spring")
public interface AddressConvert {

    AddressVO toVO(UserAddressDO addressDO);

    List<AddressVO> toVOList(List<UserAddressDO> addressDOList);
}
