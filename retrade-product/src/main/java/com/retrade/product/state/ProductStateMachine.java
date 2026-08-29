package com.retrade.product.state;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;

import java.util.EnumMap;
import java.util.Map;

/**
 * 商品状态机引擎（BR4 / 数据库设计 §5.1）。
 *
 * <p>集中维护合法状态跃迁表；任何模块变更商品状态都必须经 {@link #transition(ProductStatus, ProductEvent)}
 * 校验，非法跃迁抛 {@link BizException}（{@code A0006 业务规则拒绝}），避免散落的 if/else 导致状态错乱。</p>
 *
 * <p>合法跃迁表（源：数据库设计 §5.1）：
 * <pre>
 * 草稿(0)   → 待审核(1)                  [SUBMIT 卖家提交]
 * 待审核(1) → 已上架(2)                  [APPROVE 审核通过]
 * 待审核(1) → 已下架(3)                  [REJECT 审核驳回]
 * 待审核(1) → 违规封禁(5)                [BAN 管理员，BR6 留痕]
 * 已上架(2) → 已下架(3)                  [OFF_SHELF 卖家主动/管理员]
 * 已上架(2) → 已售罄(4)                  [SOLD_OUT 成交后库存归零]
 * 已上架(2) → 违规封禁(5)                [BAN 管理员，BR6 留痕]
 * 已下架(3) → 已上架(2)                  [APPROVE 重新上架]
 * 违规封禁(5) → 待审核(1)                [RESUBMIT 卖家修改后重新提交]
 * 已售罄(4) = 终态
 * </pre>
 *
 * <p><b>封禁商品如何重新上架</b>：封禁(5) <b>不可直接</b>跳回已上架(2)，必须先由卖家修改后
 * {@link ProductEvent#RESUBMIT} 回到待审核(1)，再经 {@link ProductEvent#APPROVE} 才能上架 —— 即
 * {@code 5 → 1 → 2} 两步。这样复审动作本身也会落 {@code product_audit_log}，满足 BR6 全程可审计。
 * （早期文档里「5 → 2 复审通过」是这两步的简写，已同步修订为两步。）</p>
 *
 * <p>与已下架(3) 的区别：下架多为卖家主动或运营处置，可 {@link ProductEvent#APPROVE} 一步直接重新上架；
 * 封禁属于违规处置，必须重新走审核。</p>
 */
public final class ProductStateMachine {

    private static final Map<ProductStatus, Map<ProductEvent, ProductStatus>> TRANSITIONS =
            new EnumMap<>(ProductStatus.class);

    static {
        TRANSITIONS.put(ProductStatus.DRAFT, Map.of(
                ProductEvent.SUBMIT, ProductStatus.PENDING
        ));
        TRANSITIONS.put(ProductStatus.PENDING, Map.of(
                ProductEvent.APPROVE, ProductStatus.ON_SALE,
                ProductEvent.REJECT, ProductStatus.OFF_SHELF,
                ProductEvent.BAN, ProductStatus.BANNED
        ));
        TRANSITIONS.put(ProductStatus.ON_SALE, Map.of(
                ProductEvent.OFF_SHELF, ProductStatus.OFF_SHELF,
                ProductEvent.SOLD_OUT, ProductStatus.SOLD_OUT,
                ProductEvent.BAN, ProductStatus.BANNED
        ));
        TRANSITIONS.put(ProductStatus.OFF_SHELF, Map.of(
                ProductEvent.APPROVE, ProductStatus.ON_SALE
        ));
        // 封禁不可直接上架：须先修改后重新提交审核（5 → 1），再由审核通过上架（1 → 2）
        TRANSITIONS.put(ProductStatus.BANNED, Map.of(
                ProductEvent.RESUBMIT, ProductStatus.PENDING
        ));
        // 已售罄为终态（BR4：已售商品不可删除）
        TRANSITIONS.put(ProductStatus.SOLD_OUT, Map.of());
    }

    private ProductStateMachine() {
    }

    /**
     * 计算跃迁后的目标状态；非法跃迁抛 {@code A0006 业务规则拒绝}。
     */
    public static ProductStatus transition(ProductStatus current, ProductEvent event) {
        if (current == null || event == null) {
            throw new BizException(ErrorCode.BIZ_REJECTED, "商品状态或事件不能为空");
        }
        Map<ProductEvent, ProductStatus> row = TRANSITIONS.get(current);
        if (row == null || !row.containsKey(event)) {
            throw new BizException(ErrorCode.BIZ_REJECTED,
                    "非法商品状态跃迁: " + current.getDesc() + " --" + event.getDesc() + "--> ?");
        }
        return row.get(event);
    }

    /**
     * 是否允许该跃迁（不抛异常，供前置校验使用）。
     */
    public static boolean canTransition(ProductStatus current, ProductEvent event) {
        if (current == null || event == null) {
            return false;
        }
        Map<ProductEvent, ProductStatus> row = TRANSITIONS.get(current);
        return row != null && row.containsKey(event);
    }

    /** 买家可见（列表/详情只暴露已上架商品，BR4） */
    public static boolean isVisibleToBuyer(ProductStatus status) {
        return status == ProductStatus.ON_SALE;
    }
}
