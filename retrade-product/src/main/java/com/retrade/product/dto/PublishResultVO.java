package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 发布商品结果（《P0 接口契约》§4.3）。
 */
@Schema(description = "发布商品结果（《P0 接口契约》§4.3）")
public class PublishResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 新商品 id */
    @Schema(description = "新商品 id")
    private Long id;
    /** 初始状态：1 待审核 / 2 已上架（取决于审核开关） */
    @Schema(description = "初始状态：1 待审核 / 2 已上架（取决于审核开关）")
    private Integer status;
    /** 面向用户的提示文案 */
    @Schema(description = "面向用户的提示文案")
    private String message;

    public PublishResultVO() {
    }

    public PublishResultVO(Long id, Integer status, String message) {
        this.id = id;
        this.status = status;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
