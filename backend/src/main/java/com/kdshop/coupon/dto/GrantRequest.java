// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.coupon.dto;

import java.util.List;

public record GrantRequest(List<String> emails, boolean allUsers) {
}
