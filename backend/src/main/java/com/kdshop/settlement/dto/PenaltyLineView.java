// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.settlement.dto;

import java.time.LocalDateTime;

public record PenaltyLineView(String penaltyNo, int daysOverdue, int amount, LocalDateTime createdAt) {
}
