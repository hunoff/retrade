package com.retrade.message.service;

import com.retrade.common.api.ProductApi;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.common.util.SensitiveWordFilter;
import com.retrade.message.domain.ProductInquiry;
import com.retrade.message.dto.InquiryVO;
import com.retrade.message.mapper.ProductInquiryMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品异步咨询业务（P0 最小可用）。
 *
 * <p>发布：登录用户提问 → 敏感词过滤 → 校验商品存在（A2001）→ 持久化 → 返回该商品咨询列表（公开可溯）。</p>
 */
@Service
public class ProductInquiryService {

    private final ProductInquiryMapper inquiryMapper;
    private final ProductApi productApi;
    private final SensitiveWordFilter sensitiveWordFilter;

    public ProductInquiryService(ProductInquiryMapper inquiryMapper, ProductApi productApi,
                                 SensitiveWordFilter sensitiveWordFilter) {
        this.inquiryMapper = inquiryMapper;
        this.productApi = productApi;
        this.sensitiveWordFilter = sensitiveWordFilter;
    }

    /** 商品咨询列表（公开可溯，无需登录） */
    public List<InquiryVO> listByProduct(Long productId) {
        return inquiryMapper.selectByProductId(productId).stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    /** 发布咨询（登录）：敏感词过滤 → 商品存在校验 → 持久化 → 返回最新列表 */
    public List<InquiryVO> post(Long productId, Long userId, String content, Long parentId) {
        if (content == null || content.trim().isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "咨询内容不能为空");
        }
        if (content.length() > 500) {
            throw new BizException(ErrorCode.PARAM_INVALID, "咨询内容不能超过 500 字");
        }
        sensitiveWordFilter.assertClean(content);
        // 商品不存在 → A2001（ProductApi.getSummary 不存在返回 null）
        if (productApi.getSummary(productId) == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND, "商品不存在");
        }
        ProductInquiry inquiry = new ProductInquiry();
        inquiry.setProductId(productId);
        inquiry.setUserId(userId);
        inquiry.setParentId(parentId);
        inquiry.setContent(content.trim());
        inquiry.setDeleted(0);
        inquiryMapper.insert(inquiry);
        return listByProduct(productId);
    }

    private InquiryVO toVO(ProductInquiry i) {
        return new InquiryVO(i.getId(), i.getProductId(), i.getUserId(), i.getParentId(),
                i.getContent(), i.getCreatedAt());
    }
}
