// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kdshop.admin.dto.AdminUserActivityView;
import com.kdshop.auth.entity.Role;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 平台端顾客行为记录：最近浏览日志 + 购买（订单）记录。仅管理员可查。 */
@Service
public class AdminCustomerActivityService {

    private static final int LIMIT = 50;

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final ProductViewLogMapper viewLogMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;

    public AdminCustomerActivityService(UserMapper userMapper, RoleMapper roleMapper, UserRoleMapper userRoleMapper,
                                        ProductViewLogMapper viewLogMapper, ProductMapper productMapper,
                                        OrderMapper orderMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.viewLogMapper = viewLogMapper;
        this.productMapper = productMapper;
        this.orderMapper = orderMapper;
    }

    public AdminUserActivityView activity(Long userId) {
        requireAdmin();
        if (userMapper.selectById(userId) == null) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "用户不存在");
        }

        List<ProductViewLog> logs = viewLogMapper.selectList(new LambdaQueryWrapper<ProductViewLog>()
                .eq(ProductViewLog::getUserId, userId)
                .orderByDesc(ProductViewLog::getId)
                .last("LIMIT " + LIMIT));
        Map<Long, Product> products = logs.isEmpty() ? Map.of() : productMapper.selectBatchIds(
                        logs.stream().map(ProductViewLog::getProductId).distinct().toList()).stream()
                .collect(Collectors.toMap(Product::getId, p -> p));
        List<AdminUserActivityView.BrowseView> views = logs.stream()
                .map(v -> new AdminUserActivityView.BrowseView(v.getProductId(),
                        products.get(v.getProductId()) == null ? "商品已删除" : products.get(v.getProductId()).getName(),
                        v.getCreatedAt()))
                .toList();

        List<Order> orders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getId)
                .last("LIMIT " + LIMIT));
        List<AdminUserActivityView.PurchaseView> purchases = orders.stream()
                .map(o -> new AdminUserActivityView.PurchaseView(o.getOrderNo(), o.getStatus(),
                        o.getPayAmountCent() == null ? 0 : o.getPayAmountCent(),
                        o.getCreatedAt(), o.getPaidAt()))
                .toList();

        return new AdminUserActivityView(userId, views, purchases);
    }

    private void requireAdmin() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getCode, "ADMIN"));
        if (role == null) {
            throw new BusinessException(ErrorCode.RESOURCE_FORBIDDEN);
        }
        Long count = userRoleMapper.selectCount(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, role.getId()));
        if (count == null || count == 0) {
            throw new BusinessException(ErrorCode.RESOURCE_FORBIDDEN);
        }
    }
}
