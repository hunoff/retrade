package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 类目概要（《P0 接口契约》§4.2 的 category 对象，含父级名称）。
 */
@Schema(description = "类目概要（《P0 接口契约》§4.2 的 category 对象，含父级名称）")
public class CategoryBriefVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "id")
    private Long id;
    @Schema(description = "name")
    private String name;
    /** 一级类目名称 */
    @Schema(description = "一级类目名称")
    private String parentName;

    public CategoryBriefVO() {
    }

    public CategoryBriefVO(Long id, String name, String parentName) {
        this.id = id;
        this.name = name;
        this.parentName = parentName;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getParentName() {
        return parentName;
    }

    public void setParentName(String parentName) {
        this.parentName = parentName;
    }
}
