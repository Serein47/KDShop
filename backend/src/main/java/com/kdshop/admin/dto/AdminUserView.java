// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminUserView(
        Long id,
        String email,
        String phone,
        String nickname,
        String status,
        List<String> roles,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
