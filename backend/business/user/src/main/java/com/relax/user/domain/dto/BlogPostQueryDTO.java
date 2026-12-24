package com.relax.user.domain.dto;

import com.relax.common.domain.dto.PageDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(name = "博客文章分页查询参数")
public class BlogPostQueryDTO extends PageDTO {

    @Schema(description = "是否包含草稿")
    private Boolean includeDraft;
}
