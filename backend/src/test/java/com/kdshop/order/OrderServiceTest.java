// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kdshop.cart.mapper.CartItemMapper;
import com.kdshop.catalog.mapper.SkuMapper;
import com.kdshop.checkout.CheckoutService;
import com.kdshop.checkout.dto.CheckoutPreview;
import com.kdshop.checkout.dto.CheckoutRequest;
import com.kdshop.checkout.mapper.UserCouponMapper;
import com.kdshop.common.BusinessException;
import com.kdshop.common.ErrorCode;
import com.kdshop.config.MetaProperties;
import com.kdshop.mail.MailOutboxWriter;
import com.kdshop.order.dto.CreateOrderRequest;
import com.kdshop.order.dto.OrderCreatedResult;
import com.kdshop.order.entity.MerchantOrder;
import com.kdshop.order.entity.Order;
import com.kdshop.order.entity.OrderItem;
import com.kdshop.order.entity.OrderItemOption;
import com.kdshop.order.mapper.MerchantOrderMapper;
import com.kdshop.order.mapper.OrderItemMapper;
import com.kdshop.order.mapper.OrderMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private CheckoutService checkoutService;
    @Mock private SkuMapper skuMapper;
    @Mock private CartItemMapper cartItemMapper;
    @Mock private UserCouponMapper userCouponMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private MerchantOrderMapper merchantOrderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private com.kdshop.order.mapper.OrderItemOptionMapper orderItemOptionMapper;
    @Mock private StringRedisTemplate redis;
    @Mock private ValueOperations<String, String> valueOps;
    @Mock private MailOutboxWriter mailOutboxWriter;

    private OrderService service;
    private final MetaProperties meta = new MetaProperties("CNY", "Asia/Shanghai", 9900, 1000, 15, 15, 7, 24, 3, 7, 15, 48, 7, 48);

    @BeforeEach
    void setUp() {
        service = new OrderService(checkoutService, skuMapper, cartItemMapper, userCouponMapper,
                orderMapper, merchantOrderMapper, orderItemMapper, orderItemOptionMapper, redis, meta,
                new ObjectMapper(), mailOutboxWriter);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(1L, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void stockLockFailureAbortsBeforePersisting() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn(null);
        when(checkoutService.preview(any(CheckoutRequest.class))).thenReturn(preview());
        when(skuMapper.lockStock(any(), any(Integer.class).intValue())).thenReturn(0);

        assertThatThrownBy(() -> service.create(new CreateOrderRequest(null, null, null, null, null, null, null, null), "k1"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(ErrorCode.STOCK_INSUFFICIENT);

        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    void sameIdempotencyKeyReplaysExistingOrder() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("idem:order:1:k1")).thenReturn("KD202610310001");

        Order order = new Order();
        order.setId(9L);
        order.setOrderNo("KD202610310001");
        order.setStatus("PENDING_PAYMENT");
        order.setPayAmountCent(33400);
        order.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        when(orderMapper.selectOne(any())).thenReturn(order);

        MerchantOrder mo = new MerchantOrder();
        mo.setSubOrderNo("KD202610310001-1");
        mo.setMerchantId(1L);
        mo.setPayAmountCent(33400);
        when(merchantOrderMapper.selectList(any())).thenReturn(List.of(mo));

        OrderCreatedResult result = service.create(
                new CreateOrderRequest(null, null, null, null, null, null, null, null), "k1");

        assertThat(result.orderNo()).isEqualTo("KD202610310001");
        assertThat(result.subOrders()).hasSize(1);
        verify(orderMapper, never()).insert(any(Order.class));
        verify(skuMapper, never()).lockStock(any(), any(Integer.class).intValue());
    }

    @Test
    void preorderOrderStoresDepositAndBalance() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(checkoutService.preview(any(CheckoutRequest.class))).thenReturn(preorderPreview());
        when(skuMapper.lockStock(any(), any(Integer.class).intValue())).thenReturn(1);
        when(valueOps.increment(anyString())).thenReturn(1L);

        OrderCreatedResult result = service.create(
                new CreateOrderRequest(null, null, null, null, null, null, null, null), null);

        assertThat(result.payAmount()).isEqualTo(7680);
        org.mockito.ArgumentCaptor<Order> captor = org.mockito.ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).insert(captor.capture());
        Order saved = captor.getValue();
        assertThat(saved.getOrderType()).isEqualTo("CUSTOM");
        assertThat(saved.getDepositCent()).isEqualTo(7680);
        assertThat(saved.getBalanceCent()).isEqualTo(17920);
        assertThat(saved.getPayAmountCent()).isEqualTo(25600);
    }

    @Test
    void giftOptionsAreSavedOnOrder() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(checkoutService.preview(any(CheckoutRequest.class))).thenReturn(preview());
        when(skuMapper.lockStock(any(), any(Integer.class).intValue())).thenReturn(1);
        when(valueOps.increment(anyString())).thenReturn(1L);

        service.create(new CreateOrderRequest(null, null, null, null, true, "生日快乐", true, null), null);

        org.mockito.ArgumentCaptor<Order> captor = org.mockito.ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).insert(captor.capture());
        assertThat(captor.getValue().getIsGift()).isEqualTo(1);
        assertThat(captor.getValue().getGiftMessage()).isEqualTo("生日快乐");
        assertThat(captor.getValue().getGiftWrap()).isEqualTo(1);
    }

    @Test
    void artworkOrderWithoutAckIsRejected() {
        when(checkoutService.preview(any(CheckoutRequest.class))).thenReturn(flawPreview());

        assertThatThrownBy(() -> service.create(
                new CreateOrderRequest(null, null, null, null, null, null, null, null), null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    void artworkOrderSnapshotStoresAcknowledgement() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(checkoutService.preview(any(CheckoutRequest.class))).thenReturn(flawPreview());
        when(skuMapper.lockStock(any(), any(Integer.class).intValue())).thenReturn(1);
        when(valueOps.increment(anyString())).thenReturn(1L);

        service.create(new CreateOrderRequest(null, null, null, null, null, null, null, true), null);

        org.mockito.ArgumentCaptor<OrderItem> captor = org.mockito.ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemMapper).insert(captor.capture());
        assertThat(captor.getValue().getFlawAck()).isEqualTo(1);
    }

    @Test
    void optionSnapshotIsWrittenAndPriced() {
        when(redis.opsForValue()).thenReturn(valueOps);
        when(checkoutService.preview(any(CheckoutRequest.class))).thenReturn(optionPreview());
        when(skuMapper.lockStock(any(), any(Integer.class).intValue())).thenReturn(1);
        when(valueOps.increment(anyString())).thenReturn(1L);

        service.create(new CreateOrderRequest(null, null, null, null, null, null, null, null), null);

        org.mockito.ArgumentCaptor<OrderItem> item = org.mockito.ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemMapper).insert(item.capture());
        assertThat(item.getValue().getUnitPriceCent()).isEqualTo(13800);

        org.mockito.ArgumentCaptor<OrderItemOption> option =
                org.mockito.ArgumentCaptor.forClass(OrderItemOption.class);
        verify(orderItemOptionMapper).insert(option.capture());
        assertThat(option.getValue().getOptionName()).isEqualTo("刻字");
        assertThat(option.getValue().getValueText()).isEqualTo("小明");
        assertThat(option.getValue().getPriceDeltaCent()).isEqualTo(1000);
    }

    private CheckoutPreview optionPreview() {
        CheckoutPreview.Line line = new CheckoutPreview.Line(1L, 1L, "刻字木盒", null,
                Map.of(), 13800, 1, 13800, false, null,
                List.of(new CheckoutPreview.OptionSelection(100L, "刻字", "小明", 1000)));
        CheckoutPreview.SubOrder sub = new CheckoutPreview.SubOrder(1L, "山野杂货", List.of(line),
                13800, 0, 0, 13800);
        return new CheckoutPreview(List.of(sub),
                new CheckoutPreview.Summary(13800, 0, 0, 13800, "NORMAL", 0, 0),
                new CheckoutPreview.Coupons(List.of(), List.of()),
                new CheckoutPreview.AddressView("张三", "13800008000", "浙江省", "杭州市", "西湖区", "文三路 1 号"));
    }

    private CheckoutPreview flawPreview() {
        CheckoutPreview.Line line = new CheckoutPreview.Line(1L, 1L, "粗陶马克杯", null,
                Map.of(), 12800, 1, 12800, true, "釉面可能有细微开片", List.of());
        CheckoutPreview.SubOrder sub = new CheckoutPreview.SubOrder(1L, "山野杂货", List.of(line),
                12800, 0, 0, 12800);
        return new CheckoutPreview(List.of(sub),
                new CheckoutPreview.Summary(12800, 0, 0, 12800, "NORMAL", 0, 0),
                new CheckoutPreview.Coupons(List.of(), List.of()),
                new CheckoutPreview.AddressView("张三", "13800008000", "浙江省", "杭州市", "西湖区", "文三路 1 号"));
    }

    private CheckoutPreview preorderPreview() {
        CheckoutPreview.Line line = new CheckoutPreview.Line(1L, 1L, "刻字胡桃木盒", "products/1/1.jpg",
                Map.of("尺寸", "中"), 12800, 2, 25600, false, null, List.of());
        CheckoutPreview.SubOrder sub = new CheckoutPreview.SubOrder(1L, "山野杂货", List.of(line),
                25600, 0, 0, 25600);
        return new CheckoutPreview(List.of(sub),
                new CheckoutPreview.Summary(25600, 0, 0, 25600, "CUSTOM", 7680, 17920),
                new CheckoutPreview.Coupons(List.of(), List.of()),
                new CheckoutPreview.AddressView("张三", "13800008000", "浙江省", "杭州市", "西湖区", "文三路 1 号"));
    }

    private CheckoutPreview preview() {
        CheckoutPreview.Line line = new CheckoutPreview.Line(1L, 1L, "粗陶马克杯", "products/1/1.jpg", Map.of("颜色", "米白"),
                12800, 2, 25600, false, null, List.of());
        CheckoutPreview.SubOrder sub = new CheckoutPreview.SubOrder(1L, "山野杂货", List.of(line),
                25600, 0, 0, 25600);
        return new CheckoutPreview(List.of(sub), new CheckoutPreview.Summary(25600, 0, 0, 25600, "NORMAL", 0, 0),
                new CheckoutPreview.Coupons(List.of(), List.of()),
                new CheckoutPreview.AddressView("张三", "13800008000", "浙江省", "杭州市", "西湖区", "文三路 1 号"));
    }
}
