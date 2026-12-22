// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.auth.dto;

import java.util.List;

public record UserView(
        Long id,
        String nickname,
        String email,
        String phone,
        boolean emailVerified,
        List<String> roles
) {
}
