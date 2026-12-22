// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 平台端顾客详情：最近浏览记录 + 购买（订单）记录。 */
public record AdminUserActivityView(
        Long userId,
        List<BrowseView> views,
        List<PurchaseView> purchases
) {
    public record BrowseView(Long productId, String productName, LocalDateTime viewedAt) {
    }

    public record PurchaseView(String orderNo, String status, int payAmount, LocalDateTime createdAt,
                               LocalDateTime paidAt) {
    }
}
