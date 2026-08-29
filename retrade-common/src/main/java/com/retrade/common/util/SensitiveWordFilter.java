package com.retrade.common.util;

import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统一敏感词过滤器（咨询 / 私信共用，置于 retrade-common）。
 *
 * <p>默认内置一组典型违规/广告词（演示用途），并支持通过配置 {@code retrade.sensitive.words}
 * 以英文逗号追加覆盖。命中即抛出 {@link BizException#SENSITIVE_WORD}（映射 A0008）。</p>
 */
@Component
public class SensitiveWordFilter {

    /** 默认敏感词（商业违规/广告类，演示用；真实场景应接词库服务） */
    private static final String[] DEFAULT_WORDS = {
            "刷单", "代开发票", "办证", "套利", "洗钱", "博彩", "色情", "赌博"
    };

    private final Set<String> words = new LinkedHashSet<>();

    @Value("${retrade.sensitive.words:}")
    private String extraWords;

    @PostConstruct
    public void init() {
        for (String w : DEFAULT_WORDS) {
            words.add(w);
        }
        if (extraWords != null && !extraWords.isBlank()) {
            for (String w : extraWords.split(",")) {
                String t = w.trim();
                if (!t.isEmpty()) {
                    words.add(t);
                }
            }
        }
    }

    /** 文本是否包含任一敏感词 */
    public boolean contains(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (String w : words) {
            if (text.contains(w)) {
                return true;
            }
        }
        return false;
    }

    /** 校验文本，命中敏感词抛出 {@link BizException#SENSITIVE_WORD} */
    public void assertClean(String text) {
        if (contains(text)) {
            throw new BizException(ErrorCode.SENSITIVE_WORD, "内容包含敏感词");
        }
    }

    /** 当前生效的敏感词集合（调试/管理用） */
    public Set<String> words() {
        return words.stream().collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
