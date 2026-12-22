// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.auth.dto;

public record RegisterResult(Long userId, String email, boolean verifyEmailSent) {
}
