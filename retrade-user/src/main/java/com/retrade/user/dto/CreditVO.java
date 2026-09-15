package com.retrade.user.dto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.util.List;

/**
 * 信用分视图（GET /api/v1/users/credit）。
 */
@Schema(description = "信用分视图（GET /api/v1/users/credit）")
public class CreditVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前信用分（初始 100） */
    @Schema(description = "当前信用分（初始 100）")
    private Integer creditScore;
    /** 信用分流水；M1 阶段固定为空列表，P1 流水化 */
    @Schema(description = "信用分流水；M1 阶段固定为空列表，P1 流水化")
    private List<CreditLogVO> logs;

    public CreditVO() {
    }

    public CreditVO(Integer creditScore, List<CreditLogVO> logs) {
        this.creditScore = creditScore;
        this.logs = logs;
    }

    public Integer getCreditScore() {
        return creditScore;
    }

    public void setCreditScore(Integer creditScore) {
        this.creditScore = creditScore;
    }

    public List<CreditLogVO> getLogs() {
        return logs;
    }

    public void setLogs(List<CreditLogVO> logs) {
        this.logs = logs;
    }
}
