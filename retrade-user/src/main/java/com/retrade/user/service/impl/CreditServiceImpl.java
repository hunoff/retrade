package com.retrade.user.service.impl;

import com.retrade.common.api.CreditApi;
import com.retrade.common.api.dto.CreditLogVO;
import com.retrade.common.core.enums.ErrorCode;
import com.retrade.common.core.exception.BizException;
import com.retrade.user.domain.Member;
import com.retrade.user.domain.UserCreditLog;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.mapper.UserCreditLogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 信用分业务实现（M4 步骤2，BR5）。
 *
 * <p>评价、仲裁、违规等场景通过 {@link #changeCredit} 调整 {@code member.credit_score}（下限 0，不扣成负数），
 * 并追加一条 {@code user_credit_log} 流水。整段在同一事务内，余额变更与流水要么都成要么都回滚。</p>
 */
@Service
public class CreditServiceImpl implements CreditApi {

    private final MemberMapper memberMapper;
    private final UserCreditLogMapper creditLogMapper;

    public CreditServiceImpl(MemberMapper memberMapper, UserCreditLogMapper creditLogMapper) {
        this.memberMapper = memberMapper;
        this.creditLogMapper = creditLogMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeCredit(Long memberId, int delta, String reason, String refType, Long refId) {
        if (memberId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "memberId 必填");
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        int current = member.getCreditScore() == null ? 0 : member.getCreditScore();
        // 信用分下限 0，不扣成负数
        int newBalance = Math.max(0, current + delta);
        memberMapper.updateCreditScore(memberId, newBalance);

        LocalDateTime now = LocalDateTime.now();
        UserCreditLog log = new UserCreditLog();
        log.setUserId(memberId);
        log.setChange(delta);
        log.setBalance(newBalance);
        log.setReason(reason == null ? "" : reason);
        log.setRefType(refType);
        log.setRefId(refId);
        log.setDeleted(0);
        log.setCreatedAt(now);
        log.setUpdatedAt(now);
        creditLogMapper.insert(log);
    }

    @Override
    public CreditLogVO getCreditLog(Long id) {
        UserCreditLog log = creditLogMapper.selectById(id);
        if (log == null) {
            return null;
        }
        return toVO(log);
    }

    @Override
    public List<CreditLogVO> listCreditLogsByMember(Long memberId, int page, int size) {
        if (page < 1) {
            page = 1;
        }
        if (size < 1) {
            size = 20;
        }
        if (size > 100) {
            size = 100;
        }
        List<UserCreditLog> logs = creditLogMapper.selectByUserId(memberId, (page - 1) * size, size);
        return logs.stream().map(this::toVO).toList();
    }

    private CreditLogVO toVO(UserCreditLog log) {
        return new CreditLogVO(log.getId(), log.getUserId(), log.getChange(), log.getBalance(),
                log.getReason(), log.getRefType(), log.getRefId(), log.getCreatedAt());
    }
}
