package com.relax.requirement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.relax.common.security.CurrentUserContext;
import com.relax.requirement.domain.dto.*;
import com.relax.requirement.domain.entity.*;
import com.relax.requirement.domain.vo.*;
import com.relax.requirement.mapper.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 工单服务：对象归属、版本控制、状态流转及审计在同一事务内完成。 */
@Service
@RequiredArgsConstructor
public class RequirementService {
    private final RequirementMapper requirements;
    private final RequirementVersionMapper versions;
    private final RequirementRecordMapper records;
    private final RequirementAttachmentMapper attachments;
    private final RequirementMemberMapper members;

    public static void require(boolean condition, int status, String message) {
        if (!condition) throw new RequirementException(status, message);
    }

    public static boolean text(String value) {
        return value != null && !value.isBlank();
    }

    public Long actor() {
        return CurrentUserContext.getUserId();
    }

    public void admin() {
        RequirementAccess.require(RequirementAccess.READ);
    }

    public RequirementDO readable(Long id, boolean management) {
        if (management) admin();
        var item = requirements.selectById(id);
        require(item != null, 404, "工单不存在");
        require(management || Objects.equals(item.getRequesterId(), actor()), 403, "无权访问该工单");
        return item;
    }

    public List<RequirementMemberVO> members(String keyword, String capability) {
        admin();
        require(Set.of("", "organize", "develop").contains(capability), 400, "候选人能力无效");
        return members.search(keyword, capability);
    }

    private RequirementMemberVO member(Long id, String capability) {
        var member = id == null ? null : members.find(id);
        require(
                member != null
                        && (capability == null
                                || ("organize".equals(capability) ? member.organizer() : member.developer())),
                400,
                "请选择有效且具备相应工单权限的用户");
        return member;
    }

    private LambdaQueryWrapper<RequirementDO> query(RequirementQueryDTO q, boolean management) {
        if (management) admin();
        var filter = new LambdaQueryWrapper<RequirementDO>();
        if (!management) filter.eq(RequirementDO::getRequesterId, actor());
        if (text(q.getKeyword()))
            filter.and(w -> w.like(RequirementDO::getNumber, q.getKeyword())
                    .or()
                    .like(RequirementDO::getTitle, q.getKeyword()));
        filter.eq(text(q.getStatus()), RequirementDO::getStatus, q.getStatus())
                .eq(text(q.getType()), RequirementDO::getType, q.getType())
                .eq(text(q.getPriority()), RequirementDO::getPriority, q.getPriority());
        if (management)
            filter.eq(q.getRequesterId() != null, RequirementDO::getRequesterId, q.getRequesterId())
                    .eq(q.getOwnerId() != null, RequirementDO::getOwnerId, q.getOwnerId())
                    .eq(q.getDeveloperId() != null, RequirementDO::getDeveloperId, q.getDeveloperId());
        filter.ge(q.getFrom() != null, RequirementDO::getCreateTime, q.getFrom())
                .lt(
                        q.getTo() != null,
                        RequirementDO::getCreateTime,
                        q.getTo() == null ? null : q.getTo().plusDays(1));
        if (Boolean.TRUE.equals(q.getTodo())) {
            if (management)
                filter.and(w -> w.eq(RequirementDO::getStatus, "DRAFT")
                        .or(n -> n.eq(RequirementDO::getOwnerId, actor())
                                .in(RequirementDO::getStatus, "ASSESSING", "SCHEDULING"))
                        .or(n -> n.eq(RequirementDO::getDeveloperId, actor())
                                .eq(RequirementDO::getStatus, "DEVELOPING")));
            else filter.in(RequirementDO::getStatus, "CONFIRMING", "ACCEPTING");
        }
        return filter;
    }

    public Page<RequirementDO> list(RequirementQueryDTO q, boolean management) {
        require(q.getFrom() == null || q.getTo() == null || !q.getTo().isBefore(q.getFrom()), 400, "筛选结束日期不能早于开始日期");
        var filter = query(q, management);
        boolean ascending = "asc".equals(q.getDirection());
        if ("createTime".equals(q.getSort())) filter.orderBy(true, ascending, RequirementDO::getCreateTime);
        else filter.orderBy(true, ascending, RequirementDO::getUpdateTime);
        filter.orderByDesc(RequirementDO::getId);
        return requirements.selectPage(new Page<>(Math.max(1, q.getPage()), Math.clamp(q.getSize(), 1, 100)), filter);
    }

