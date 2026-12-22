// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.cart.dto;

import java.util.List;

public record CartView(List<CartGroup> groups, Summary summary) {
    public record Summary(int selectedCount, int goodsAmount) {
    }
}
