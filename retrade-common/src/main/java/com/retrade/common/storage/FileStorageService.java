package com.retrade.common.storage;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 统一文件存储服务（MinIO）。
 *
 * <p>图片类型与大小约束集中在这里，业务模块（头像 / 商品图）不再各自实现一套校验。</p>
 *
 * <p>约定：
 * <ul>
 *   <li>单张 ≤ 5MB，仅 jpg/png/webp/gif；</li>
 *   <li>对象名按 {@code {folder}/{yyyy-MM-dd}/{uuid}.{ext}} 组织，避免单目录过热；</li>
 *   <li>开发期把桶设为公开读，返回可直接访问的 URL（生产应改为签名 URL 或走 CDN）。</li>
 * </ul>
 * </p>
 */
@Service
public class FileStorageService {

    /** 单张图片上限 5MB */
    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;

    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private static final Map<String, String> EXT_BY_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif");

    private final MinioClient minioClient;
    private final MinioProperties properties;
    private volatile boolean bucketReady = false;

    public FileStorageService(MinioClient minioClient, MinioProperties properties) {
        this.minioClient = minioClient;
        this.properties = properties;
    }

    /**
     * 上传图片并返回可访问 URL。
     *
     * @param folder 业务目录，如 {@code product} / {@code avatar}
     */
    public String uploadImage(MultipartFile file, String folder) {
        validateImage(file);
        ensureBucket();

        String objectName = folder + "/" + LocalDate.now() + "/"
                + UUID.randomUUID().toString().replace("-", "")
                + "." + EXT_BY_TYPE.get(file.getContentType());

        try (InputStream in = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectName)
                    .stream(in, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "图片上传失败，请确认 MinIO 已启动");
        }
        return publicUrl(objectName);
    }

    /**
     * 删除对象。失败不抛异常——清理旧图不应阻断主流程。
     */
    public void delete(String objectName) {
        if (objectName == null || objectName.isEmpty()) {
            return;
        }
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectName)
                    .build());
        } catch (Exception ignored) {
            // 清理失败可容忍：对象残留由运维侧定期回收
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BizException(ErrorCode.PARAM_INVALID, "单张图片不能超过5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅支持 jpg/png/webp/gif 图片");
        }
    }

    /** 首次上传时确保桶存在且公开读；用 synchronized 防止并发下重复初始化。 */
    private synchronized void ensureBucket() {
        if (bucketReady) {
            return;
        }
        String bucket = properties.getBucket();
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(bucket)
                    .config(publicReadPolicy(bucket))
                    .build());
            bucketReady = true;
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "对象存储不可用，请确认 MinIO 已启动");
        }
    }

    /** 公开读策略（仅开发环境；生产应改为签名 URL 或 CDN 回源） */
    private String publicReadPolicy(String bucket) {
        return "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\","
                + "\"Principal\":{\"AWS\":[\"*\"]},\"Action\":[\"s3:GetObject\"],"
                + "\"Resource\":[\"arn:aws:s3:::" + bucket + "/*\"]}]}";
    }

    private String publicUrl(String objectName) {
        return properties.getEndpoint() + "/" + properties.getBucket() + "/" + objectName;
    }
}
