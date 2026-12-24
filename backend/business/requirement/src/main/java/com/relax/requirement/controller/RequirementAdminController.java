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

/** 后台管理工单接口。使用 /api 前缀。 */
@RestController
@RequestMapping("/api/admin/requirements")
@RequiredArgsConstructor
@org.springframework.security.access.prepost.PreAuthorize("hasRole('SUPER_ADMIN') or hasAuthority('requirement:read')")
public class RequirementAdminController {
    private final RequirementService service;
    private final RequirementAttachmentService attachments;

    @GetMapping
    public Result<Page<RequirementDO>> list(@ModelAttribute RequirementQueryDTO query) {
        return Result.success(service.list(query, true));
    }

    @GetMapping("/statistics")
    public Result<Map<String, Long>> statistics() {
        return Result.success(service.statistics(true));
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody CreateRequirementDTO dto) {
        return Result.success(service.create(dto, true));
    }

    @GetMapping("/{id}")
    public Result<RequirementDetailVO> detail(@PathVariable Long id) {
        return Result.success(service.detail(id, true));
    }

    @PostMapping("/{id}/actions/{action}")
    public Result<Void> action(
            @PathVariable Long id, @PathVariable String action, @Valid @RequestBody RequirementActionDTO dto) {
        service.action(id, action, dto, true);
        return Result.success();
    }

    @PostMapping(value = "/attachments", consumes = "multipart/form-data")
    public Result<Long> upload(@RequestPart("file") MultipartFile file) {
        return Result.success(attachments.upload(file, true));
    }

    @GetMapping("/{id}/attachments/{fileId}/download")
    public Result<String> download(@PathVariable Long id, @PathVariable Long fileId) {
        return Result.success(attachments.download(id, fileId, true));
    }

    @GetMapping("/members")
    public Result<List<RequirementMemberVO>> members(
            @RequestParam(required = false) String keyword, @RequestParam(defaultValue = "") String capability) {
        return Result.success(service.members(keyword, capability));
    }

    @PutMapping("/{id}/draft")
    public Result<Void> draft(@PathVariable Long id, @Valid @RequestBody RequirementContentDTO dto) {
        service.content(id, dto, false);
        return Result.success();
    }

    @PostMapping("/{id}/versions")
    public Result<Void> publish(@PathVariable Long id, @Valid @RequestBody RequirementContentDTO dto) {
        service.content(id, dto, true);
        return Result.success();
    }
}
