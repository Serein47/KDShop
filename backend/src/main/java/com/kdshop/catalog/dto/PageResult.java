// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.catalog.dto;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int page, int size, boolean hasNext) {
}
