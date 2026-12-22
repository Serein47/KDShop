package com.kdshop.catalog.dto;

import jakarta.validation.constraints.NotNull;

public record BrowseLogRequest(
        @NotNull(message = "productId 不能为空") Long productId
) {
}
