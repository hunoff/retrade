package com.retrade.product.domain;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品类目（自关联，一/二级）。
 *
 * <p>对应数据库 {@code category} 表（M0 Flyway V1.00__init_retrade_schema.sql）。
 * {@code parentId = 0} 表示一级类目。</p>
 */
public class Category implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;
    /** 父级 id，0 表示一级类目 */
    private Long parentId;
    /** 类目名称 */
    private String name;
    /** 1 一级 2 二级 */
    private Integer level;
    /** 排序权重，越小越靠前 */
    private Integer sort;
    /** 逻辑删除标记 0 未删 1 已删 */
    private Integer deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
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

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
