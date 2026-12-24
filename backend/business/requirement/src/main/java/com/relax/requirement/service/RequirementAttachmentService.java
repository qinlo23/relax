package com.relax.requirement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.relax.common.oss.service.FileStorageService;
import com.relax.requirement.domain.entity.RequirementAttachmentDO;
import com.relax.requirement.mapper.RequirementAttachmentMapper;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 使用专用私有桶，附件元数据不向客户端暴露存储路径。 */
@Service
@RequiredArgsConstructor
public class RequirementAttachmentService {
    private static final String BUCKET = "requirement-private";
    private final FileStorageService storage;
    private final MinioClient minio;
    private final RequirementAttachmentMapper files;
    private final RequirementService service;

    private void privateBucket() {
        try {
            if (!minio.bucketExists(BucketExistsArgs.builder().bucket(BUCKET).build())) {
                try {
                    minio.makeBucket(MakeBucketArgs.builder().bucket(BUCKET).build());
                } catch (ErrorResponseException error) {
                    if (!"BucketAlreadyOwnedByYou".equals(error.errorResponse().code())) throw error;
                }
            }
            String policy;
            try {
                policy = minio.getBucketPolicy(
                        GetBucketPolicyArgs.builder().bucket(BUCKET).build());
            } catch (ErrorResponseException error) {
                if ("NoSuchBucketPolicy".equals(error.errorResponse().code())) return;
                throw error;
            }
            RequirementService.require(policy == null || policy.isBlank(), 503, "工单附件桶必须保持私有，请移除桶公开策略");
        } catch (RequirementException error) {
            throw error;
        } catch (Exception error) {
            throw new RequirementException(503, "附件存储暂不可用");
        }
    }

    public Long upload(MultipartFile file, boolean management) {
        if (management) RequirementAccess.requireUpload();
        RequirementService.require(
                file != null && !file.isEmpty() && file.getSize() <= 10 * 1024 * 1024, 400, "文件必须为 1 字节至 10MB");
        String name = Objects.toString(file.getOriginalFilename(), "").replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        RequirementService.require(!name.isBlank() && name.length() <= 200, 400, "文件名无效");
        String extension =
                name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        validate(file, extension);
        privateBucket();
        String object = storage.upload(file, BUCKET);
        try {
            var entity = new RequirementAttachmentDO();
            var now = LocalDateTime.now();
            entity.setRequirementId(0L);
            entity.setFileName(name);
            entity.setObjectName(object);
            entity.setFileSize(file.getSize());
            entity.setContentType(extension);
            entity.setCreateBy(service.actor());
            entity.setUpdateBy(service.actor());
            entity.setCreateTime(now);
            entity.setUpdateTime(now);
            files.insert(entity);
            return entity.getId();
        } catch (RuntimeException error) {
            storage.delete(BUCKET, object);
            throw error;
        }
    }

    private void validate(MultipartFile file, String extension) {
        try {
            byte[] bytes = file.getBytes();
            boolean valid = switch (extension) {
                case "png" ->
                    bytes.length > 8
                            && Arrays.equals(
                                    Arrays.copyOf(bytes, 8), new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10});
                case "jpg", "jpeg" ->
                    bytes.length > 3 && bytes[0] == (byte) 255 && bytes[1] == (byte) 216 && bytes[2] == (byte) 255;
                case "webp" ->
                    bytes.length > 12
                            && new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                            && new String(bytes, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
                case "pdf" -> bytes.length > 5 && new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-");
                case "txt" -> {
                    StandardCharsets.UTF_8
                            .newDecoder()
                            .onMalformedInput(CodingErrorAction.REPORT)
                            .decode(ByteBuffer.wrap(bytes));
                    yield !new String(bytes, StandardCharsets.UTF_8).contains("\u0000");
                }
                case "docx", "xlsx" -> {
                    boolean found = false;
                    try (var zip = new ZipInputStream(new java.io.ByteArrayInputStream(bytes))) {
                        int expanded = 0;
                        byte[] buffer = new byte[8192];
                        for (int index = 0; index < 2000; index++) {
                            var entry = zip.getNextEntry();
                            if (entry == null) break;
                            if (entry.getName()
                                    .equals(extension.equals("docx") ? "word/document.xml" : "xl/workbook.xml")) {
                                found = true;
                                break;
                            }
                            int read;
                            while ((read = zip.read(buffer)) != -1) {
                                expanded += read;
                                RequirementService.require(expanded <= 20 * 1024 * 1024, 400, "文档解压体积过大");
                            }
                        }
                    }
                    yield found;
                }
                default -> false;
            };
            RequirementService.require(valid, 400, "文件内容与支持的类型不符：图片、PDF、UTF-8 TXT、DOCX、XLSX");
        } catch (RequirementException error) {
            throw error;
        } catch (Exception error) {
            throw new RequirementException(400, "无法识别该文件");
        }
    }

    public String download(Long id, Long fileId, boolean management) {
        service.readable(id, management);
        var file = files.selectById(fileId);
        RequirementService.require(file != null && Objects.equals(file.getRequirementId(), id), 404, "附件不存在");
        privateBucket();
        try {
            return minio.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .bucket(BUCKET)
                    .object(file.getObjectName())
                    .method(io.minio.Http.Method.GET)
                    .expiry(120)
                    .extraQueryParams(Map.of(
                            "response-content-type",
                            "application/octet-stream",
                            "response-content-disposition",
                            "attachment; filename*=UTF-8''"
                                    + java.net.URLEncoder.encode(file.getFileName(), StandardCharsets.UTF_8)
                                            .replace("+", "%20")))
                    .build());
        } catch (Exception error) {
            throw new RequirementException(503, "生成下载链接失败，请重试");
        }
    }
    /** 每小时清理超过一天未绑定的临时附件；绑定动作与此删除均使用归属条件。 */
    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 3600000)
    public void cleanup() {
        var abandoned = files.selectList(new LambdaQueryWrapper<RequirementAttachmentDO>()
                .eq(RequirementAttachmentDO::getRequirementId, 0L)
                .lt(RequirementAttachmentDO::getCreateTime, LocalDateTime.now().minusDays(1))
                .last("LIMIT 100"));
        for (var file : abandoned) {
            // 超过一天的附件不能再绑定，避免清理与提交竞争。
            try {
                storage.delete(BUCKET, file.getObjectName());
                files.delete(new LambdaQueryWrapper<RequirementAttachmentDO>()
                        .eq(RequirementAttachmentDO::getId, file.getId())
                        .eq(RequirementAttachmentDO::getRequirementId, 0L));
            } catch (RuntimeException error) {
                org.slf4j.LoggerFactory.getLogger(getClass()).warn("清理工单临时附件失败 id={}", file.getId());
            }
        }
    }
}
