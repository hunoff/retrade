package com.retrade.product.service.impl;

import com.retrade.common.api.ProductApi;
import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.api.dto.SearchParam;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.stock.StockLockManager;
import com.retrade.common.storage.FileStorageService;
import com.retrade.product.cache.NoopProductReadCache;
import com.retrade.product.config.ProductProperties;
import com.retrade.product.domain.Category;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductAuditLog;
import com.retrade.product.domain.ProductWithSeller;
import com.retrade.product.dto.ProductCreateRequest;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import com.retrade.product.dto.ProductUpdateRequest;
import com.retrade.product.dto.PublishResultVO;
import com.retrade.product.mapper.CategoryMapper;
import com.retrade.product.mapper.ProductAuditLogMapper;
import com.retrade.product.mapper.ProductMapper;
import com.retrade.product.service.CategoryService;
import com.retrade.product.service.ProductFavoriteService;
import com.retrade.product.service.ProductImageService;
import com.retrade.product.state.ProductEvent;
import com.retrade.product.state.ProductStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ProductServiceImpl 单元测试：覆盖发布/编辑/下架/审核/详情/列表/搜索/库存等主流程与显式校验分支。
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductMapper productMapper;
    @Mock
    private ProductAuditLogMapper auditLogMapper;
    @Mock
    private ProductImageService productImageService;
    @Mock
    private CategoryService categoryService;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private ProductFavoriteService productFavoriteService;
    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private StockLockManager stockLockManager;

    private ProductProperties properties;
    private ProductServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new ProductProperties();
        properties.setAutoApprove(true);
        properties.setMaxImages(9);
        properties.setRelatedLimit(6);
        service = new ProductServiceImpl(productMapper, auditLogMapper, productImageService,
                categoryService, categoryMapper, productFavoriteService, fileStorageService,
                properties, stockLockManager, new NoopProductReadCache());
    }

    // ===== 基础 CRUD =====

    @Test
    void selectByIdReturnsMapperResult() {
        Product p = new Product();
        p.setId(7L);
        when(productMapper.selectById(7L)).thenReturn(p);

        assertEquals(p, service.selectById(7L));
    }

    @Test
    void listBySellerIdDelegatesToMapper() {
        Product p = new Product();
        when(productMapper.selectBySellerId(3L)).thenReturn(List.of(p));

        assertEquals(List.of(p), service.listBySellerId(3L));
    }

    @Test
    void createReturnsGeneratedId() {
        doAnswer(inv -> {
            inv.<Product>getArgument(0).setId(11L);
            return 1;
        }).when(productMapper).insert(any(Product.class));

        Product p = new Product();
        assertEquals(11L, service.create(p));
    }

    @Test
    void updateDelegatesToMapper() {
        Product p = new Product();
        when(productMapper.updateById(p)).thenReturn(1);

        assertEquals(1, service.update(p));
    }

    @Test
    void changeStatusTransitionsThroughStateMachine() {
        Product p = product(5L, 9L, 1); // PENDING
        when(productMapper.selectById(5L)).thenReturn(p);
        when(productMapper.updateStatus(5L, ProductStatus.ON_SALE.getCode())).thenReturn(1);

        assertEquals(1, service.changeStatus(5L, ProductEvent.APPROVE));
        verify(productMapper).updateStatus(5L, ProductStatus.ON_SALE.getCode());
    }

    // ===== 列表 / 详情 =====

    @Test
    void listNormalizesQueryAndMaps() {
        ProductWithSeller row = withSeller(1L, 9L, 2);
        when(productMapper.countByCondition(any(ProductQuery.class))).thenReturn(1L);
        when(productMapper.selectListByCondition(any(ProductQuery.class), anyLong(), anyInt()))
                .thenReturn(List.of(row));

        PageVO<ProductListVO> result = service.list(new ProductQuery());

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals("手机", result.getList().get(0).getTitle());
    }

    @Test
    void listRejectsReversePriceRange() {
        ProductQuery q = new ProductQuery();
        q.setMinPrice(new BigDecimal("100"));
        q.setMaxPrice(new BigDecimal("10"));
        assertCode(ErrorCode.PARAM_INVALID, () -> service.list(q));
    }

    @Test
    void detailVisibleOnSaleAssemblesVo() {
        ProductWithSeller row = withSeller(2L, 9L, 2); // ON_SALE 可见
        row.setViewCount(10);
        when(productMapper.selectWithSellerById(2L)).thenReturn(row);
        when(productMapper.selectById(2L)).thenReturn(row);
        // incrViewCount 先提交，requireVisibleProduct 再读应拿到 +1 后的值（模拟真实 DB 行为）
        when(productMapper.incrViewCount(2L)).thenAnswer(inv -> {
            row.setViewCount(row.getViewCount() == null ? 1 : row.getViewCount() + 1);
            return 1;
        });
        when(productImageService.listUrls(2L)).thenReturn(List.of());
        Category cat = category(20L, 0L, "数码");
        when(categoryService.selectById(20L)).thenReturn(cat);
        when(productMapper.selectRelated(eq(2L), anyLong(), anyLong(), anyInt())).thenReturn(List.of());

        ProductDetailVO vo = service.detail(2L);

        assertNotNull(vo);
        assertEquals(2L, vo.getId());
        assertEquals(Integer.valueOf(11), row.getViewCount());
    }

    @Test
    void detailForbiddenWhenNotOnSale() {
        ProductWithSeller row = withSeller(2L, 9L, 3); // 已下架不可见
        when(productMapper.selectWithSellerById(2L)).thenReturn(row);
        assertCode(ErrorCode.PRODUCT_FORBIDDEN, () -> service.detail(2L));
    }

    @Test
    void detailForOwnerRequiresOwnership() {
        ProductWithSeller row = withSeller(2L, 9L, 2);
        when(productMapper.selectWithSellerById(2L)).thenReturn(row);
        when(productImageService.listUrls(2L)).thenReturn(List.of());
        Category cat = category(20L, 0L, "数码");
        when(categoryService.selectById(20L)).thenReturn(cat);

        // 非本人
        assertCode(ErrorCode.PRODUCT_FORBIDDEN, () -> service.detailForOwner(8L, 2L));

        // 本人
        ProductDetailVO vo = service.detailForOwner(9L, 2L);
        assertNotNull(vo);
    }

    // ===== 发布 =====

    @Test
    void publishAutoApproveOnSale() {
        stubInsertAssignsId(21L);
        when(categoryService.isSecondLevel(30L)).thenReturn(true);

        PublishResultVO r = service.publish(9L, validCreate());

        assertEquals(21L, r.getId());
        assertEquals(ProductStatus.ON_SALE.getCode(), r.getStatus());
    }

    @Test
    void publishPendingWhenAutoApproveOff() {
        properties.setAutoApprove(false);
        stubInsertAssignsId(22L);
        when(categoryService.isSecondLevel(30L)).thenReturn(true);

        PublishResultVO r = service.publish(9L, validCreate());

        assertEquals(ProductStatus.PENDING.getCode(), r.getStatus());
    }

    @Test
    void publishValidatesTitleAndCategoryAndPrice() {
        when(categoryService.isSecondLevel(30L)).thenReturn(true);
        // 空标题
        ProductCreateRequest req = validCreate();
        req.setTitle("  ");
        assertCode(ErrorCode.PRODUCT_ILLEGAL, () -> service.publish(9L, req));

        // 非二级类目
        when(categoryService.isSecondLevel(31L)).thenReturn(false);
        ProductCreateRequest req2 = validCreate();
        req2.setCategoryId(31L);
        assertCode(ErrorCode.CATEGORY_NOT_FOUND, () -> service.publish(9L, req2));

        // 价格 <= 0
        ProductCreateRequest req3 = validCreate();
        req3.setPrice(BigDecimal.ZERO);
        assertCode(ErrorCode.PRODUCT_ILLEGAL, () -> service.publish(9L, req3));

        // 原价低于售价
        ProductCreateRequest req4 = validCreate();
        req4.setOriginalPrice(BigDecimal.TEN);
        assertCode(ErrorCode.PRODUCT_ILLEGAL, () -> service.publish(9L, req4));

        // 成色非法
        ProductCreateRequest req5 = validCreate();
        req5.setConditionLevel(9);
        assertCode(ErrorCode.PARAM_INVALID, () -> service.publish(9L, req5));
    }

    @Test
    void publishRejectsNullAndLongDescriptionAndBadStock() {
        // null 请求
        assertCode(ErrorCode.PARAM_INVALID, () -> service.publish(9L, null));

        when(categoryService.isSecondLevel(30L)).thenReturn(true);
        // 详情超长
        ProductCreateRequest req = validCreate();
        req.setDescription("x".repeat(2001));
        assertCode(ErrorCode.PRODUCT_ILLEGAL, () -> service.publish(9L, req));

        // 库存 < 1
        ProductCreateRequest req2 = validCreate();
        req2.setStock(0);
        assertCode(ErrorCode.PARAM_INVALID, () -> service.publish(9L, req2));
    }

    // ===== 编辑 =====

    @Test
    void updateProductAppliesFields() {
        Product owned = product(2L, 9L, 2); // ON_SALE，本人
        when(productMapper.selectById(2L)).thenReturn(owned);
        when(categoryService.isSecondLevel(30L)).thenReturn(true);
        ProductWithSeller after = withSeller(2L, 9L, 2);
        when(productMapper.selectWithSellerById(2L)).thenReturn(after);
        when(productMapper.updateById(any(Product.class))).thenReturn(1);

        ProductUpdateRequest req = new ProductUpdateRequest();
        req.setTitle("新标题");
        req.setPrice(new BigDecimal("88"));
        req.setCategoryId(30L);

        ProductListVO vo = service.updateProduct(9L, 2L, req);
        assertNotNull(vo);
        verify(productMapper).updateById(any(Product.class));
    }

    @Test
    void updateProductValidations() {
        Product owned = product(2L, 9L, 2);
        when(productMapper.selectById(2L)).thenReturn(owned);

        // 非本人
        assertCode(ErrorCode.PRODUCT_FORBIDDEN, () -> service.updateProduct(8L, 2L, new ProductUpdateRequest()));

        // 空请求
        when(productMapper.selectById(2L)).thenReturn(owned);
        assertCode(ErrorCode.PARAM_INVALID, () -> service.updateProduct(9L, 2L, null));

        // 标题空
        ProductUpdateRequest r1 = new ProductUpdateRequest();
        r1.setTitle("");
        assertCode(ErrorCode.PRODUCT_ILLEGAL, () -> service.updateProduct(9L, 2L, r1));

        // 价格 <= 0
        ProductUpdateRequest r2 = new ProductUpdateRequest();
        r2.setPrice(BigDecimal.ZERO);
        assertCode(ErrorCode.PRODUCT_ILLEGAL, () -> service.updateProduct(9L, 2L, r2));

        // 成色非法
        ProductUpdateRequest r3 = new ProductUpdateRequest();
        r3.setConditionLevel(0);
        assertCode(ErrorCode.PARAM_INVALID, () -> service.updateProduct(9L, 2L, r3));
    }

    // ===== 下架 =====

    @Test
    void offShelfOnSaleUsesOffShelfEvent() {
        Product p = product(2L, 9L, 2); // ON_SALE
        when(productMapper.selectById(2L)).thenReturn(p);
        when(productMapper.updateStatus(2L, ProductStatus.OFF_SHELF.getCode())).thenReturn(1);

        service.offShelf(9L, 2L);
        verify(productMapper).updateStatus(2L, ProductStatus.OFF_SHELF.getCode());
    }

    @Test
    void offShelfPendingUsesRejectEvent() {
        Product p = product(2L, 9L, 1); // PENDING
        when(productMapper.selectById(2L)).thenReturn(p);
        when(productMapper.updateStatus(2L, ProductStatus.OFF_SHELF.getCode())).thenReturn(1);

        service.offShelf(9L, 2L);
        verify(productMapper).updateStatus(2L, ProductStatus.OFF_SHELF.getCode());
    }

    @Test
    void offShelfRejectsIllegalState() {
        Product p = product(2L, 9L, 4); // SOLD_OUT 终态不可下架
        when(productMapper.selectById(2L)).thenReturn(p);
        assertCode(ErrorCode.PRODUCT_SOLD, () -> service.offShelf(9L, 2L));
    }

    // ===== 图片 =====

    @Test
    void uploadImagesAddsAndSetsCover() {
        Product p = product(2L, 9L, 2);
        when(productMapper.selectById(2L)).thenReturn(p);
        when(productImageService.countByProductId(2L)).thenReturn(0);
        when(fileStorageService.uploadImage(any(MultipartFile.class), eq("product"))).thenReturn("url1");
        when(productImageService.listUrls(2L)).thenReturn(List.of("url1"));
        when(productMapper.updateCoverImage(2L, "url1")).thenReturn(1);

        MultipartFile f = new MockMultipartFile("file", "a.png", "image/png", "x".getBytes());
        List<String> urls = service.uploadImages(9L, 2L, List.of(f));

        assertEquals(List.of("url1"), urls);
        verify(productImageService).add(2L, "url1");
        verify(productMapper).updateCoverImage(2L, "url1");
    }

    @Test
    void uploadImagesRejectsEmptyAndExceed() {
        Product p = product(2L, 9L, 2);
        when(productMapper.selectById(2L)).thenReturn(p);

        // 空
        assertCode(ErrorCode.PARAM_INVALID, () -> service.uploadImages(9L, 2L, List.of()));

        // 超上限：已 9 张再传 1 张
        when(productImageService.countByProductId(2L)).thenReturn(9);
        MultipartFile f = new MockMultipartFile("file", "a.png", "image/png", "x".getBytes());
        assertCode(ErrorCode.PRODUCT_IMAGES_EXCEED, () -> service.uploadImages(9L, 2L, List.of(f)));
    }

    // ===== 管理员审核 =====

    @Test
    void auditApproveTransitionsAndLogs() {
        Product p = product(2L, 9L, 1); // PENDING
        when(productMapper.selectById(2L)).thenReturn(p);
        when(productMapper.updateStatus(2L, ProductStatus.ON_SALE.getCode())).thenReturn(1);
        when(auditLogMapper.insert(any(ProductAuditLog.class))).thenReturn(1);

        AuditResultVO vo = service.audit(1L, 2L, "approve", "ok");
        assertEquals("approve", vo.getAction());
        assertEquals(ProductStatus.ON_SALE.getCode(), vo.getNewStatus());
        verify(auditLogMapper).insert(any(ProductAuditLog.class));
    }

    @Test
    void auditBanRequiresReason() {
        // 空原因 → AUDIT_REASON_REQUIRED
        assertCode(ErrorCode.AUDIT_REASON_REQUIRED, () -> service.audit(1L, 2L, "ban", "  "));
        // 非法动作 → AUDIT_ACTION_INVALID
        assertCode(ErrorCode.AUDIT_ACTION_INVALID, () -> service.audit(1L, 2L, "hack", "r"));
        // 空动作 → PARAM_INVALID
        assertCode(ErrorCode.PARAM_INVALID, () -> service.audit(1L, 2L, null, "r"));
    }

    @Test
    void auditBanAndRejectAndOffShelf() {
        // ban：PENDING → BANNED
        Product p1 = product(2L, 9L, 1);
        when(productMapper.selectById(2L)).thenReturn(p1);
        when(productMapper.updateStatus(2L, ProductStatus.BANNED.getCode())).thenReturn(1);
        when(auditLogMapper.insert(any(ProductAuditLog.class))).thenReturn(1);
        AuditResultVO ban = service.audit(1L, 2L, "ban", "违规");
        assertEquals(ProductStatus.BANNED.getCode(), ban.getNewStatus());

        // reject：PENDING → OFF_SHELF
        Product p2 = product(3L, 9L, 1);
        when(productMapper.selectById(3L)).thenReturn(p2);
        when(productMapper.updateStatus(3L, ProductStatus.OFF_SHELF.getCode())).thenReturn(1);
        AuditResultVO reject = service.audit(1L, 3L, "reject", "不合规定");
        assertEquals(ProductStatus.OFF_SHELF.getCode(), reject.getNewStatus());

        // off_shelf：ON_SALE → OFF_SHELF
        Product p3 = product(4L, 9L, 2);
        when(productMapper.selectById(4L)).thenReturn(p3);
        when(productMapper.updateStatus(4L, ProductStatus.OFF_SHELF.getCode())).thenReturn(1);
        AuditResultVO off = service.audit(1L, 4L, "off_shelf", null);
        assertEquals(ProductStatus.OFF_SHELF.getCode(), off.getNewStatus());
    }

    // ===== 类目配置委托 =====

    @Test
    void categoryDelegatesToCategoryService() {
        service.createCategory("手机", 1L, 2, 1);
        service.updateCategory(1L, "手机", 2);
        service.deleteCategory(1L);
        verify(categoryService).createCategory("手机", 1L, 2, 1);
        verify(categoryService).updateCategory(1L, "手机", 2);
        verify(categoryService).deleteCategory(1L);
    }

    // ===== 跨模块契约 =====

    @Test
    void getOnSaleSnapshotReturnsOrThrows() {
        Product p = product(2L, 9L, 2);
        when(productMapper.selectOnSaleById(2L)).thenReturn(p);
        ProductApi.ProductOrderSnapshot snap = service.getOnSaleSnapshot(2L);
        assertNotNull(snap);

        when(productMapper.selectOnSaleById(3L)).thenReturn(null);
        assertCode(ErrorCode.PRODUCT_NOT_BUYABLE, () -> service.getOnSaleSnapshot(3L));
    }

    @Test
    void getSummaryNullWhenMissing() {
        when(productMapper.selectById(5L)).thenReturn(null);
        assertNull(service.getSummary(5L));
    }

    @Test
    void decrementStockValidatesQuantity() {
        assertCode(ErrorCode.PARAM_INVALID, () -> service.decrementStock(2L, 0));
        when(productMapper.decrementStock(2L, 3)).thenReturn(1);
        assertEquals(1, service.decrementStock(2L, 3));
    }

    @Test
    void restoreStockRefreshesRedisMirror() {
        assertCode(ErrorCode.PARAM_INVALID, () -> service.restoreStock(2L, 0));
        Product p = new Product();
        p.setStock(5);
        when(productMapper.restoreStock(2L, 3)).thenReturn(1);
        when(productMapper.selectById(2L)).thenReturn(p);
        assertEquals(1, service.restoreStock(2L, 3));
        verify(stockLockManager).setStock(2L, 5);
    }

    // ===== 搜索 / 收藏 / 类目概要 =====

    @Test
    void searchProductsRejectsReversePriceAndMaps() {
        SearchParam param = new SearchParam();
        param.setMinPrice(new BigDecimal("100"));
        param.setMaxPrice(new BigDecimal("10"));
        assertCode(ErrorCode.PARAM_INVALID, () -> service.searchProducts(param));

        SearchParam ok = new SearchParam();
        Product p = product(2L, 9L, 2);
        when(productMapper.selectBySearchParam(any(SearchParam.class), anyLong(), anyInt())).thenReturn(List.of(p));
        when(productMapper.countBySearchParam(any(SearchParam.class))).thenReturn(1L);
        PageVO<ProductApi.ProductSearchItem> r = service.searchProducts(ok);
        assertEquals(1, r.getList().size());
    }

    @Test
    void searchProductsNullParamDefaults() {
        when(productMapper.selectBySearchParam(any(SearchParam.class), anyLong(), anyInt())).thenReturn(List.of());
        when(productMapper.countBySearchParam(any(SearchParam.class))).thenReturn(0L);
        PageVO<ProductApi.ProductSearchItem> r = service.searchProducts(null);
        assertNotNull(r);
    }

    @Test
    void getFavoriteProductIdsHandlesNullAndUser() {
        assertEquals(Set.of(), service.getFavoriteProductIds(null));
        when(productFavoriteService.listProductIds(9L)).thenReturn(List.of(1L, 2L));
        assertEquals(Set.of(1L, 2L), service.getFavoriteProductIds(9L));
    }

    @Test
    void getCategoryBriefsHandlesEmptyAndFills() {
        assertEquals(0, service.getCategoryBriefs(Set.of()).size());
        Category c = category(20L, 0L, "数码");
        when(categoryMapper.selectByIds(Set.of(20L))).thenReturn(List.of(c));
        assertEquals(1, service.getCategoryBriefs(Set.of(20L)).size());
    }

    @Test
    void getProductCategoryIdsHandlesEmptyAndFills() {
        assertEquals(0, service.getProductCategoryIds(Set.of()).size());
        Product p = product(2L, 9L, 2);
        when(productMapper.selectCategoryByIds(Set.of(2L))).thenReturn(List.of(p));
        assertEquals(20L, (long) service.getProductCategoryIds(Set.of(2L)).get(2L));
    }

    @Test
    void relatedReturnsMappedList() {
        Product p = product(2L, 9L, 2);
        when(productMapper.selectById(2L)).thenReturn(p);
        ProductWithSeller rel = withSeller(3L, 9L, 2);
        when(productMapper.selectRelated(eq(2L), anyLong(), anyLong(), anyInt())).thenReturn(List.of(rel));
        assertEquals(1, service.related(2L).size());
    }

    // ===== 辅助 =====

    private void assertCode(ErrorCode expected, Runnable action) {
        BizException ex = assertThrows(BizException.class, action::run);
        assertEquals(expected.getCode(), ex.getCode(),
                () -> "期望错误码 " + expected.getCode() + "，实际 " + ex.getCode() + "：" + ex.getMsg());
    }

    private void stubInsertAssignsId(long id) {
        doAnswer(inv -> {
            inv.<Product>getArgument(0).setId(id);
            return 1;
        }).when(productMapper).insert(any(Product.class));
    }

    private Product product(Long id, Long sellerId, int status) {
        Product p = new Product();
        p.setId(id);
        p.setSellerId(sellerId);
        p.setStatus(status);
        p.setCategoryId(20L);
        p.setStock(1);
        return p;
    }

    private ProductWithSeller withSeller(Long id, Long sellerId, int status) {
        ProductWithSeller p = new ProductWithSeller();
        p.setId(id);
        p.setSellerId(sellerId);
        p.setStatus(status);
        p.setTitle("手机");
        p.setConditionLevel(3);
        p.setCategoryId(20L);
        p.setPrice(new BigDecimal("99"));
        p.setSellerNickname("nick");
        p.setSellerAvatar("avatar");
        p.setSellerCreditScore(80);
        p.setStock(1);
        return p;
    }

    private Category category(Long id, Long parentId, String name) {
        Category c = new Category();
        c.setId(id);
        c.setParentId(parentId);
        c.setName(name);
        return c;
    }

    private ProductCreateRequest validCreate() {
        ProductCreateRequest req = new ProductCreateRequest();
        req.setTitle("九成新手机");
        req.setCategoryId(30L);
        req.setConditionLevel(3);
        req.setPrice(new BigDecimal("100"));
        req.setOriginalPrice(new BigDecimal("120"));
        req.setStock(1);
        req.setDescription("成色很好");
        return req;
    }
}
