// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.review.dto;

import java.time.LocalDateTime;

public record MyReviewView(Long orderItemId, Long productId, int rating, String content, LocalDateTime createdAt) {
}
