// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.cart.dto;

import java.util.List;

public record CartGroup(Long merchantId, String shopName, List<CartItemView> items, Integer subtotal) {
}
