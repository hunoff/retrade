package com.retrade.product.dto;

import java.io.Serializable;
import java.util.List;

/**
 * 类目树节点（GET /api/v1/categories 的返回结构，一二级）。
 */
public class CategoryTreeNodeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private Integer level;
    private Integer sort;
    /** 二级类目列表；一级节点才有内容，二级节点为空列表 */
    private List<CategoryTreeNodeVO> children;

    public CategoryTreeNodeVO() {
    }

    public CategoryTreeNodeVO(Long id, String name, Integer level, Integer sort,
                              List<CategoryTreeNodeVO> children) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.sort = sort;
        this.children = children;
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

    public List<CategoryTreeNodeVO> getChildren() {
        return children;
    }

    public void setChildren(List<CategoryTreeNodeVO> children) {
        this.children = children;
    }
}
