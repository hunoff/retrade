package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 管理员更新类目请求（M4 步骤7 类目配置）：仅名称与排序。
 */
@Schema(description = "管理员更新类目请求（M4 步骤7 类目配置）：仅名称与排序")
public class CategoryUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 类目名称（非空） */
    @Schema(description = "类目名称（非空）")
    private String name;
    /** 排序权重（可空，沿用原值） */
    @Schema(description = "排序权重（可空，沿用原值）")
    private Integer sort;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }
}
