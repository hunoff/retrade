package com.retrade.product.controller;

import com.retrade.common.core.domain.Result;
import com.retrade.product.dto.CategoryTreeNodeVO;
import com.retrade.product.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 类目接口（《P0 接口契约》§4.10）。
 *
 * <p>{@code GET /api/v1/categories} 为<b>公开</b>接口（无需登录），
 * 已在 {@code JwtAuthFilter} 的白名单中放行。</p>
 */
@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** 一二级类目树 */
    @GetMapping
    public Result<List<CategoryTreeNodeVO>> tree() {
        return Result.success(categoryService.tree());
    }
}
