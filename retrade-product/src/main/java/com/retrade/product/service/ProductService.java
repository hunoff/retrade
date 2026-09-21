package com.retrade.product.service;

import com.retrade.common.api.ProductApi;
import com.retrade.common.api.dto.AuditResultVO;
import com.retrade.common.core.domain.PageVO;
import com.retrade.product.domain.Product;
import com.retrade.product.dto.ProductCreateRequest;
import com.retrade.product.dto.ProductDetailVO;
import com.retrade.product.dto.ProductListVO;
import com.retrade.product.dto.ProductQuery;
import com.retrade.product.dto.ProductUpdateRequest;
import com.retrade.product.dto.PublishResultVO;
import com.retrade.product.state.ProductEvent;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 商品业务接口（同时实现跨模块 {@link ProductApi} 契约，供交易域下单调用）。
 */
public interface ProductService extends ProductApi {

    // ===== 基础（步骤 5） =====

    Product selectById(Long id);

    /** 卖家自己的商品列表（按 id 倒序） */
    List<Product> listBySellerId(Long sellerId);

    /** 持久化并返回新商品主键 */
    Long create(Product product);

    /** 更新商品内容字段（不含 status） */
    int update(Product product);

    /**
     * 状态变更：经 {@code ProductStateMachine} 校验合法跃迁后落库。
     *
     * @throws com.retrade.common.core.exception.BizException 非法跃迁 → A0006
     */
    int changeStatus(Long id, ProductEvent event);

    // ===== 商品接口（步骤 6） =====

    /** 公开列表：仅 status=2，支持筛选与排序 */
    PageVO<ProductListVO> list(ProductQuery query);

    /** 卖家中心：本人全部商品（不限状态），支持 status 过滤与分页 */
    PageVO<ProductListVO> myProducts(Long memberId, ProductQuery query);

    /** 公开详情：仅 status=2，并累加浏览量 */
    ProductDetailVO detail(Long id);

    /** 卖家查看自己的商品详情（不受 status=2 限制，用于发布后预览/编辑前回显） */
    ProductDetailVO detailForOwner(Long sellerId, Long id);

    /** 发布商品；初始状态由 {@code retrade.product.auto-approve} 决定 */
    PublishResultVO publish(Long sellerId, ProductCreateRequest request);

    /** 编辑商品（仅本人，已售罄不可改） */
    ProductListVO updateProduct(Long sellerId, Long id, ProductUpdateRequest request);

    /**
     * 下架商品（仅本人，已售罄不可下架）。
     * 已上架走 OFF_SHELF(2→3)，待审核走 REJECT(1→3，视为卖家撤回）。
     */
    void offShelf(Long sellerId, Long id);

    /**
     * 重新上架（仅本人，仅当前为已下架(3) 允许）：经状态机 OFF_SHELF→APPROVE→ON_SALE(2)。
     * 已售罄/封禁为终态或需审核，不允许直接上架。
     */
    void relist(Long sellerId, Long id);

    /**
     * 追加商品图片（仅本人，已售罄不可改图）。
     *
     * @return 上传后的完整图片列表（原有 + 新增）
     */
    List<String> uploadImages(Long sellerId, Long id, List<MultipartFile> files);

    /** 相关推荐：同卖家或同类目的在售商品 */
    List<ProductListVO> related(Long id);

    // ===== 管理员接口（步骤 7） =====

    /**
     * 管理员审核/封禁商品：经状态机校验合法跃迁后变更状态，并写 {@code product_audit_log}（BR6 留痕）。
     *
     * <p>action 映射：approve→APPROVE / reject→REJECT / ban→BAN / off_shelf→OFF_SHELF；
     * ban 必须带 reason。非法跃迁由状态机抛 A0006。</p>
     *
     * @param adminId 操作者（M1 暂为 C2C 登录态 memberId，M4 改接 RuoYi sys_user 管理员）
     * @return 审核后视图（含新状态）
     */
    AuditResultVO audit(Long adminId, Long productId, String action, String reason);
}
