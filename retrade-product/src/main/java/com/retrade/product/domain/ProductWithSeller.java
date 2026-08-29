package com.retrade.product.domain;

/**
 * 商品 + 卖家概要（列表/详情读模型）。
 *
 * <p>由 {@code ProductMapper} 的 JOIN 查询填充：
 * {@code SELECT p.*, m.nickname AS seller_nickname, m.avatar AS seller_avatar,
 * m.credit_score AS seller_credit_score FROM product p LEFT JOIN member m ON m.id = p.seller_id}。
 * 依赖全局驼峰映射把 {@code seller_nickname} 映射到 {@link #sellerNickname}。</p>
 *
 * <p>为什么用 JOIN 而不是调 retrade-user 的接口：
 * 列表页要分页 + 每条都带卖家信息，JOIN 一次取回即可，避免 N+1 与跨模块代码依赖。
 * 同一库内的读模型组装属于模块化单体的常规做法，将来拆微服务时再改为接口调用。</p>
 */
public class ProductWithSeller extends Product {

    private static final long serialVersionUID = 1L;

    private String sellerNickname;
    private String sellerAvatar;
    private Integer sellerCreditScore;

    public String getSellerNickname() {
        return sellerNickname;
    }

    public void setSellerNickname(String sellerNickname) {
        this.sellerNickname = sellerNickname;
    }

    public String getSellerAvatar() {
        return sellerAvatar;
    }

    public void setSellerAvatar(String sellerAvatar) {
        this.sellerAvatar = sellerAvatar;
    }

    public Integer getSellerCreditScore() {
        return sellerCreditScore;
    }

    public void setSellerCreditScore(Integer sellerCreditScore) {
        this.sellerCreditScore = sellerCreditScore;
    }
}
