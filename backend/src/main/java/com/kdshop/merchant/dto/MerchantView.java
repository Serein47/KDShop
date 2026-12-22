// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.merchant.dto;

import java.time.LocalDateTime;

public record MerchantView(
        Long id,
        Long userId,
        String shopName,
        String description,
        String contactName,
        String contactPhone,
        String status,
        String rejectReason,
        String suspendReason,
        Integer commissionRate,
        LocalDateTime createdAt,
        LocalDateTime approvedAt
) {
}
