package com.retrade.product.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;

/**
 * 类目视图（扁平）。
 */
@Schema(description = "类目视图（扁平）")
public class CategoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "id")
    private Long id;
    @Schema(description = "name")
    private String name;
    /** 1 一级 2 二级 */
    @Schema(description = "1 一级 2 二级")
    private Integer level;
    @Schema(description = "sort")
    private Integer sort;

    public CategoryVO() {
    }

    public CategoryVO(Long id, String name, Integer level, Integer sort) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.sort = sort;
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
