package com.retrade.product.service;

import com.retrade.product.domain.Category;
import com.retrade.product.dto.CategoryTreeNodeVO;

import java.util.List;

/**
 * 商品类目业务接口。
 */
public interface CategoryService {

    /**
     * 一二级类目树（一次查全表后内存组装，避免 N+1）。
     *
     * @return 一级类目列表，每项 children 为其二级类目
     */
    List<CategoryTreeNodeVO> tree();

    List<Category> listByParentId(Long parentId);

    Category selectById(Long id);

    /** 是否为存在且可用的二级类目（发布商品时校验 categoryId 用） */
    boolean isSecondLevel(Long id);
}
