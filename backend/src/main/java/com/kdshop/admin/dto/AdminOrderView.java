// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.admin.dto;

import java.time.LocalDateTime;

public record AdminOrderView(
        String orderNo,
        Long userId,
        String nickname,
        String status,
        int merchantCount,
        int goodsAmount,
        int payAmount,
        LocalDateTime createdAt,
        LocalDateTime paidAt
) {
}
