package com.relax.requirement.domain.vo;

import com.relax.requirement.domain.entity.*;
import java.util.List;

/** 附件不暴露对象路径，下载单独鉴权。 */
public record RequirementDetailVO(
        RequirementDO requirement,
        RequirementVersionDO draft,
        List<RequirementVersionDO> versions,
        List<RequirementRecordDO> records,
        List<AttachmentVO> attachments,
        List<String> actions) {
    public record AttachmentVO(Long id, Long recordId, String fileName, Long fileSize) {}
}
