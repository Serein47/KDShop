// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.review.dto;

import java.util.List;

public record ProductReviewView(double average, int count, List<ReviewView> items) {
}
