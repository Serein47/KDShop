// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.admin;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.kdshop.auth.entity.Role;
import com.kdshop.auth.entity.User;
import com.kdshop.auth.entity.UserRole;
import com.kdshop.auth.mapper.RoleMapper;
import com.kdshop.auth.mapper.UserMapper;
import com.kdshop.auth.mapper.UserRoleMapper;
import com.kdshop.catalog.entity.Product;
import com.kdshop.catalog.entity.ProductViewLog;
import com.kdshop.catalog.mapper.ProductMapper;
import com.kdshop.catalog.mapper.ProductViewLogMapper;
import com.kdshop.common.BusinessException;
import com.kdshop.common.ErrorCode;
import com.kdshop.order.entity.Order;
import com.kdshop.order.mapper.OrderMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCustomerActivityServiceTest {

    @Mock private UserMapper userMapper;
    @Mock private RoleMapper roleMapper;
    @Mock private UserRoleMapper userRoleMapper;
    @Mock private ProductViewLogMapper viewLogMapper;
    @Mock private ProductMapper productMapper;
    @Mock private OrderMapper orderMapper;

    private AdminCustomerActivityService service;

    @BeforeAll
    static void initMybatisLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ProductViewLog.class);
        TableInfoHelper.initTableInfo(assistant, Product.class);
        TableInfoHelper.initTableInfo(assistant, Order.class);
        TableInfoHelper.initTableInfo(assistant, Role.class);
        TableInfoHelper.initTableInfo(assistant, UserRole.class);
    }

    @BeforeEach
    void setUp() {
        service = new AdminCustomerActivityService(userMapper, roleMapper, userRoleMapper,
                viewLogMapper, productMapper, orderMapper);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(8L, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void adminSeesBrowseAndPurchaseLogs() {
        when(roleMapper.selectOne(any())).thenReturn(adminRole());
        when(userRoleMapper.selectCount(any())).thenReturn(1L);
        when(userMapper.selectById(2L)).thenReturn(new User());

        ProductViewLog log = new ProductViewLog();
        log.setUserId(2L);
        log.setProductId(28L);
        log.setCreatedAt(LocalDateTime.of(2026, 12, 22, 10, 0));
        when(viewLogMapper.selectList(any())).thenReturn(List.of(log));
        Product product = new Product();
        product.setId(28L);
        product.setName("中性笔 10 支装");
        when(productMapper.selectBatchIds(any())).thenReturn(List.of(product));

        Order order = new Order();
        order.setOrderNo("KD202612010001");
        order.setStatus("PAID");
        order.setPayAmountCent(10000);
        order.setCreatedAt(LocalDateTime.of(2026, 12, 1, 13, 49));
        when(orderMapper.selectList(any())).thenReturn(List.of(order));

        var view = service.activity(2L);

        assertThat(view.userId()).isEqualTo(2L);
        assertThat(view.views()).hasSize(1);
        assertThat(view.views().get(0).productName()).isEqualTo("中性笔 10 支装");
        assertThat(view.purchases()).hasSize(1);
        assertThat(view.purchases().get(0).orderNo()).isEqualTo("KD202612010001");
        assertThat(view.purchases().get(0).payAmount()).isEqualTo(10000);
    }

    @Test
    void nonAdminCannotReadCustomerLogs() {
        when(roleMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> service.activity(2L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(ErrorCode.RESOURCE_FORBIDDEN);
    }

    @Test
    void unknownUserIsRejected() {
        when(roleMapper.selectOne(any())).thenReturn(adminRole());
        when(userRoleMapper.selectCount(any())).thenReturn(1L);
        when(userMapper.selectById(999L)).thenReturn(null);

        assertThatThrownBy(() -> service.activity(999L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).errorCode())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }

    private Role adminRole() {
        Role role = new Role();
        role.setId(5L);
        role.setCode("ADMIN");
        return role;
    }
}
