package com.retrade.product.service.impl;

import com.retrade.common.api.ProductApi;
import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.api.dto.SearchParam;
import com.retrade.common.core.domain.PageVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.stock.StockLockManager;
import com.retrade.common.storage.FileStorageService;
import com.retrade.product.cache.ProductReadCache;
import com.retrade.product.config.ProductProperties;
import com.retrade.product.domain.Category;
import com.retrade.product.domain.ConditionLevel;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductAuditLog;
import com.retrade.product.domain.ProductWithSeller;
import com.retrade.product.dto.CategoryBriefVO;
import com.retrade.product.dto.ProductCreateRequest;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import com.retrade.product.dto.ProductUpdateRequest;
import com.retrade.product.dto.PublishResultVO;
import com.retrade.product.dto.SellerBriefVO;
import com.retrade.product.mapper.CategoryMapper;
import com.retrade.product.mapper.ProductAuditLogMapper;
import com.retrade.product.mapper.ProductMapper;
import com.retrade.product.service.CategoryService;
import com.retrade.product.service.ProductFavoriteService;
import com.retrade.product.service.ProductImageService;
import com.retrade.product.service.ProductService;
import com.retrade.product.state.ProductEvent;
import com.retrade.product.state.ProductStateMachine;
import com.retrade.product.state.ProductStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 商品业务实现。
 *
 * <p>参数校验一律显式抛 {@link BizException}，不用 {@code @Valid}——
 * RuoYi 的全局异常处理器会接管参数校验异常并返回 AjaxResult，破坏 C2C 统一响应契约。</p>
 */
@Service
public class ProductServiceImpl implements ProductService {

    /** 标题长度上限 */
    private static final int MAX_TITLE = 100;
    /** 详情长度上限（BR4） */
    private static final int MAX_DESCRIPTION = 2000;
    /** 列表每页上限，防止 size 过大拖垮查询 */
    private static final int MAX_PAGE_SIZE = 100;

    private final ProductMapper productMapper;
    private final ProductAuditLogMapper auditLogMapper;
    private final ProductImageService productImageService;
    private final CategoryService categoryService;
    private final CategoryMapper categoryMapper;
    private final ProductFavoriteService productFavoriteService;
    private final FileStorageService fileStorageService;
    private final ProductProperties properties;
    private final StockLockManager stockLockManager;
    private final ProductReadCache readCache;

    public ProductServiceImpl(ProductMapper productMapper,
                              ProductAuditLogMapper auditLogMapper,
                              ProductImageService productImageService,
                              CategoryService categoryService,
                              CategoryMapper categoryMapper,
                              ProductFavoriteService productFavoriteService,
                              FileStorageService fileStorageService,
                              ProductProperties properties,
                              StockLockManager stockLockManager,
                              ProductReadCache readCache) {
        this.productMapper = productMapper;
        this.auditLogMapper = auditLogMapper;
        this.productImageService = productImageService;
        this.categoryService = categoryService;
        this.categoryMapper = categoryMapper;
        this.productFavoriteService = productFavoriteService;
        this.fileStorageService = fileStorageService;
        this.properties = properties;
        this.stockLockManager = stockLockManager;
        this.readCache = readCache;
    }

    // ===== 基础（步骤 5） =====

    @Override
    public Product selectById(Long id) {
        return productMapper.selectById(id);
    }

    @Override
    public List<Product> listBySellerId(Long sellerId) {
        return productMapper.selectBySellerId(sellerId);
    }

