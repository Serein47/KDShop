// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.catalog;

import com.kdshop.catalog.entity.Product;
import com.kdshop.catalog.entity.ProductViewLog;
import com.kdshop.catalog.mapper.ProductMapper;
import com.kdshop.catalog.mapper.ProductViewLogMapper;
import com.kdshop.common.BusinessException;
import com.kdshop.common.ErrorCode;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 顾客浏览日志：商品详情页对登录用户上报，每次打开记一条。 */
@Service
public class BrowseLogService {

    private final ProductViewLogMapper viewLogMapper;
    private final ProductMapper productMapper;

    public BrowseLogService(ProductViewLogMapper viewLogMapper, ProductMapper productMapper) {
        this.viewLogMapper = viewLogMapper;
        this.productMapper = productMapper;
    }

    public void record(Long productId) {
        Long userId = currentUserId();
        Product product = productMapper.selectById(productId);
        if (product == null || !"ON".equals(product.getStatus()) || product.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        ProductViewLog viewLog = new ProductViewLog();
        viewLog.setUserId(userId);
        viewLog.setProductId(productId);
        viewLog.setCreatedAt(LocalDateTime.now());
        viewLogMapper.insert(viewLog);
    }

    private Long currentUserId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
    }
}
