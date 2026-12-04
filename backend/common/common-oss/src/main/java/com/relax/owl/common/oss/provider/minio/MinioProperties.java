package com.relax.owl.common.oss.provider.minio;


import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * minio 配置属性绑定类
 *
 * @author slnt23
 * @since 2026/4/19
 */

@Data
@ConfigurationProperties(prefix = "storage.minio")
public class MinioProperties {

    /**
     * MinIO 服务地址
     */
    private String endpoint;

    /**
     * Access Key
     */
    private String accessKey;

    /**
     * Secret Key
     */
    private String secretKey;

    /**
     * 连接超时时间（毫秒）
     */
    private Integer connectTimeout = 10000;

    /**
     * 写入超时时间（毫秒）
     */
    private Integer writeTimeout = 60000;

    /**
     * 读取超时时间（毫秒）
     */
    private Integer readTimeout = 60000;

}
