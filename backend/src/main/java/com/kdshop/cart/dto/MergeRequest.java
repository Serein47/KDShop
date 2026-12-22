// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.cart.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record MergeRequest(@NotEmpty @Valid List<Item> items) {
    public record Item(@NotNull Long skuId, @NotNull @Min(1) Integer quantity) {
    }
}
