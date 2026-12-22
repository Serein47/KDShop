// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.order;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kdshop.auth.mapper.UserMapper;
import com.kdshop.catalog.mapper.SkuMapper;
import com.kdshop.checkout.mapper.UserCouponMapper;
import com.kdshop.config.MetaProperties;
import com.kdshop.mail.entity.EmailOutbox;
import com.kdshop.mail.mapper.EmailOutboxMapper;
import com.kdshop.order.entity.MerchantOrder;
import com.kdshop.order.entity.Order;
import com.kdshop.order.entity.OrderItem;
import com.kdshop.order.mapper.MerchantOrderMapper;
import com.kdshop.order.mapper.OrderItemMapper;
import com.kdshop.order.mapper.OrderMapper;
import com.kdshop.order.mapper.OrderStatusLogMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderMaintenanceServiceTest {

    @Mock private OrderMapper orderMapper;
    @Mock private MerchantOrderMapper merchantOrderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private SkuMapper skuMapper;
    @Mock private UserCouponMapper userCouponMapper;
    @Mock private OrderStatusLogMapper statusLogMapper;
    @Mock private EmailOutboxMapper emailOutboxMapper;
    @Mock private TransactionTemplate tx;
    @Mock private TransactionStatus txStatus;
    @Mock private UserMapper userMapper;
    @Mock private com.kdshop.payment.mapper.PaymentMapper paymentMapper;

    private OrderMaintenanceService service;
    private final MetaProperties meta = new MetaProperties("CNY", "Asia/Shanghai", 9900, 1000, 15, 7, 7, 24, 3, 7, 15, 48, 7, 48);

    @BeforeEach
    void setUp() {
        service = new OrderMaintenanceService(orderMapper, merchantOrderMapper, orderItemMapper, skuMapper,
                userCouponMapper, statusLogMapper, emailOutboxMapper, meta, tx, new ObjectMapper(), userMapper,
                paymentMapper);
        lenient().when(tx.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(txStatus);
        });
    }

    @BeforeAll
    static void initMybatisLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Order.class);
        TableInfoHelper.initTableInfo(assistant, MerchantOrder.class);
        TableInfoHelper.initTableInfo(assistant, OrderItem.class);
        TableInfoHelper.initTableInfo(assistant, com.kdshop.catalog.entity.Sku.class);
        TableInfoHelper.initTableInfo(assistant, com.kdshop.checkout.entity.UserCoupon.class);
        TableInfoHelper.initTableInfo(assistant, com.kdshop.payment.entity.Payment.class);
        TableInfoHelper.initTableInfo(assistant, com.kdshop.mail.entity.EmailOutbox.class);
    }

    @Test
    void expiredOrderIsCancelledAndStockReleased() {
        Order order = new Order();
        order.setId(5L);
        order.setOrderNo("KD202611030002");
        order.setStatus("PENDING_PAYMENT");
        order.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));
        when(orderMapper.update(any(), any())).thenReturn(1);

        OrderItem item = new OrderItem();
        item.setSkuId(1L);
        item.setQuantity(2);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(item));

        int cancelled = service.cancelExpiredOrders();

        assertThat(cancelled).isEqualTo(1);
        verify(skuMapper).unlockStock(1L, 2);
        verify(emailOutboxMapper).insert(any(EmailOutbox.class));
    }

    @Test
    void alreadyHandledOrderIsSkipped() {
        Order order = new Order();
        order.setId(6L);
        order.setStatus("PENDING_PAYMENT");
        order.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));
        when(orderMapper.update(any(), any())).thenReturn(0);

        assertThat(service.cancelExpiredOrders()).isZero();
        verify(skuMapper, org.mockito.Mockito.never()).unlockStock(any(), any(Integer.class).intValue());
    }

    @Test
    void preorderIsNotCancelledBeforeDepositDeadline() {
        Order order = new Order();
        order.setId(7L);
        order.setStatus("PENDING_PAYMENT");
        order.setOrderType("PREORDER");
        order.setCreatedAt(LocalDateTime.now().minusHours(2));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));

        assertThat(service.cancelExpiredOrders()).isZero();
        verify(orderMapper, org.mockito.Mockito.never()).update(any(), any());
    }

    @Test
    void preorderIsCancelledAfterDepositDeadline() {
        Order order = new Order();
        order.setId(8L);
        order.setOrderNo("KD202611150001");
        order.setStatus("PENDING_PAYMENT");
        order.setOrderType("CUSTOM");
        order.setCreatedAt(LocalDateTime.now().minusHours(25));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));
        when(orderMapper.update(any(), any())).thenReturn(1);

        assertThat(service.cancelExpiredOrders()).isEqualTo(1);
        verify(emailOutboxMapper).insert(any(EmailOutbox.class));
    }

    @Test
    void balanceNotificationIsWrittenOnce() {
        Order order = new Order();
        order.setId(20L);
        order.setOrderNo("KD202611160002");
        order.setUserId(1L);
        order.setStatus("PRODUCING");
        order.setOrderType("CUSTOM");
        order.setBalanceCent(11800);
        order.setPromisedShipAt(LocalDateTime.now().plusDays(2));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));
        when(orderMapper.update(any(), any())).thenReturn(1);

        assertThat(service.notifyBalanceDue()).isEqualTo(1);

        org.mockito.ArgumentCaptor<EmailOutbox> outbox = org.mockito.ArgumentCaptor.forClass(EmailOutbox.class);
        verify(emailOutboxMapper).insert(outbox.capture());
        assertThat(outbox.getValue().getTemplate()).isEqualTo("ORDER_BALANCE_DUE");
        assertThat(outbox.getValue().getBizKey()).isEqualTo("order_balance_due:KD202611160002");
    }

    @Test
    void overdueBalanceClosesOrderWithoutRestock() {
        Order order = new Order();
        order.setId(21L);
        order.setOrderNo("KD202611010003");
        order.setUserId(1L);
        order.setStatus("PRODUCING");
        order.setOrderType("PREORDER");
        order.setBalanceCent(5000);
        order.setBalanceDueAt(LocalDateTime.now().minusDays(1));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));
        when(orderMapper.update(any(), any())).thenReturn(1);

        assertThat(service.closeOverdueBalance()).isEqualTo(1);

        verify(skuMapper, org.mockito.Mockito.never()).unlockStock(any(), any(Integer.class).intValue());
        verify(userCouponMapper, org.mockito.Mockito.never()).update(any(), any());

        org.mockito.ArgumentCaptor<com.kdshop.order.entity.OrderStatusLog> log =
                org.mockito.ArgumentCaptor.forClass(com.kdshop.order.entity.OrderStatusLog.class);
        verify(statusLogMapper, org.mockito.Mockito.atLeastOnce()).insert(log.capture());
        assertThat(log.getValue().getReason()).isEqualTo("BALANCE_OVERDUE");
    }

    @Test
    void shippedSubOrderIsAutoConfirmedAndParentBecomesCompleted() {
        MerchantOrder sub = new MerchantOrder();
        sub.setId(9L);
        sub.setOrderId(5L);
        sub.setSubOrderNo("KD202612220001-1");
        sub.setStatus("SHIPPED");
        Order order = new Order();
        order.setId(5L);
        order.setOrderNo("KD202612220001");
        order.setUserId(1L);
        order.setStatus("SHIPPED");
        when(merchantOrderMapper.selectList(any())).thenReturn(List.of(sub));
        when(merchantOrderMapper.update(any(), any())).thenReturn(1);
        when(merchantOrderMapper.selectCount(any())).thenReturn(0L);
        when(orderMapper.selectById(5L)).thenReturn(order);
        when(orderMapper.update(any(), any())).thenReturn(1);

        assertThat(service.autoConfirmShipped()).isEqualTo(1);

        org.mockito.ArgumentCaptor<LambdaUpdateWrapper<Order>> orderUpdate =
                org.mockito.ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(orderMapper).update(any(), orderUpdate.capture());
        assertThat(orderUpdate.getValue().getSqlSet()).contains("status", "completed_at");
        // 条件参数在调用 getSqlSegment() 生成 SQL 片段时才惰性填入 paramNameValuePairs
        assertThat(orderUpdate.getValue().getSqlSegment()).contains("status", "id");
        assertThat(orderUpdate.getValue().getParamNameValuePairs().values()).contains("SHIPPED", "COMPLETED");

        org.mockito.ArgumentCaptor<com.kdshop.order.entity.OrderStatusLog> logs =
                org.mockito.ArgumentCaptor.forClass(com.kdshop.order.entity.OrderStatusLog.class);
        verify(statusLogMapper, org.mockito.Mockito.atLeastOnce()).insert(logs.capture());
        assertThat(logs.getAllValues()).anyMatch(l -> "ORDER".equals(l.getScope())
                && "SHIPPED".equals(l.getFromStatus()) && "COMPLETED".equals(l.getToStatus())
                && "SYSTEM".equals(l.getOperatorType()) && "AUTO_CONFIRM".equals(l.getReason()));
        org.mockito.ArgumentCaptor<com.kdshop.mail.entity.EmailOutbox> outbox =
                org.mockito.ArgumentCaptor.forClass(com.kdshop.mail.entity.EmailOutbox.class);
        verify(emailOutboxMapper).insert(outbox.capture());
        assertThat(outbox.getValue().getTemplate()).isEqualTo("ORDER_CONFIRMED");
        assertThat(outbox.getValue().getBizKey()).isEqualTo("order_confirmed:KD202612220001-1");
    }

    @Test
    void autoConfirmKeepsParentStateWhileOtherSubOrdersOpen() {
        MerchantOrder sub = new MerchantOrder();
        sub.setId(9L);
        sub.setOrderId(5L);
        sub.setStatus("SHIPPED");
        when(merchantOrderMapper.selectList(any())).thenReturn(List.of(sub));
        when(merchantOrderMapper.update(any(), any())).thenReturn(1);
        when(merchantOrderMapper.selectCount(any())).thenReturn(1L);

        assertThat(service.autoConfirmShipped()).isEqualTo(1);

        verify(orderMapper, org.mockito.Mockito.never()).update(any(), any());
        verify(orderMapper).selectById(5L);
        verify(emailOutboxMapper, org.mockito.Mockito.never()).insert(any(com.kdshop.mail.entity.EmailOutbox.class));
    }
}
