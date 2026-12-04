package com.relax.owl.common.oss.service;


import org.springframework.web.multipart.MultipartFile;

/**
 * 文件对象存储
 *
 * @author slnt23
 * @since 2026/4/19
 */

public interface FileStorageService {
    String upload(MultipartFile file, String bucketName);     

    String getUrl(String bucketName, String objectName);
    /**
     * 重载方法：支持自定义有效期
     * @param bucketName 桶名称
     * @param objectName 对象名称
     * @param expiry      有效期（单位：秒）
     * @return 预签名URL
     */
    String getUrl(String bucketName, String objectName, int expiry);

    void delete(String bucketName, String objectName);

    /** 上传到临时桶。 */
    default String upload(MultipartFile file) {
        return upload(file, com.relax.owl.common.oss.constant.StorageConstant.BUCKET_TEMP);
    }
}
