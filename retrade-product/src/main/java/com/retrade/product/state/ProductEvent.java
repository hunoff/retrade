package com.retrade.product.state;

/**
 * 商品状态跃迁事件（触发 {@link ProductStateMachine} 的迁移）。
 *
 * <p>与管理员审核动作 {@code product_audit_log.action}
 * （approve / reject / ban / off_shelf）的对应关系：
 * <ul>
 *   <li>approve → {@link #APPROVE}</li>
 *   <li>reject → {@link #REJECT}</li>
 *   <li>ban → {@link #BAN}</li>
 *   <li>off_shelf → {@link #OFF_SHELF}</li>
 * </ul>
 */
public enum ProductEvent {

    /** 提交审核：草稿 → 待审核 */
    SUBMIT("提交审核"),
    /** 审核通过：待审核|已下架 → 已上架 */
    APPROVE("审核通过"),
    /** 审核驳回：待审核 → 已下架 */
    REJECT("审核驳回"),
    /**
     * 修改后重新提交：违规封禁 → 待审核。
     *
     * <p>封禁商品不可直接上架，须先回到待审核再走一次审核（数据库设计 §5.1）。</p>
     */
    RESUBMIT("修改后重新提交"),
    /** 下架：已上架 → 已下架（卖家主动 / 管理员） */
    OFF_SHELF("下架"),
    /** 售罄：已上架 → 已售罄（成交后库存归零） */
    SOLD_OUT("售罄"),
    /** 违规封禁：待审核|已上架 → 违规封禁（BR6 留痕） */
    BAN("违规封禁");

    private final String desc;

    ProductEvent(String desc) {
        this.desc = desc;
    }

    public String getDesc() {
        return desc;
    }
}
