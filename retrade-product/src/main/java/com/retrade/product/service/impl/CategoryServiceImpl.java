package com.retrade.product.service.impl;

import com.retrade.product.domain.Category;
import com.retrade.product.dto.CategoryTreeNodeVO;
import com.retrade.product.mapper.CategoryMapper;
import com.retrade.product.service.CategoryService;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商品类目业务实现。
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;

    public CategoryServiceImpl(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Override
    public List<CategoryTreeNodeVO> tree() {
        List<Category> all = categoryMapper.selectAll();

        // 按 parentId 归组二级类目（Collectors.toList 保留流内顺序，即 sort/id 升序）
        Map<Long, List<Category>> childrenByParent = all.stream()
                .filter(c -> !isTopLevel(c))
                .collect(Collectors.groupingBy(Category::getParentId));

        return all.stream()
                .filter(this::isTopLevel)
                .map(parent -> toNode(parent, childrenByParent.getOrDefault(parent.getId(), List.of())))
                .toList();
    }

    @Override
    public List<Category> listByParentId(Long parentId) {
        return categoryMapper.selectByParentId(parentId);
    }

    @Override
    public Category selectById(Long id) {
        return categoryMapper.selectById(id);
    }

    @Override
    public boolean isSecondLevel(Long id) {
        if (id == null) {
            return false;
        }
        Category category = categoryMapper.selectById(id);
        return category != null && Objects.equals(category.getLevel(), 2);
    }

    private boolean isTopLevel(Category category) {
        return category.getParentId() == null || category.getParentId() == 0L;
    }

    private CategoryTreeNodeVO toNode(Category category, List<Category> children) {
        return new CategoryTreeNodeVO(
                category.getId(),
                category.getName(),
                category.getLevel(),
                category.getSort(),
                children.stream().map(child -> toNode(child, List.of())).toList());
    }

    @Override
    public long createCategory(String name, Long parentId, Integer level, Integer sort) {
        if (!StringUtils.hasText(name)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "类目名称不能为空");
        }
        if (level == null || (level != 1 && level != 2)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "类目层级仅可为 1(一级) 或 2(二级)");
        }
        Long pid = (parentId == null) ? 0L : parentId;
        if (level == 1) {
            pid = 0L;
        } else {
            // 二级类目：parentId 必须指向存在的一级类目
            Category parent = categoryMapper.selectById(pid);
            if (parent == null || !Objects.equals(parent.getLevel(), 1)) {
                throw new BizException(ErrorCode.CATEGORY_NOT_FOUND, "父级类目不存在或不是一级类目");
            }
        }
        Category category = new Category();
        category.setParentId(pid);
        category.setName(name.trim());
        category.setLevel(level);
        category.setSort(sort == null ? 0 : sort);
        category.setDeleted(0);
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    public void updateCategory(Long id, String name, Integer sort) {
        if (!StringUtils.hasText(name)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "类目名称不能为空");
        }
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        categoryMapper.updateById(id, name.trim(), sort == null ? existing.getSort() : sort);
    }

    @Override
    public void deleteCategory(Long id) {
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        // 一级类目若仍含子类目则拒绝删除，避免孤儿类目
        if (Objects.equals(existing.getLevel(), 1) && categoryMapper.countByParentId(id) > 0) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "该类目下存在子项，无法删除");
        }
        categoryMapper.deleteById(id);
    }
}
