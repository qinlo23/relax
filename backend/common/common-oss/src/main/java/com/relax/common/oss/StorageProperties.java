package com.relax.common.oss;

import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 通用对象存储配置。 */
@Data
@ConfigurationProperties(prefix = "storage")
public class StorageProperties {
    private String type = "minio";
    private List<BucketConfig> buckets;

    @Data
    public static class BucketConfig {
        private String name;
        private String description;
    }
}
