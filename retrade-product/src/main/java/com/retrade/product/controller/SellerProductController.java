package com.retrade.product.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.domain.Result;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import com.retrade.product.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 某卖家的在售商品（《P0 接口契约》§4.9，公开）。
 *
 * <p>独立成一个控制器是因为契约路径是 {@code /api/v1/users/{id}/products}，
 * 无法挂在 {@code /api/v1/products} 之下（Spring 会拼接类级别路径）。</p>
 */
@Tag(name = "卖家商品 SellerProduct", description = "卖家在售商品查询接口")
@RestController
@RequestMapping("/api/v1/users")
public class SellerProductController {

    private final ProductService productService;

    public SellerProductController(ProductService productService) {
        this.productService = productService;
    }

    /** 该卖家的在售商品（仅 status=2），查询参数与 /products 一致 */
    @Operation(summary = "卖家在售商品列表")
    @GetMapping("/{sellerId}/products")
    public Result<PageVO<ProductListVO>> listBySeller(@PathVariable Long sellerId,
                                                      @ModelAttribute ProductQuery query) {
        query.setSellerId(sellerId);
        return Result.success(productService.list(query));
    }
}
