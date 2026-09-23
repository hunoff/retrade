package com.retrade.common.mapper;

import com.retrade.common.event.OutboxEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * 事务发件箱数据层（retrade-common，基于 JdbcTemplate 复用应用 DataSource）。
 *
 * <p>刻意不使用 MyBatis 注解（retrade-common 不引入 mybatis 依赖）；用 JdbcTemplate 写入，
 * 使发件箱行与调用方业务数据处于「同一数据库事务」，是可靠消息最终一致性的关键。</p>
 */
@Repository
public class OutboxEventMapper {

    private final JdbcTemplate jdbcTemplate;

    public OutboxEventMapper(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(OutboxEvent event) {
        jdbcTemplate.update(
                "INSERT INTO outbox_event (aggregate_type, aggregate_id, event_type, payload_json, status, created_at) "
                        + "VALUES (?, ?, ?, ?, 0, NOW(3))",
                event.getAggregateType(), event.getAggregateId(), event.getEventType(), event.getPayloadJson());
    }

    /** 取待投递事件（最多 limit 条），由中继按提交顺序投递 */
    public List<OutboxEvent> selectNew(int limit) {
        return jdbcTemplate.query(
                "SELECT id, event_type, payload_json FROM outbox_event WHERE status = 0 ORDER BY id ASC LIMIT ?",
                (rs, i) -> {
                    OutboxEvent e = new OutboxEvent();
                    e.setId(rs.getLong("id"));
                    e.setEventType(rs.getString("event_type"));
                    e.setPayloadJson(rs.getString("payload_json"));
                    return e;
                }, limit);
    }

    /** 标记已投递 */
    public void markSent(Long id) {
        jdbcTemplate.update("UPDATE outbox_event SET status = 1, sent_at = NOW(3) WHERE id = ?", id);
    }
}
