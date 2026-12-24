package com.relax.requirement.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.relax.common.result.Result;
import com.relax.requirement.domain.dto.*;
import com.relax.requirement.domain.entity.RequirementDO;
import com.relax.requirement.domain.vo.*;
import com.relax.requirement.service.*;
import jakarta.validation.Valid;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** 前台本人工单接口。使用 /api 前缀。 */
@RestController
@RequestMapping("/api/requirements")
@RequiredArgsConstructor
@org.springframework.security.access.prepost.PreAuthorize("isAuthenticated()")
public class RequirementController {
    private final RequirementService service;
    private final RequirementAttachmentService attachments;

    @GetMapping
    public Result<Page<RequirementDO>> list(@ModelAttribute RequirementQueryDTO query) {
        return Result.success(service.list(query, false));
    }

    @GetMapping("/statistics")
    public Result<Map<String, Long>> statistics() {
        return Result.success(service.statistics(false));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody CreateRequirementDTO dto) {
        return Result.success(service.create(dto, false));
    }

    @GetMapping("/{id}")
    public Result<RequirementDetailVO> detail(@PathVariable Long id) {
        return Result.success(service.detail(id, false));
    }

    @PostMapping("/{id}/actions/{action}")
    public Result<Void> action(
            @PathVariable Long id, @PathVariable String action, @Valid @RequestBody RequirementActionDTO dto) {
        service.action(id, action, dto, false);
        return Result.success();
    }

    @PostMapping(value = "/attachments", consumes = "multipart/form-data")
    public Result<Long> upload(@RequestPart("file") MultipartFile file) {
        return Result.success(attachments.upload(file, false));
    }

    @GetMapping("/{id}/attachments/{fileId}/download")
    public Result<String> download(@PathVariable Long id, @PathVariable Long fileId) {
        return Result.success(attachments.download(id, fileId, false));
    }
}
