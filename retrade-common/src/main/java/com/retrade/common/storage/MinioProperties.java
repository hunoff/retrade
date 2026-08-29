package com.retrade.common.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * MinIO 连接配置（绑定 {@code minio.*}，见 application-dev.yml）。
 *
 * <p>放在 retrade-common 是因为头像（retrade-user）与商品图片（retrade-product）都要用，
 * 放任一业务模块都会造成依赖方向别扭（product 已依赖 user，不能再反向）。</p>
 */
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {

    /** MinIO 服务地址，如 http://localhost:9000 */
    private String endpoint;
    /** access key */
    private String accessKey;
    /** secret key */
    private String secretKey;
    /** 桶名 */
    private String bucket;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }
}
