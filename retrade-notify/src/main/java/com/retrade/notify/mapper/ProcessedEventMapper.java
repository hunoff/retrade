package com.retrade.notify.mapper;

import com.retrade.notify.domain.ProcessedEvent;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 事件消费幂等表数据层。
 *
 * <p>{@link #markIfAbsent} 用 {@code INSERT IGNORE} + 唯一键 {@code uk_event_key} 实现
 * 「首次领取返回 1，重复返回 0」，并发安全且无需先查后插。</p>
 */
@Mapper
public interface ProcessedEventMapper {

    @Insert("INSERT IGNORE INTO processed_event (event_key) VALUES (#{eventKey})")
    int markIfAbsent(@Param("eventKey") String eventKey);
}
