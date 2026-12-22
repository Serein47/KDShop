// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.favorite.dto;

public record FollowedShopView(
        Long merchantId,
        String shopName,
        String logo,
        String description,
        int productCount
) {
}
