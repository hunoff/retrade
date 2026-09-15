package com.retrade.trade.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 提交评价请求体（POST /api/v1/orders/{orderId}/reviews）。
 *
 * <p>评分 {@code rating} 必填（1–5）；{@code content}/{@code images} 可选。</p>
 */
@Schema(description = "提交评价请求体（POST /api/v1/orders/{orderId}/reviews）")
public class CreateReviewRequest {

    /** 1-5 星 */
    @Schema(description = "1-5 星")
    private int rating;
    /** 评价内容（≤500 字） */
    @Schema(description = "评价内容（≤500 字）")
    private String content;
    /** 评价图片 URL（最多 9 张） */
    @Schema(description = "评价图片 URL（最多 9 张）")
    private List<String> images;

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }
}
