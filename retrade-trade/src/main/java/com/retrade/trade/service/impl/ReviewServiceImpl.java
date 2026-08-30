package com.retrade.trade.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retrade.common.api.ReviewApi;
import com.retrade.common.api.UserApi;
import com.retrade.common.api.CreditApi;
import com.retrade.common.api.dto.ReviewVO;
import com.retrade.common.api.dto.SellerBrief;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.event.ReviewCreatedEvent;
import com.retrade.common.event.RetradeEventPublisher;
import com.retrade.common.order.OrderStatus;
import com.retrade.common.util.SensitiveWordFilter;
import com.retrade.trade.domain.Order;
import com.retrade.trade.domain.Review;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.ReviewMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 评价业务实现（M4 步骤2，BR5）。
 *
 * <p>主链路：订单归属校验（须本人买家）→ 订单须 {@code COMPLETED}（否则 A3003）→ 一订单一评价（uk_order，重复抛 CONFLICT）→
 * 写 {@code review} → 按评分调 {@link CreditApi#changeCredit} 调整卖家信用分（≥4 加5 / ≤2 扣5 / 3 星不动）→
 * 发布 {@link ReviewCreatedEvent} 供通知模块消费。整段在同一事务内，信用分落库与评价要么都成要么都回滚。</p>
 */
@Service
public class ReviewServiceImpl implements ReviewApi {

    /** 评价图片最多 9 张（与商品图一致） */
    private static final int MAX_IMAGES = 9;

    private final OrderMapper orderMapper;
    private final ReviewMapper reviewMapper;
    private final CreditApi creditApi;
    private final UserApi userApi;
    private final RetradeEventPublisher eventPublisher;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final ObjectMapper objectMapper;

    public ReviewServiceImpl(OrderMapper orderMapper, ReviewMapper reviewMapper, CreditApi creditApi,
                             UserApi userApi, RetradeEventPublisher eventPublisher,
                             SensitiveWordFilter sensitiveWordFilter, ObjectMapper objectMapper) {
        this.orderMapper = orderMapper;
        this.reviewMapper = reviewMapper;
        this.creditApi = creditApi;
        this.userApi = userApi;
        this.eventPublisher = eventPublisher;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewVO createReview(Long reviewerId, Long orderId, int rating, String content, List<String> images) {
        if (orderId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "orderId 必填");
        }
        if (rating < 1 || rating > 5) {
            throw new BizException(ErrorCode.PARAM_INVALID, "评分须为 1-5 星");
        }
        if (content != null && content.length() > 500) {
            throw new BizException(ErrorCode.PARAM_INVALID, "评价内容不能超过500字");
        }
        if (images != null && images.size() > MAX_IMAGES) {
            throw new BizException(ErrorCode.PARAM_INVALID, "评价图片最多" + MAX_IMAGES + "张");
        }
        if (content != null && !content.isBlank()) {
            sensitiveWordFilter.assertClean(content);
        }

        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        // 仅买家本人可评价
        if (!Objects.equals(order.getBuyerId(), reviewerId)) {
            throw new BizException(ErrorCode.ORDER_NOT_OWNER, "仅买家本人可评价订单");
        }
        // BR5：仅已完成订单可评价
        if (order.getStatus() == null || order.getStatus() != OrderStatus.COMPLETED.ordinal()) {
            throw new BizException(ErrorCode.ORDER_STATE_ILLEGAL, "仅已完成订单可评价");
        }
        // 一订单一评价
        if (reviewMapper.selectByOrderId(orderId) != null) {
            throw new BizException(ErrorCode.CONFLICT, "该订单已评价");
        }

        LocalDateTime now = LocalDateTime.now();
        Review review = new Review();
        review.setOrderId(orderId);
        review.setProductId(order.getProductId());
        review.setReviewerId(reviewerId);
        review.setRevieweeId(order.getSellerId());
        review.setRating(rating);
        review.setContent(content == null || content.isBlank() ? null : content.trim());
        review.setTags(null);
        review.setImages(images == null || images.isEmpty() ? null : toJson(images));
        review.setDeleted(0);
        review.setCreatedAt(now);
        review.setUpdatedAt(now);
        reviewMapper.insert(review);

        // BR5：按评分调整卖家信用分
        int delta = rating >= 4 ? 5 : (rating <= 2 ? -5 : 0);
        if (delta != 0) {
            creditApi.changeCredit(order.getSellerId(), delta, "订单评价 " + rating + " 星", "review", review.getId());
        }

        // 发布评价事件（通知模块监听，步骤3 落地）
        eventPublisher.publish(new ReviewCreatedEvent(this, review.getId(), orderId,
                order.getProductId(), reviewerId, order.getSellerId(), rating));

        return toVOs(List.of(review)).get(0);
    }

    @Override
    public ReviewVO getReview(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            return null;
        }
        return toVOs(List.of(review)).get(0);
    }

    @Override
    public List<ReviewVO> listByUser(Long userId) {
        return toVOs(reviewMapper.selectByRevieweeId(userId));
    }

    @Override
    public List<ReviewVO> listByProduct(Long productId) {
        return toVOs(reviewMapper.selectByProductId(productId));
    }

    // ===== 私有辅助 =====

    /** 批量组装 VO，并一次性补全评价人昵称（避免 N+1 跨模块调用） */
    private List<ReviewVO> toVOs(List<Review> reviews) {
        if (reviews == null || reviews.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> reviewerIds = reviews.stream().map(Review::getReviewerId).collect(Collectors.toSet());
        Map<Long, SellerBrief> briefs;
        try {
            briefs = userApi.getSellerBriefs(reviewerIds);
        } catch (Exception e) {
            briefs = Collections.emptyMap();
        }
        final Map<Long, SellerBrief> finalBriefs = briefs;
        return reviews.stream().map(r -> {
            ReviewVO vo = new ReviewVO();
            vo.setId(r.getId());
            vo.setOrderId(r.getOrderId());
            vo.setProductId(r.getProductId());
            vo.setReviewerId(r.getReviewerId());
            vo.setTargetId(r.getRevieweeId());
            vo.setRating(r.getRating());
            vo.setContent(r.getContent());
            vo.setImages(parseImages(r.getImages()));
            vo.setCreatedAt(r.getCreatedAt());
            SellerBrief b = finalBriefs.get(r.getReviewerId());
            if (b != null) {
                vo.setReviewerName(b.getNickname());
            }
            return vo;
        }).toList();
    }

    private String toJson(List<String> images) {
        try {
            return objectMapper.writeValueAsString(images);
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "评价图片序列化失败");
        }
    }

    private List<String> parseImages(String images) {
        if (images == null || images.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(images, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
