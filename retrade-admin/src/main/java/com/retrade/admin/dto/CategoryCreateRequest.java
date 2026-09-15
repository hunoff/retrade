package com.retrade.admin.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 管理员新建类目请求（M4 步骤7 类目配置）。
 */
@Schema(description = "管理员新建类目请求（M4 步骤7 类目配置）")
public class CategoryCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 类目名称（非空） */
    @Schema(description = "类目名称（非空）")
    private String name;
    /** 父级 id；一级类目传 0 或 null */
    @Schema(description = "父级 id；一级类目传 0 或 null")
    private Long parentId;
    /** 1 一级 / 2 二级（必填） */
    @Schema(description = "1 一级 / 2 二级（必填）")
    private Integer level;
    /** 排序权重（可空，默认 0） */
    @Schema(description = "排序权重（可空，默认 0）")
    private Integer sort;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }
}