    public Map<String, Long> statistics(boolean management) {
        var result = new LinkedHashMap<String, Long>();
        for (String status : RequirementWorkflow.STATUSES) {
            var q = new RequirementQueryDTO();
            q.setStatus(status);
            result.put(status, requirements.selectCount(query(q, management)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public RequirementDetailVO detail(Long id, boolean management) {
        var item = readable(id, management);
        var snapshots = versions.selectList(new LambdaQueryWrapper<RequirementVersionDO>()
                .eq(RequirementVersionDO::getRequirementId, id)
                .orderByDesc(RequirementVersionDO::getVersionNumber));
        var draft = management
                ? snapshots.stream().filter(v -> !v.getPublished()).findFirst().orElse(null)
                : null;
        var history = records.selectList(new LambdaQueryWrapper<RequirementRecordDO>()
                .eq(RequirementRecordDO::getRequirementId, id)
                .orderByDesc(RequirementRecordDO::getId));
        var files = attachments
                .selectList(new LambdaQueryWrapper<RequirementAttachmentDO>()
                        .eq(RequirementAttachmentDO::getRequirementId, id))
                .stream()
                .map(f -> new RequirementDetailVO.AttachmentVO(
                        f.getId(), f.getRecordId(), f.getFileName(), f.getFileSize()))
                .toList();
        return new RequirementDetailVO(
                item,
                draft,
                snapshots.stream().filter(RequirementVersionDO::getPublished).toList(),
                history,
                files,
                RequirementAccess.actions(
                        item.getStatus(), management, Objects.equals(actor(), item.getRequesterId())));
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(CreateRequirementDTO dto, boolean management) {
        if (management) RequirementAccess.require(RequirementAccess.CREATE);
        require(List.of("FEATURE", "IMPROVEMENT", "BUG", "OTHER").contains(dto.type()), 400, "需求类型无效");
        var requester = member(management && dto.requesterId() != null ? dto.requesterId() : actor(), null);
        boolean oral = management && Boolean.TRUE.equals(dto.oral());
        require(!oral || text(dto.registrationReason()), 400, "口头登记请填写补录原因");
        require(dto.actualStart() == null || (oral && !dto.actualStart().isAfter(LocalDateTime.now())), 400, "补录时间无效");
        var item = new RequirementDO();
        item.setNumber("REQ-" + com.baomidou.mybatisplus.core.toolkit.IdWorker.getIdStr());
        item.setTitle(dto.title().trim());
        item.setType(dto.type());
        item.setOriginalDescription(dto.description());
        item.setRequesterId(requester.id());
        item.setRequesterName(requester.name());
        item.setRegistrarId(actor());
        item.setSource(oral ? "ORAL" : "ONLINE");
        item.setRegistrationReason(oral ? dto.registrationReason() : null);
        item.setExpectedDate(dto.expectedDate());
        item.setActualStart(dto.actualStart());
        item.setStatus("DRAFT");
        item.setPriority("P2");
        item.setProgress(0);
        item.setPublishedVersion(0);
        item.setConfirmedVersion(0);
        item.setRevision(0L);
        if (management && RequirementAccess.can(RequirementAccess.ORGANIZE)) {
            item.setOwnerId(actor());
            item.setOwnerName(member(actor(), "organize").name());
        }
        var now = LocalDateTime.now();
        item.setCreateBy(actor());
        item.setUpdateBy(actor());
        item.setCreateTime(now);
        item.setUpdateTime(now);
        requirements.insert(item);
        var record = record(item, "EVENT", "create", oral ? "口头登记：" + dto.registrationReason() : "提交需求", null, "DRAFT");
        bindAttachments(item.getId(), record.getId(), dto.attachmentIds());
        return item.getId();
    }
    /** 先占用并发版本，后续校验失败会回滚，重复操作不会重复留痕。 */
    private RequirementDO writable(Long id, Long revision, boolean management) {
        var item = readable(id, management);
        require(!RequirementWorkflow.terminal(item.getStatus()), 409, "该工单已关闭");
        require(Objects.equals(item.getRevision(), revision), 409, "工单已更新，请刷新后重试");
        int changed = requirements.update(
                null,
                new LambdaUpdateWrapper<RequirementDO>()
                        .eq(RequirementDO::getId, id)
                        .eq(RequirementDO::getRevision, revision)
                        .set(RequirementDO::getRevision, revision + 1)
                        .set(RequirementDO::getUpdateTime, LocalDateTime.now())
                        .set(RequirementDO::getUpdateBy, actor()));
        require(changed == 1, 409, "工单已更新，请刷新后重试");
        item.setRevision(revision + 1);
        item.setUpdateBy(actor());
        item.setUpdateTime(LocalDateTime.now());
        return item;
    }

    @Transactional(rollbackFor = Exception.class)
    public void content(Long id, RequirementContentDTO dto, boolean publish) {
        RequirementAccess.require(RequirementAccess.ORGANIZE);
        var item = writable(id, dto.revision(), true);
        if (publish) {
            require(text(dto.features()) && text(dto.acceptance()), 400, "发布前请填写功能需求和验收标准");
            require(item.getPublishedVersion() == 0 || text(dto.reason()), 400, "请填写变更原因");
        }
        var version = versions.selectOne(new LambdaQueryWrapper<RequirementVersionDO>()
                .eq(RequirementVersionDO::getRequirementId, id)
                .eq(RequirementVersionDO::getPublished, false));
        if (version == null) {
            version = new RequirementVersionDO();
            version.setCreateTime(LocalDateTime.now());
            version.setCreateBy(actor());
        }
        version.setRequirementId(id);
        version.setVersionNumber(item.getPublishedVersion() + 1);
        version.setTitle(dto.title().trim());
        version.setBackground(dto.background());
        version.setGoal(dto.goal());
        version.setUsers(dto.users());
        version.setScenario(dto.scenario());
        version.setFeatures(dto.features());
        version.setRules(dto.rules());
        version.setExceptions(dto.exceptions());
        version.setAcceptance(dto.acceptance());
        version.setReason(dto.reason());
        version.setPublished(publish);
        version.setUpdateTime(LocalDateTime.now());
        version.setUpdateBy(actor());
        if (version.getId() == null) versions.insert(version);
        else versions.updateById(version);
        if (item.getOwnerId() == null) {
            item.setOwnerId(actor());
            item.setOwnerName(member(actor(), "organize").name());
        }
        String previous = item.getStatus();
        if (publish) {
            item.setTitle(version.getTitle());
            item.setPublishedVersion(version.getVersionNumber());
            item.setStatus("CONFIRMING");
        }
        requirements.updateById(item);
        record(
                item,
                "EVENT",
                publish ? "publish" : "draft",
                publish ? dto.reason() : "保存整理草稿",
                previous,
                item.getStatus());
    }

    @Transactional(rollbackFor = Exception.class)
    public void action(Long id, String action, RequirementActionDTO dto, boolean management) {
        if (management) RequirementAccess.requireAction(action);
        var item = writable(id, dto.revision(), management);
        var allowed =
                RequirementAccess.actions(item.getStatus(), management, Objects.equals(item.getRequesterId(), actor()));
        require(allowed.contains(action) && !List.of("draft", "publish").contains(action), 409, "当前状态不能执行该操作");
        String before = item.getStatus();
        String kind = "EVENT";
        String beforeValue = before;
        String content = dto.content();
        if (List.of("confirm", "revise", "accept", "return").contains(action)) {
            require(Objects.equals(dto.versionNumber(), item.getPublishedVersion()), 409, "需求版本已变化，请查看当前版本");
        }
        switch (action) {
            case "confirm" -> {
                member(actor(), null);
                item.setConfirmedVersion(item.getPublishedVersion());
                item.setStatus("ASSESSING");
                kind = "CONFIRMATION";
            }
            case "revise" -> {
                requiredText(dto.content());
                item.setStatus("DRAFT");
                kind = "CONFIRMATION";
            }
            case "assess" -> {
                requiredText(dto.content());
                require(dto.estimatedDays() != null, 400, "请填写预计工作量");
                content = "预计工作量：" + item.getEstimatedDays() + " → " + dto.estimatedDays() + " 人日\n" + dto.content();
                item.setEstimatedDays(dto.estimatedDays());
                item.setStatus("SCHEDULING");
                kind = "DEVELOPMENT";
            }
            case "schedule" -> {
                require(
                        dto.plannedStart() != null
                                && dto.plannedEnd() != null
                                && !dto.plannedEnd().isBefore(dto.plannedStart()),
                        400,
                        "计划日期无效");
                beforeValue = "开发负责人=" + item.getDeveloperName() + "；原计划=" + item.getPlannedStart() + " ~ "
                        + item.getPlannedEnd();
                var developer = member(dto.developerId(), "develop");
                item.setDeveloperId(developer.id());
                item.setDeveloperName(developer.name());
                item.setPlannedStart(dto.plannedStart());
                item.setPlannedEnd(dto.plannedEnd());
                kind = "DEVELOPMENT";
            }
            case "start" -> {
                require(Objects.equals(item.getConfirmedVersion(), item.getPublishedVersion()), 409, "请先确认当前版本");
                require(item.getPlannedStart() != null && item.getPlannedEnd() != null, 400, "请先完成排期");
                member(item.getDeveloperId(), "develop");
                item.setStatus("DEVELOPING");
                if (item.getActualStart() == null) item.setActualStart(LocalDateTime.now());
                kind = "DEVELOPMENT";
            }
            case "progress" -> {
                requiredText(dto.content());
                require(dto.progress() != null, 400, "请填写开发进度");
                beforeValue = "进度=" + item.getProgress() + "%";
                item.setProgress(dto.progress());
                kind = "DEVELOPMENT";
            }
            case "deliver" -> {
                requiredText(dto.content());
                member(item.getDeveloperId(), "develop");
                require(Objects.equals(item.getConfirmedVersion(), item.getPublishedVersion()), 409, "请先确认当前版本");
                require(
                        dto.actualEnd() == null
                                || (!dto.actualEnd().isAfter(LocalDateTime.now())
                                        && !dto.actualEnd().isBefore(item.getActualStart())),
                        400,
                        "实际完成时间无效");
                item.setActualEnd(dto.actualEnd() == null ? LocalDateTime.now() : dto.actualEnd());
                content = dto.content() + "\n实际开发完成时间：" + item.getActualEnd();
                item.setProgress(100);
                item.setStatus("ACCEPTING");
                kind = "DEVELOPMENT";
            }
            case "accept" -> {
                require(Objects.equals(item.getConfirmedVersion(), item.getPublishedVersion()), 409, "请先确认当前版本");
                item.setStatus("COMPLETED");
                kind = "ACCEPTANCE";
            }
            case "return" -> {
                requiredText(dto.content());
                item.setStatus("DEVELOPING");
                item.setActualEnd(null);
                requirements.update(
                        null,
                        new LambdaUpdateWrapper<RequirementDO>()
                                .eq(RequirementDO::getId, id)
                                .set(RequirementDO::getActualEnd, null));
                kind = "ACCEPTANCE";
            }
            case "reject", "cancel" -> {
                requiredText(dto.content());
                item.setStatus(action.equals("reject") ? "REJECTED" : "CANCELLED");
            }
            case "metadata" -> {
                beforeValue = "优先级=" + item.getPriority() + "；负责人=" + item.getOwnerName();
                require(
                        dto.priority() != null
                                && List.of("P0", "P1", "P2", "P3").contains(dto.priority()),
                        400,
                        "优先级无效");
                var owner = member(dto.ownerId(), "organize");
                item.setPriority(dto.priority());
                item.setOwnerId(owner.id());
                item.setOwnerName(owner.name());
            }
            case "comment" -> {
                requiredText(dto.content());
                kind = "COMMENT";
            }
            default -> throw new RequirementException(400, "不支持的工单操作");
        }
        requirements.updateById(item);
        String afterValue = item.getStatus();
        if (action.equals("metadata")) afterValue = "优先级=" + item.getPriority() + "；负责人=" + item.getOwnerName();
        if (action.equals("schedule"))
            afterValue =
                    "开发负责人=" + item.getDeveloperName() + "；计划=" + item.getPlannedStart() + " ~ " + item.getPlannedEnd();
        if (action.equals("progress")) afterValue = "进度=" + item.getProgress() + "%";
        var record = record(item, kind, action, content, beforeValue, afterValue);
        bindAttachments(id, record.getId(), dto.attachmentIds());
    }

    private void requiredText(String value) {
        require(text(value), 400, "请填写说明或原因");
    }

    private RequirementRecordDO record(
            RequirementDO item, String kind, String action, String content, String before, String after) {
        var record = new RequirementRecordDO();
        var now = LocalDateTime.now();
        record.setRequirementId(item.getId());
        record.setKind(kind);
        record.setAction(action);
        record.setContent(content);
        record.setBeforeValue(before);
        record.setAfterValue(after);
        record.setVersionNumber(item.getPublishedVersion());
        var operator = members.find(actor());
        record.setOperatorName(operator == null ? "用户#" + actor() : operator.name());
        record.setCreateBy(actor());
        record.setUpdateBy(actor());
        record.setCreateTime(now);
        record.setUpdateTime(now);
        records.insert(record);
        return record;
    }

    private void bindAttachments(Long id, Long recordId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        require(ids.size() <= 5 && new HashSet<>(ids).size() == ids.size(), 400, "每次最多附加五个不同文件");
        for (Long fileId : ids) {
            int changed = attachments.update(
                    null,
                    new LambdaUpdateWrapper<RequirementAttachmentDO>()
                            .eq(RequirementAttachmentDO::getId, fileId)
                            .eq(RequirementAttachmentDO::getCreateBy, actor())
                            .eq(RequirementAttachmentDO::getRequirementId, 0L)
                            .ge(
                                    RequirementAttachmentDO::getCreateTime,
                                    LocalDateTime.now().minusDays(1))
                            .isNull(RequirementAttachmentDO::getRecordId)
                            .set(RequirementAttachmentDO::getRequirementId, id)
                            .set(RequirementAttachmentDO::getRecordId, recordId)
                            .set(RequirementAttachmentDO::getUpdateTime, LocalDateTime.now()));
            require(changed == 1, 409, "附件已使用或不属于当前用户，请重新上传");
        }
    }
}
