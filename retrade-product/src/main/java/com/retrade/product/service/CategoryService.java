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

    /**
     * 管理员新建类目（M4 步骤7 类目配置）。
     *
     * @param name     类目名称（非空）
     * @param parentId 父级 id；一级类目传 0
     * @param level    1 一级 / 2 二级（二级的 parentId 必须指向存在的二级类目）
     * @param sort     排序权重（可空，默认 0）
     * @return 新类目 id
     */
    long createCategory(String name, Long parentId, Integer level, Integer sort);

    /**
     * 管理员更新类目（M4 步骤7 类目配置）：仅改名称与排序。
     *
     * @throws com.retrade.common.core.exception.BizException 类目不存在 → A2005
     */
    void updateCategory(Long id, String name, Integer sort);

    /**
     * 管理员逻辑删除类目（M4 步骤7 类目配置）。
     * 一级类目若仍有子类目则拒绝删除（避免产生孤儿类目）。
     *
     * @throws com.retrade.common.core.exception.BizException 类目不存在 → A2005；含子类目 → A0006
     */
    void deleteCategory(Long id);
}
