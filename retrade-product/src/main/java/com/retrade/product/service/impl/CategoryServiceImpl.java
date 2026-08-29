package com.retrade.product.service.impl;

import com.retrade.product.domain.Category;
import com.retrade.product.dto.CategoryTreeNodeVO;
import com.retrade.product.mapper.CategoryMapper;
import com.retrade.product.service.CategoryService;
import org.springframework.stereotype.Service;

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
}
