// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.catalog;

import com.kdshop.catalog.dto.BrowseLogRequest;
import com.kdshop.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 商品详情页浏览上报（需登录；匿名访问记 401）。 */
@RestController
@RequestMapping("/api/v1/me/browse-logs")
public class BrowseLogController {

    private final BrowseLogService browseLogService;

    public BrowseLogController(BrowseLogService browseLogService) {
        this.browseLogService = browseLogService;
    }

    @PostMapping
    public ApiResponse<Void> record(@Valid @RequestBody BrowseLogRequest request) {
        browseLogService.record(request.productId());
        return ApiResponse.ok(null);
    }
}
