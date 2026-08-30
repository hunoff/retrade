package com.retrade.common.api;

import com.retrade.common.api.dto.ReviewVO;

import java.util.List;

/**
 * 评价域对外能力（跨模块调用契约，置于 retrade-common）。
 *
 * <p>实现由 {@code retrade-trade} 提供（M4 步骤2 落地）。通知模块通过本接口在评价后读取评分，
 * 不影响评价写入本身。</p>
 */
public interface ReviewApi {

    /**
     * 提交评价。订单须已完成且未重复评价（uk_order 唯一）。
     *
     * @return 新评价视图
     */
    ReviewVO createReview(Long reviewerId, Long orderId, int rating, String content, List<String> images);

    /**
     * 取单条评价。
     */
    ReviewVO getReview(Long id);

    /**
     * 某会员收到的全部评价（被评价人视角）。
     */
    List<ReviewVO> listByUser(Long userId);

    /**
     * 某商品下的全部评价。
     */
    List<ReviewVO> listByProduct(Long productId);
}
