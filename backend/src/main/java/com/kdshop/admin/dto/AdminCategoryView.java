// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.admin.dto;

public record AdminCategoryView(
        Long id,
        Long parentId,
        String name,
        Integer sort,
        String status,
        Boolean featured,
        int productCount
) {
}
