package com.retrade.product.controller;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.domain.Result;
import com.retrade.product.dto.ProductCreateRequest;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import com.retrade.product.dto.ProductUpdateRequest;
import com.retrade.product.dto.PublishResultVO;
import com.retrade.product.service.ProductFavoriteService;
import com.retrade.product.service.ProductService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 商品接口（《P0 接口契约》§4）。
 *
 * <p>路径前缀 {@code /api/v1/products}。列表/详情/推荐为<b>公开</b>接口（无需登录），
 * 已在 {@code JwtAuthFilter} 中按「GET + 路径模式」放行；发布/编辑/下架/上传/收藏需 Bearer 令牌，
 * 由 {@code @AuthenticationPrincipal Long memberId} 取当前用户。</p>
 */
@Tag(name = "商品 Product", description = "商品发布/查询/收藏接口")
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;
    private final ProductFavoriteService favoriteService;

    public ProductController(ProductService productService, ProductFavoriteService favoriteService) {
        this.productService = productService;
        this.favoriteService = favoriteService;
    }

    /** 列表 + 筛选 + 排序（公开，仅已上架） */
    @GetMapping
    public Result<PageVO<ProductListVO>> list(@ModelAttribute ProductQuery query) {
        return Result.success(productService.list(query));
    }

    /** 卖家中心：本人全部商品（不限状态，支持 status 过滤 + 分页），需登录 */
    @GetMapping("/mine")
    public Result<PageVO<ProductListVO>> mine(@AuthenticationPrincipal Long memberId,
                                              @ModelAttribute ProductQuery query) {
        return Result.success(productService.myProducts(memberId, query));
    }

    /** 详情（公开，仅已上架，累加浏览量） */
    @GetMapping("/{id}")
    public Result<ProductDetailVO> detail(@PathVariable Long id) {
        return Result.success(productService.detail(id));
    }

    /** 同类推荐（公开） */
    @GetMapping("/{id}/related")
    public Result<List<ProductListVO>> related(@PathVariable Long id) {
        return Result.success(productService.related(id));
    }

    /** 发布商品 */
    @PostMapping
    public Result<PublishResultVO> publish(@AuthenticationPrincipal Long memberId,
                                           @RequestBody ProductCreateRequest request) {
        return Result.success(productService.publish(memberId, request));
    }

    /** 编辑商品（仅本人，已售罄不可改） */
    @PutMapping("/{id}")
    public Result<ProductListVO> update(@AuthenticationPrincipal Long memberId,
                                        @PathVariable Long id,
                                        @RequestBody ProductUpdateRequest request) {
        return Result.success(productService.updateProduct(memberId, id, request));
    }

    /** 下架商品（仅本人，已售罄不可下架） */
    @DeleteMapping("/{id}")
    public Result<Void> offShelf(@AuthenticationPrincipal Long memberId,
                                 @PathVariable Long id) {
        productService.offShelf(memberId, id);
        return Result.success();
    }

    /** 重新上架（仅本人，仅已下架可操作）：已下架(3) → 已上架(2) */
    @PatchMapping("/{id}/relist")
    public Result<Void> relist(@AuthenticationPrincipal Long memberId,
                               @PathVariable Long id) {
        productService.relist(memberId, id);
        return Result.success();
    }

    /** 追加商品图片（仅本人，单张 ≤5MB，累计 ≤9 张） */
    @PostMapping("/{id}/images")
    public Result<Map<String, List<String>>> uploadImages(@AuthenticationPrincipal Long memberId,
                                                          @PathVariable Long id,
                                                          @RequestParam("files") List<MultipartFile> files) {
        return Result.success(Map.of("urls", productService.uploadImages(memberId, id, files)));
    }

    /** 收藏（幂等） */
    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@AuthenticationPrincipal Long memberId,
                                 @PathVariable Long id) {
        favoriteService.favorite(memberId, id);
        return Result.success();
    }

    /** 取消收藏（幂等） */
    @Operation(summary = "取消收藏商品")
    @DeleteMapping("/{id}/favorite")
    public Result<Void> unfavorite(@AuthenticationPrincipal Long memberId,
                                   @PathVariable Long id) {
        favoriteService.unfavorite(memberId, id);
        return Result.success();
    }
}