    @Override
    public Long create(Product product) {
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    public int update(Product product) {
        return productMapper.updateById(product);
    }

    @Override
    public int changeStatus(Long id, ProductEvent event) {
        Product product = requireProduct(id);
        ProductStatus current = ProductStatus.fromCode(product.getStatus());
        // 非法跃迁由状态机抛 A0006
        ProductStatus next = ProductStateMachine.transition(current, event);
        int rows = productMapper.updateStatus(id, next.getCode());
        // 状态变更影响详情/推荐/列表（在售集合变化）→ 失效缓存
        readCache.evictDetail(id);
        readCache.evictRelated(id);
        readCache.bumpCatalogVersion();
        return rows;
    }

    // ===== 列表 / 详情 =====

    @Override
    public PageVO<ProductListVO> list(ProductQuery query) {
        ProductQuery q = normalizeQuery(query);
        return readCache.getList(q, () -> {
            long total = productMapper.countByCondition(q);
            long offset = (long) (q.getPage() - 1) * q.getSize();
            List<ProductWithSeller> rows = productMapper.selectListByCondition(q, offset, q.getSize());
            return new PageVO<>(rows.stream().map(this::toListVO).toList(), total, q.getPage(), q.getSize());
        });
    }

    @Override
    public PageVO<ProductListVO> myProducts(Long memberId, ProductQuery query) {
        ProductQuery q = normalizeQuery(query);
        long total = productMapper.countMyProducts(memberId, q.getStatus());
        long offset = (long) (q.getPage() - 1) * q.getSize();
        List<ProductWithSeller> rows = productMapper.selectMyProducts(memberId, q.getStatus(), offset, q.getSize());
        return new PageVO<>(rows.stream().map(this::toListVO).toList(), total, q.getPage(), q.getSize());
    }

    @Override
    public ProductDetailVO detail(Long id) {
        // 浏览量每次都自增（轻量单 UPDATE）；VO 组装走缓存，命中不重复 join/子查询
        productMapper.incrViewCount(id);
        return readCache.getDetail(id, () -> {
            ProductWithSeller product = requireVisibleProduct(id);
            return toDetailVO(product, true);
        });
    }

    @Override
    public ProductDetailVO detailForOwner(Long sellerId, Long id) {
        ProductWithSeller product = requireProductWithSeller(id);
        if (!Objects.equals(product.getSellerId(), sellerId)) {
            throw new BizException(ErrorCode.PRODUCT_FORBIDDEN);
        }
        return toDetailVO(product, false);
    }

    // ===== 发布 / 编辑 / 下架 =====

    @Override
    public PublishResultVO publish(Long sellerId, ProductCreateRequest request) {
        validateCreateRequest(request);

        LocalDateTime now = LocalDateTime.now();
        Product product = new Product();
        product.setSellerId(sellerId);
        product.setCategoryId(request.getCategoryId());
        product.setTitle(request.getTitle().trim());
        product.setDescription(trimToNull(request.getDescription()));
        product.setConditionLevel(request.getConditionLevel());
        product.setPrice(request.getPrice());
        product.setOriginalPrice(request.getOriginalPrice());
        product.setStock(request.getStock() == null ? 1 : request.getStock());
        product.setStatus(properties.isAutoApprove()
                ? ProductStatus.ON_SALE.getCode()
                : ProductStatus.PENDING.getCode());
        product.setViewCount(0);
        product.setFavCount(0);
        product.setCoverImage(null);
        product.setDeleted(0);
        product.setCreatedAt(now);
        product.setUpdatedAt(now);

        Long id = create(product);
        // 新商品可能进入在售集合 → 令列表缓存整体失效
        readCache.bumpCatalogVersion();
        String message = properties.isAutoApprove() ? "发布成功，商品已上架" : "发布成功，已进入待审核";
        return new PublishResultVO(id, product.getStatus(), message);
    }

    @Override
    public ProductListVO updateProduct(Long sellerId, Long id, ProductUpdateRequest request) {
        Product product = requireOwnedProduct(sellerId, id);
        rejectIfSoldOut(product);

        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        if (request.getTitle() != null) {
            String title = request.getTitle().trim();
            if (title.isEmpty() || title.length() > MAX_TITLE) {
                throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "标题需为 1–100 字");
            }
            product.setTitle(title);
        }
        if (request.getCategoryId() != null) {
            requireSecondLevelCategory(request.getCategoryId());
            product.setCategoryId(request.getCategoryId());
        }
        if (request.getConditionLevel() != null) {
            if (!ConditionLevel.isValid(request.getConditionLevel())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "成色需为 1–5");
            }
            product.setConditionLevel(request.getConditionLevel());
        }
        if (request.getPrice() != null) {
            if (request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "价格须大于 0");
            }
            product.setPrice(request.getPrice());
        }
        if (request.getOriginalPrice() != null) {
            product.setOriginalPrice(request.getOriginalPrice());
        }
        requireOriginalPriceNotLower(product);
        if (request.getDescription() != null) {
            String description = request.getDescription().trim();
            if (description.length() > MAX_DESCRIPTION) {
                throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "详情不能超过 2000 字");
            }
            product.setDescription(description);
        }
        if (request.getStock() != null) {
            if (request.getStock() < 1) {
                throw new BizException(ErrorCode.PARAM_INVALID, "库存至少为 1");
            }
            product.setStock(request.getStock());
        }

        productMapper.updateById(product);
        // 标题/价格/封面等变更影响详情与列表展示 → 失效
        readCache.evictDetail(id);
        readCache.evictRelated(id);
        readCache.bumpCatalogVersion();
        return toListVO(requireProductWithSeller(id));
    }

    @Override
    public void offShelf(Long sellerId, Long id) {
        Product product = requireOwnedProduct(sellerId, id);
        rejectIfSoldOut(product);

        ProductStatus current = ProductStatus.fromCode(product.getStatus());
        ProductEvent event;
        if (current == ProductStatus.ON_SALE) {
            event = ProductEvent.OFF_SHELF;
        } else if (current == ProductStatus.PENDING) {
            // 待审核商品被卖家撤回，落到已下架（1 → 3）
            event = ProductEvent.REJECT;
        } else {
            throw new BizException(ErrorCode.BIZ_REJECTED,
                    "当前状态（" + current.getDesc() + "）不可下架");
        }
        changeStatus(id, event);
    }

    @Override
    public void relist(Long sellerId, Long id) {
        Product product = requireOwnedProduct(sellerId, id);
        ProductStatus current = ProductStatus.fromCode(product.getStatus());
        if (current != ProductStatus.OFF_SHELF) {
            throw new BizException(ErrorCode.BIZ_REJECTED,
                    "仅已下架商品可重新上架，当前状态：" + current.getDesc());
        }
        // 已下架(3) --APPROVE--> 已上架(2)
        changeStatus(id, ProductEvent.APPROVE);
    }

    // ===== 图片 =====

    @Override
    public List<String> uploadImages(Long sellerId, Long id, List<MultipartFile> files) {
        Product product = requireOwnedProduct(sellerId, id);
        rejectIfSoldOut(product);

        if (files == null || files.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请选择要上传的图片");
        }
        int existing = productImageService.countByProductId(id);
        if (existing + files.size() > properties.getMaxImages()) {
            throw new BizException(ErrorCode.PRODUCT_IMAGES_EXCEED,
                    "单商品图片上限 " + properties.getMaxImages() + " 张，当前已有 " + existing + " 张");
        }

        List<String> newUrls = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            newUrls.add(fileStorageService.uploadImage(file, "product"));
        }
        for (String url : newUrls) {
            productImageService.add(id, url);
        }
        // 首图作为封面
        if (product.getCoverImage() == null && !newUrls.isEmpty()) {
            productMapper.updateCoverImage(id, newUrls.get(0));
        }
        // 图片/封面变更影响详情与列表展示 → 失效
        readCache.evictDetail(id);
        readCache.evictRelated(id);
        readCache.bumpCatalogVersion();
        return productImageService.listUrls(id);
    }

    // ===== 相关推荐 =====

    @Override
    public List<ProductListVO> related(Long id) {
        return readCache.getRelated(id, () -> {
            Product product = requireProduct(id);
            return productMapper
                    .selectRelated(id, product.getSellerId(), product.getCategoryId(), properties.getRelatedLimit())
                    .stream()
                    .map(this::toListVO)
                    .toList();
        });
    }

    // ===== 管理员接口（步骤 7） =====

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AuditResultVO audit(Long adminId, Long productId, String action, String reason) {
        ProductEvent event = resolveAuditEvent(action);
        // 封禁必须填违规原因（BR6 留痕）
        if (event == ProductEvent.BAN && (reason == null || reason.trim().isEmpty())) {
            throw new BizException(ErrorCode.AUDIT_REASON_REQUIRED);
        }

        Product product = requireProduct(productId);
        // 经状态机校验合法跃迁；非法跃迁抛 A0006（与卖家自发操作共用同一套规则）
        ProductStatus next = ProductStateMachine.transition(
                ProductStatus.fromCode(product.getStatus()), event);
        productMapper.updateStatus(productId, next.getCode());

        // 审核/封禁改变在售集合与详情 → 失效缓存
        readCache.evictDetail(productId);
        readCache.evictRelated(productId);
        readCache.bumpCatalogVersion();

        // 写审核留痕：状态变更与日志在同一事务，保证可审计
        ProductAuditLog log = new ProductAuditLog();
        log.setProductId(productId);
        log.setAdminId(adminId);
        log.setAction(action);
        log.setReason(trimToNull(reason));
        auditLogMapper.insert(log);

        // 返回新状态与卖家 id，供 retrade-admin 写 admin_operation_log 并通知卖家
        return new AuditResultVO(productId, product.getSellerId(), action, next.getCode());
    }

    /** 将审核动作字符串映射为状态机事件；非法动作抛 A2009 */
    private ProductEvent resolveAuditEvent(String action) {
        if (action == null || action.trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "审核动作不能为空");
        }
        return switch (action.trim()) {
            case "approve" -> ProductEvent.APPROVE;
            case "reject" -> ProductEvent.REJECT;
            case "ban" -> ProductEvent.BAN;
            case "off_shelf" -> ProductEvent.OFF_SHELF;
            default -> throw new BizException(ErrorCode.AUDIT_ACTION_INVALID);
        };
    }

    // ===== 管理员类目配置（M4 步骤7，委托 CategoryServiceImpl 执行领域校验） =====

    @Override
    public long createCategory(String name, Long parentId, Integer level, Integer sort) {
        return categoryService.createCategory(name, parentId, level, sort);
    }

    @Override
    public void updateCategory(Long id, String name, Integer sort) {
        categoryService.updateCategory(id, name, sort);
    }

    @Override
    public void deleteCategory(Long id) {
        categoryService.deleteCategory(id);
    }

    // ===== 跨模块契约（交易域下单调用） =====

    @Override
    public ProductApi.ProductOrderSnapshot getOnSaleSnapshot(Long productId) {
        Product product = productMapper.selectOnSaleById(productId);
        if (product == null) {
            // 不存在或非在售统一按「不可购买」处理
            throw new BizException(ErrorCode.PRODUCT_NOT_BUYABLE);
        }
        int stock = product.getStock() == null ? 0 : product.getStock();
        return new ProductApi.ProductOrderSnapshot(
                product.getId(), product.getSellerId(), product.getTitle(),
                product.getPrice(), product.getCoverImage(), stock);
    }

    @Override
    public ProductSummary getSummary(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            return null;
        }
        int stock = product.getStock() == null ? 0 : product.getStock();
        return new ProductApi.ProductSummary(product.getId(), product.getSellerId(), product.getTitle(),
                product.getPrice(), product.getCoverImage(), product.getStatus(), stock);
    }

    @Override
    public int decrementStock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "购买数量须大于 0");
        }
        return productMapper.decrementStock(productId, quantity);
    }

    @Override
    public int restoreStock(Long productId, int quantity) {
        if (quantity <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "恢复数量须大于 0");
        }
        int rows = productMapper.restoreStock(productId, quantity);
        // 同步刷新 Redis 库存镜像，使后续下单预占看到正确库存（覆盖 ensureStock 的 setIfAbsent 局限）
        Product product = productMapper.selectById(productId);
        int stock = product == null || product.getStock() == null ? 0 : product.getStock();
        stockLockManager.setStock(productId, stock);
        return rows;
    }

    // ===== 跨模块契约：搜索 / 收藏 / 类目（M3 步骤3） =====

    @Override
    public PageVO<ProductApi.ProductSearchItem> searchProducts(SearchParam param) {
        if (param == null) {
            param = new SearchParam();
        }
        // 价格区间反向校验（设计 §3.2：价格区间反向 → A0001）
        if (param.getMinPrice() != null && param.getMaxPrice() != null
                && param.getMinPrice().compareTo(param.getMaxPrice()) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "价格下限不能高于上限");
        }
        int size = param.getSafeSize();
        long offset = param.getOffset();
        List<Product> rows = productMapper.selectBySearchParam(param, offset, size);
        long total = productMapper.countBySearchParam(param);
        List<ProductApi.ProductSearchItem> items = rows.stream()
                .map(this::toSearchItem)
                .collect(java.util.stream.Collectors.toList());
        return new PageVO<>(items, total, param.getPage() < 1 ? 1 : param.getPage(), size);
    }

    @Override
    public Set<Long> getFavoriteProductIds(Long userId) {
        if (userId == null) {
            return java.util.Collections.emptySet();
        }
        return new java.util.LinkedHashSet<>(productFavoriteService.listProductIds(userId));
    }

    @Override
    public Map<Long, String> getCategoryBriefs(Set<Long> categoryIds) {
        Map<Long, String> result = new java.util.LinkedHashMap<>();
        if (categoryIds == null || categoryIds.isEmpty()) {
            return result;
        }
        categoryMapper.selectByIds(categoryIds).forEach(c -> result.put(c.getId(), c.getName()));
        return result;
    }

    @Override
    public Map<Long, Long> getProductCategoryIds(Set<Long> productIds) {
        Map<Long, Long> result = new java.util.LinkedHashMap<>();
        if (productIds == null || productIds.isEmpty()) {
            return result;
        }
        productMapper.selectCategoryByIds(productIds)
                .forEach(p -> result.put(p.getId(), p.getCategoryId()));
        return result;
    }

    private ProductApi.ProductSearchItem toSearchItem(Product p) {
        int credit = p.getSellerCreditSnapshot() == null ? 0 : p.getSellerCreditSnapshot();
        int views = p.getViewCount() == null ? 0 : p.getViewCount();
        int favs = p.getFavCount() == null ? 0 : p.getFavCount();
        return new ProductApi.ProductSearchItem(p.getId(), p.getSellerId(), p.getCategoryId(),
                p.getTitle(), p.getDescription(), p.getPrice(), p.getOriginalPrice(),
                p.getCoverImage(), p.getConditionLevel(), credit, views, favs, p.getCreatedAt());
    }

    // ===== 私有辅助 =====

    private ProductQuery normalizeQuery(ProductQuery query) {
        ProductQuery q = query == null ? new ProductQuery() : query;
        if (q.getPage() == null || q.getPage() < 1) {
            q.setPage(1);
        }
        if (q.getSize() == null || q.getSize() < 1) {
            q.setSize(20);
        }
        if (q.getSize() > MAX_PAGE_SIZE) {
            q.setSize(MAX_PAGE_SIZE);
        }
        if (q.getSort() == null || q.getSort().trim().isEmpty()) {
            q.setSort("newest");
        }
        // 价格区间反向 → A0001
        if (q.getMinPrice() != null && q.getMaxPrice() != null
                && q.getMinPrice().compareTo(q.getMaxPrice()) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "价格区间反向");
        }
        return q;
    }

    private void validateCreateRequest(ProductCreateRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        String title = request.getTitle() == null ? null : request.getTitle().trim();
        if (title == null || title.isEmpty() || title.length() > MAX_TITLE) {
            throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "标题需为 1–100 字");
        }
        requireSecondLevelCategory(request.getCategoryId());
        if (!ConditionLevel.isValid(request.getConditionLevel())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "成色需为 1–5");
        }
        if (request.getPrice() == null || request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "价格须大于 0");
        }
        if (request.getOriginalPrice() != null
                && request.getOriginalPrice().compareTo(request.getPrice()) < 0) {
            throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "原价不能低于售价");
        }
        if (request.getDescription() != null && request.getDescription().length() > MAX_DESCRIPTION) {
            throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "详情不能超过 2000 字");
        }
        if (request.getStock() != null && request.getStock() < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "库存至少为 1");
        }
    }

    private void requireSecondLevelCategory(Long categoryId) {
        if (categoryId == null || !categoryService.isSecondLevel(categoryId)) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
    }

    private void requireOriginalPriceNotLower(Product product) {
        if (product.getOriginalPrice() != null && product.getPrice() != null
                && product.getOriginalPrice().compareTo(product.getPrice()) < 0) {
            throw new BizException(ErrorCode.PRODUCT_ILLEGAL, "原价不能低于售价");
        }
    }

    private Product requireProduct(Long id) {
        Product product = id == null ? null : productMapper.selectById(id);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    private ProductWithSeller requireProductWithSeller(Long id) {
        ProductWithSeller product = id == null ? null : productMapper.selectWithSellerById(id);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    /** 公开详情：仅已上架可见，其余返回 A2002 */
    private ProductWithSeller requireVisibleProduct(Long id) {
        ProductWithSeller product = requireProductWithSeller(id);
        if (!ProductStateMachine.isVisibleToBuyer(ProductStatus.fromCode(product.getStatus()))) {
            throw new BizException(ErrorCode.PRODUCT_FORBIDDEN);
        }
        return product;
    }

    private Product requireOwnedProduct(Long sellerId, Long id) {
        Product product = requireProduct(id);
        if (!Objects.equals(product.getSellerId(), sellerId)) {
            throw new BizException(ErrorCode.PRODUCT_FORBIDDEN);
        }
        return product;
    }

    private void rejectIfSoldOut(Product product) {
        if (ProductStatus.fromCode(product.getStatus()) == ProductStatus.SOLD_OUT) {
            throw new BizException(ErrorCode.PRODUCT_SOLD);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ProductListVO toListVO(ProductWithSeller product) {
        ProductListVO vo = new ProductListVO();
        vo.setId(product.getId());
        vo.setTitle(product.getTitle());
        vo.setCoverImage(product.getCoverImage());
        vo.setPrice(product.getPrice());
        vo.setConditionLevel(product.getConditionLevel());
        ConditionLevel level = ConditionLevel.fromCode(product.getConditionLevel());
        vo.setConditionText(level == null ? null : level.getText());
        vo.setStatus(product.getStatus());
        vo.setFavCount(product.getFavCount());
        vo.setViewCount(product.getViewCount());
        vo.setSeller(new SellerBriefVO(
                product.getSellerId(),
                product.getSellerNickname(),
                product.getSellerAvatar(),
                product.getSellerCreditScore()));
        return vo;
    }

    private ProductDetailVO toDetailVO(ProductWithSeller product, boolean withRelated) {
        ProductDetailVO vo = new ProductDetailVO();
        vo.setId(product.getId());
        vo.setTitle(product.getTitle());
        vo.setDescription(product.getDescription());
        vo.setPrice(product.getPrice());
        vo.setOriginalPrice(product.getOriginalPrice());
        vo.setStock(product.getStock());
        vo.setConditionLevel(product.getConditionLevel());
        ConditionLevel level = ConditionLevel.fromCode(product.getConditionLevel());
        vo.setConditionText(level == null ? null : level.getText());
        vo.setStatus(product.getStatus());
        vo.setViewCount(product.getViewCount());
        vo.setFavCount(product.getFavCount());
        vo.setImages(productImageService.listUrls(product.getId()));
        vo.setCategory(buildCategoryBrief(product.getCategoryId()));
        vo.setSeller(new SellerBriefVO(
                product.getSellerId(),
                product.getSellerNickname(),
                product.getSellerAvatar(),
                product.getSellerCreditScore()));
        vo.setRelated(withRelated ? related(product.getId()) : List.of());
        return vo;
    }

    /** 组装类目概要：二级名称 + 一级名称 */
    private CategoryBriefVO buildCategoryBrief(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category category = categoryService.selectById(categoryId);
        if (category == null) {
            return null;
        }
        String parentName = null;
        Long parentId = category.getParentId();
        if (parentId != null && parentId != 0L) {
            Category parent = categoryService.selectById(parentId);
            parentName = parent == null ? null : parent.getName();
        }
        return new CategoryBriefVO(category.getId(), category.getName(), parentName);
    }
}
