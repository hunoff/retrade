package com.ruoyi.test;

import com.retrade.admin.service.AdminService;
import com.retrade.common.api.CreditApi;
import com.retrade.common.api.OrderApi;
import com.retrade.common.api.PaymentApi;
import com.retrade.common.api.ReviewApi;
import com.retrade.common.storage.FileStorageService;
import com.retrade.notify.service.NotificationRealtimeService;
import com.retrade.payment.domain.AfterSale;
import com.retrade.payment.domain.Payment;
import com.retrade.payment.mapper.AfterSaleMapper;
import com.retrade.payment.mapper.PaymentMapper;
import com.retrade.product.domain.Product;
import com.retrade.product.domain.ProductAuditLog;
import com.retrade.product.mapper.ProductAuditLogMapper;
import com.retrade.product.mapper.ProductMapper;
import com.retrade.product.service.ProductService;
import com.retrade.product.state.ProductStatus;
import com.retrade.trade.domain.Order;
import com.retrade.trade.dto.ApplyRefundResultVO;
import com.retrade.trade.dto.ConfirmReceiveResultVO;
import com.retrade.trade.dto.CreateOrderResultVO;
import com.retrade.trade.mapper.OrderMapper;
import com.retrade.trade.mapper.ReviewMapper;
import com.retrade.trade.service.OrderService;
import com.retrade.user.domain.Member;
import com.retrade.user.domain.UserAddress;
import com.retrade.user.mapper.MemberMapper;
import com.retrade.user.mapper.UserAddressMapper;
import com.retrade.user.mapper.UserCreditLogMapper;
import com.retrade.user.service.MemberService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 主链路集成测试基类（M5 步骤2）。
 *
 * <p>启动完整 {@code ruoyi-admin} 应用上下文（扫描 com.ruoyi + com.retrade），
 * 用真实 MySQL(retrade_test) + 真实 Redis(db 15) 跑跨模块端到端流程，
 * 断言各 BR 的资金/状态/留痕。</p>
 *
 * <p>关键约定：
 * <ul>
 *   <li>每个测试方法运行在 Spring 事务中，结束自动回滚，测试之间互不污染；</li>
 *   <li>Redis 不在事务内，故 {@link #tearDown()} 中 {@code flushDb} 仅清空 db 15；</li>
 *   <li>{@code FileStorageService} / {@code NotificationRealtimeService} 被 mock，
 *       彻底排除 MinIO / WebSocket 对测试的影响（本步骤覆盖的业务流不依赖它们）；</li>
 *   <li>管理员能力(@RequireAdmin 切面)从 {@code RequestContextHolder} 取 memberId，
 *       测试用 {@link #asAdmin(Long, Runnable)} 临时绑定，无需走 HTTP/JWT。</li>
 * </ul>
 */
@SpringBootTest
@ActiveProfiles({"druid", "test"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional
public abstract class IntegrationTestSupport {

    /**
     * 本应用主类 {@code exclude = DataSourceAutoConfiguration.class}（RuoYi 多数据源惯例），
     * 导致 Spring Boot 的 FlywayAutoConfiguration 在本上下文不会自动触发，
     * 测试库 retrade_test 始终缺业务表。故在此用 Flyway API 显式迁移测试库。
     * 幂等：用静态标记保证 6 个测试类共享的 JVM 内只跑一次（即使重复跑也安全）。
     */
    private static final AtomicBoolean SCHEMA_MIGRATED = new AtomicBoolean(false);

    @BeforeAll
    void migrateTestSchema() {
        if (SCHEMA_MIGRATED.compareAndSet(false, true)) {
            Flyway flyway = Flyway.configure()
                    .dataSource("jdbc:mysql://localhost:3306/retrade_test?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true",
                            "root", "123456")
                    .locations("classpath:db/migration")
                    .baselineOnMigrate(true)
                    .baselineVersion("0")
                    .validateOnMigrate(false)
                    .table("flyway_schema_history")
                    .load();
            flyway.migrate();
        }
    }

    @Autowired protected OrderService orderService;
    @Autowired protected OrderApi orderApi;
    @Autowired protected PaymentApi paymentApi;
    @Autowired protected ProductService productService;
    @Autowired protected ReviewApi reviewApi;
    @Autowired protected CreditApi creditApi;
    @Autowired protected AdminService adminService;
    @Autowired protected MemberService memberService;

    @Autowired protected MemberMapper memberMapper;
    @Autowired protected UserAddressMapper userAddressMapper;
    @Autowired protected ProductMapper productMapper;
    @Autowired protected ProductAuditLogMapper productAuditLogMapper;
    @Autowired protected OrderMapper orderMapper;
    @Autowired protected PaymentMapper paymentMapper;
    @Autowired protected AfterSaleMapper afterSaleMapper;
    @Autowired protected ReviewMapper reviewMapper;
    @Autowired protected UserCreditLogMapper userCreditLogMapper;
    @Autowired protected JdbcTemplate jdbcTemplate;
    @Autowired protected StringRedisTemplate stringRedisTemplate;

    /** mock 掉对象存储，避免测试依赖 MinIO */
    @MockitoBean protected FileStorageService fileStorageService;
    /** mock 掉 WS 实时推送，避免测试依赖 WebSocket broker */
    @MockitoBean protected NotificationRealtimeService notificationRealtimeService;

    // ===================== 夹具 helper =====================

    /** 创建一个会员（默认信用分 100）。role: 0 普通 / 1 认证商家 / 2 平台管理员 */
    protected Long newMember(String username, int role) {
        Member m = new Member();
        m.setUsername(username);
        m.setPassword("test-not-used"); // 测试不登录，无需真实密文
        m.setNickname(username);
        m.setRole(role);
        m.setStatus(1);
        m.setCreditScore(100);
        m.setDeleted(0);
        return memberService.create(m);
    }

    /** 给会员建一条收货地址，返回地址 id */
    protected Long newAddress(Long userId) {
        UserAddress a = new UserAddress();
        a.setUserId(userId);
        a.setReceiver("收件人");
        a.setPhone("13800000000");
        a.setProvince("广东省");
        a.setCity("深圳市");
        a.setDistrict("南山区");
        a.setDetail("科技园 1 号");
        a.setIsDefault(0);
        a.setDeleted(0);
        userAddressMapper.insert(a);
        return a.getId();
    }

    /** 直接插入一个已上架(ON_SALE)商品，返回商品 id */
    protected Long newOnSaleProduct(Long sellerId, int stock) {
        return insertProduct(sellerId, ProductStatus.ON_SALE.getCode(), stock);
    }

    /** 直接插入一个待审核(PENDING)商品，返回商品 id（用于 BR6 审核流） */
    protected Long newPendingProduct(Long sellerId) {
        return insertProduct(sellerId, ProductStatus.PENDING.getCode(), 1);
    }

    private Long insertProduct(Long sellerId, int status, int stock) {
        Product p = new Product();
        p.setSellerId(sellerId);
        p.setCategoryId(1L); // 测试库无类目约束（无 FK），任意值即可
        p.setTitle("测试商品-" + System.nanoTime());
        p.setConditionLevel(3);
        p.setPrice(new BigDecimal("10.00"));
        p.setStock(stock);
        p.setStatus(status);
        p.setDeleted(0);
        productMapper.insert(p);
        return p.getId();
    }

    /** 插入一个订单（不走下单链路，便于在指定状态构造夹具），返回订单 id */
    protected Long newOrder(Long buyerId, Long sellerId, Long productId, BigDecimal amount, int status) {
        Order o = new Order();
        o.setOrderNo("RT" + System.nanoTime());
        o.setBuyerId(buyerId);
        o.setSellerId(sellerId);
        o.setProductId(productId);
        o.setQuantity(1);
        o.setAmount(amount);
        o.setStatus(status);
        o.setAddressSnapshot("{}");
        o.setDeleted(0);
        orderMapper.insert(o);
        return o.getId();
    }

    /** 插入一个已支付(status=2)支付单，返回支付单 id */
    protected Long newPayment(Long orderId, String orderNo, Long userId, BigDecimal amount) {
        Payment p = new Payment();
        p.setPaymentNo("PN" + System.nanoTime());
        p.setOrderId(orderId);
        p.setOrderNo(orderNo);
        p.setUserId(userId);
        p.setChannel("sandbox");
        p.setAmount(amount);
        p.setStatus(2);
        p.setDeleted(0);
        paymentMapper.insert(p);
        return p.getId();
    }

    // ===================== 管理员上下文 helper =====================

    /** 在「管理员已登录」的上下文中执行动作（@RequireAdmin 切面依赖 request 属性中的 memberId） */
    protected void asAdmin(Long adminId, Runnable action) {
        bindAdmin(adminId, () -> {
            action.run();
            return null;
        });
    }

    protected <T> T asAdmin(Long adminId, Callable<T> action) {
        return bindAdmin(adminId, action);
    }

    private <T> T bindAdmin(Long adminId, Callable<T> action) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setAttribute("memberId", adminId);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        try {
            return action.call();
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }

    // ===================== 断言辅助 =====================

    /** 查询钱包流水条数（direction: 1 收入 / 2 支出；refType: SETTLE/REFUND） */
    protected int countWallet(Long orderId, int direction, String refType) {
        Integer n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM wallet_transactions WHERE order_id=? AND direction=? AND ref_type=?",
                Integer.class, orderId, direction, refType);
        return n == null ? 0 : n;
    }

    /** 查询管理审计日志条数 */
    protected int countOpLog(Long adminId, Long targetId, String action) {
        Integer n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM admin_operation_log WHERE admin_id=? AND target_id=? AND action=?",
                Integer.class, adminId, targetId, action);
        return n == null ? 0 : n;
    }

    // ===================== 清理 =====================

    @AfterEach
    void tearDown() {
        // 仅清空测试用的 Redis 库 15，不影响开发库；失败静默（Redis 不可用时不影响断言）
        try {
            stringRedisTemplate.getConnectionFactory().getConnection().flushDb();
        } catch (Exception ignored) {
            // Redis 未启动等情况下忽略，由具体测试决定是否需要
        }
    }
}
