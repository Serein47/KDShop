// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.catalog.dto;

import jakarta.validation.constraints.NotNull;

public record BrowseLogRequest(
        @NotNull(message = "productId 不能为空") Long productId
) {
}
