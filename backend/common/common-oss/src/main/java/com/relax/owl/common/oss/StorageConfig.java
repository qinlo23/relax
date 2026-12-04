package com.relax.owl.common.oss;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
/** 校验存储实现；新增供应商时同步扩展。 */
@Configuration
@EnableConfigurationProperties(StorageProperties.class)
public class StorageConfig {
    public StorageConfig(StorageProperties properties) {
        if (!"minio".equals(properties.getType())) {
            throw new IllegalArgumentException("不支持的 storage.type: " + properties.getType());
        }
    }
}
