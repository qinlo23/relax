package com.relax.ai.mapstruct;

import com.relax.ai.domain.entity.ConversationDO;
import com.relax.ai.domain.vo.ConversationVO;
import java.util.List;
import org.mapstruct.Mapper;

/**
 * 会话类型转化
 *
 * @author slnt23
 * @since 2026/4/18
 */
@Mapper(componentModel = "spring")
public interface ConversationConvert {

    List<ConversationVO> conversationDOListToConversationVOList(List<ConversationDO> conversationDOS);

    ConversationVO conversationDOToConversationVO(ConversationDO conversationDO);
}
