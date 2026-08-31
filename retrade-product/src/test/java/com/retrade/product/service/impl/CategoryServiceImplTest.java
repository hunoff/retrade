package com.retrade.product.service.impl;

import com.retrade.common.core.exception.BizException;
import com.retrade.product.domain.Category;
import com.retrade.product.dto.CategoryTreeNodeVO;
import com.retrade.product.mapper.CategoryMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CategoryServiceImpl 单元测试：类目树组装、二级判定、增删改的领域校验（层级/父级/含子项拒删）。
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryMapper categoryMapper;

    private CategoryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CategoryServiceImpl(categoryMapper);
    }

    @Test
    void treeGroupsSecondLevelUnderParents() {
        when(categoryMapper.selectAll()).thenReturn(List.of(
                category(1L, 0L, "数码", 1, 10),
                category(2L, 1L, "手机", 2, 1),
                category(3L, 1L, "相机", 2, 2),
                category(4L, 0L, "图书", 1, 20)));

        List<CategoryTreeNodeVO> tree = service.tree();

        assertEquals(2, tree.size());
        CategoryTreeNodeVO digital = tree.get(0);
        assertEquals("数码", digital.getName());
        assertEquals(2, digital.getChildren().size());
        assertEquals("手机", digital.getChildren().get(0).getName());
        assertEquals("图书", tree.get(1).getName());
        assertTrue(tree.get(1).getChildren().isEmpty());
    }

    @Test
    void isSecondLevelHandlesAllCases() {
        assertFalse(service.isSecondLevel(null));
        when(categoryMapper.selectById(2L)).thenReturn(category(2L, 1L, "手机", 2, 1));
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 0L, "数码", 1, 10));
        when(categoryMapper.selectById(9L)).thenReturn(null);

        assertTrue(service.isSecondLevel(2L));
        assertFalse(service.isSecondLevel(1L));
        assertFalse(service.isSecondLevel(9L));
    }

    @Test
    void createTopLevelForcesParentZero() {
        stubInsertAssignsId(100L);

        long id = service.createCategory("智能设备", 999L, 1, 70);

        assertEquals(100L, id);
        verify(categoryMapper).insert(any(Category.class));
    }

    @Test
    void createSecondLevelRequiresExistingTopLevelParent() {
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 0L, "数码", 1, 10));
        stubInsertAssignsId(101L);

        long id = service.createCategory("智能手表", 1L, 2, 5);

        assertEquals(101L, id);
        verify(categoryMapper).insert(any(Category.class));
    }

    @Test
    void createSecondLevelRejectsMissingParent() {
        when(categoryMapper.selectById(8L)).thenReturn(null);
        assertCode("A2005", () -> service.createCategory("智能手表", 8L, 2, 5));
    }

    @Test
    void createSecondLevelRejectsParentThatIsNotTopLevel() {
        when(categoryMapper.selectById(2L)).thenReturn(category(2L, 1L, "手机", 2, 1));
        assertCode("A2005", () -> service.createCategory("手机壳", 2L, 2, 5));
    }

    @Test
    void createCategoryRejectsBlankName() {
        assertCode("A0001", () -> service.createCategory("  ", 0L, 1, 1));
    }

    @Test
    void createCategoryRejectsIllegalLevel() {
        assertCode("A0001", () -> service.createCategory("三级类目", 1L, 3, 1));
        assertCode("A0001", () -> service.createCategory("未定级", 1L, null, 1));
    }

    @Test
    void updateCategoryKeepsExistingSortWhenSortOmitted() {
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 0L, "数码", 1, 10));

        service.updateCategory(1L, "数码电子", null);

        verify(categoryMapper).updateById(1L, "数码电子", 10);
    }

    @Test
    void updateCategoryRejectsBlankNameOrMissingRow() {
        assertCode("A0001", () -> service.updateCategory(1L, " ", 5));
        when(categoryMapper.selectById(9L)).thenReturn(null);
        assertCode("A2005", () -> service.updateCategory(9L, "改名", 5));
    }

    @Test
    void deleteCategorySucceedsWhenNoChildren() {
        when(categoryMapper.selectById(2L)).thenReturn(category(2L, 1L, "手机", 2, 1));

        service.deleteCategory(2L);

        verify(categoryMapper).deleteById(2L);
    }

    @Test
    void deleteTopLevelRejectsWhenChildrenExist() {
        when(categoryMapper.selectById(1L)).thenReturn(category(1L, 0L, "数码", 1, 10));
        when(categoryMapper.countByParentId(1L)).thenReturn(2);

        assertCode("A0006", () -> service.deleteCategory(1L));

        verify(categoryMapper, never()).deleteById(anyLong());
    }

    @Test
    void deleteCategoryRejectsMissingRow() {
        when(categoryMapper.selectById(9L)).thenReturn(null);
        assertCode("A2005", () -> service.deleteCategory(9L));
    }

    private void assertCode(String expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected, ex.getCode(),
                () -> "期望错误码 " + expected + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private void stubInsertAssignsId(long id) {
        doAnswer(inv -> {
            inv.<Category>getArgument(0).setId(id);
            return null;
        }).when(categoryMapper).insert(any(Category.class));
    }

    private Category category(Long id, Long parentId, String name, Integer level, Integer sort) {
        Category c = new Category();
        c.setId(id);
        c.setParentId(parentId);
        c.setName(name);
        c.setLevel(level);
        c.setSort(sort);
        return c;
    }
}
