package com.retrade.payment.mapper;

import com.retrade.payment.domain.WalletTransactions;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * 虚拟账户资金流水（账本）数据层（MyBatis 注解方式）。
 *
 * <p>仅追加写入（append-only），满足 BR1 打款/退款的资金留痕与可追溯。</p>
 */
@Mapper
public interface WalletTransactionsMapper {

    @Insert("INSERT INTO wallet_transactions (user_id, order_id, direction, amount, balance_after, ref_no, ref_type, remark, deleted, created_at, updated_at) "
            + "VALUES (#{userId}, #{orderId}, #{direction}, #{amount}, #{balanceAfter}, #{refNo}, #{refType}, #{remark}, COALESCE(#{deleted}, 0), COALESCE(#{createdAt}, CURRENT_TIMESTAMP(3)), COALESCE(#{updatedAt}, CURRENT_TIMESTAMP(3)))")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WalletTransactions tx);
}
