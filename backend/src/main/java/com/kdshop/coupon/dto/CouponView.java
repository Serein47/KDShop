// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.coupon.dto;

import java.time.LocalDateTime;

public record CouponView(
        Long couponId,
        String name,
        String type,
        int value,
        int minAmount,
        int remaining,
        boolean claimed,
        LocalDateTime expiresAt
) {
}
