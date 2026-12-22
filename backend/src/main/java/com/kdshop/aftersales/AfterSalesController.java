// AI 辅助生成（DeepSeek Harness）｜披露见 docs/ai-usage.md
package com.kdshop.aftersales;

import com.kdshop.aftersales.dto.AfterSaleView;
import com.kdshop.aftersales.dto.ApplyAfterSaleRequest;
import com.kdshop.aftersales.dto.InspectRequest;
import com.kdshop.aftersales.dto.ReturnShipmentRequest;
import com.kdshop.aftersales.dto.ReviewAfterSaleRequest;
import com.kdshop.aftersales.dto.VerdictRequest;
import com.kdshop.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AfterSalesController {

    private final AfterSalesService afterSalesService;

    public AfterSalesController(AfterSalesService afterSalesService) {
        this.afterSalesService = afterSalesService;
    }

    @PostMapping("/orders/{orderNo}/sub-orders/{subOrderNo}/after-sales")
    public ApiResponse<AfterSaleView> apply(@PathVariable String orderNo,
                                            @PathVariable String subOrderNo,
                                            @Valid @RequestBody ApplyAfterSaleRequest request) {
        return ApiResponse.ok(afterSalesService.apply(orderNo, subOrderNo, request));
    }

    @GetMapping("/me/after-sales")
    public ApiResponse<List<AfterSaleView>> mine() {
        return ApiResponse.ok(afterSalesService.listMine());
    }

    @GetMapping("/me/after-sales/{asNo}")
    public ApiResponse<AfterSaleView> mineDetail(@PathVariable String asNo) {
        return ApiResponse.ok(afterSalesService.detail(asNo));
    }

    @PostMapping("/me/after-sales/{asNo}/reapply")
    public ApiResponse<AfterSaleView> reapply(@PathVariable String asNo,
                                              @Valid @RequestBody ApplyAfterSaleRequest request) {
        return ApiResponse.ok(afterSalesService.reapply(asNo, request));
    }

    @PostMapping("/me/after-sales/{asNo}/return")
    public ApiResponse<AfterSaleView> submitReturn(@PathVariable String asNo,
                                                   @Valid @RequestBody ReturnShipmentRequest request) {
        return ApiResponse.ok(afterSalesService.submitReturn(asNo, request));
    }

    @GetMapping("/merchant/after-sales")
    public ApiResponse<List<AfterSaleView>> merchantList(@RequestParam(required = false) String status) {
        return ApiResponse.ok(afterSalesService.listForMerchant(status));
    }

    @GetMapping("/merchant/after-sales/{asNo}")
    public ApiResponse<AfterSaleView> merchantDetail(@PathVariable String asNo) {
        return ApiResponse.ok(afterSalesService.detail(asNo));
    }

    @PostMapping("/merchant/after-sales/{asNo}/review")
    public ApiResponse<AfterSaleView> review(@PathVariable String asNo,
                                             @Valid @RequestBody ReviewAfterSaleRequest request) {
        return ApiResponse.ok(afterSalesService.review(asNo, request));
    }

    @PostMapping("/merchant/after-sales/{asNo}/received")
    public ApiResponse<AfterSaleView> received(@PathVariable String asNo) {
        return ApiResponse.ok(afterSalesService.markReceived(asNo));
    }

    @PostMapping("/merchant/after-sales/{asNo}/inspect")
    public ApiResponse<AfterSaleView> inspect(@PathVariable String asNo,
                                              @Valid @RequestBody InspectRequest request) {
        return ApiResponse.ok(afterSalesService.inspect(asNo, request));
    }

    @GetMapping("/admin/after-sales")
    public ApiResponse<List<AfterSaleView>> adminList(@RequestParam(required = false) String status) {
        return ApiResponse.ok(afterSalesService.listAll(status));
    }

    @PutMapping("/admin/after-sales/{asNo}/verdict")
    public ApiResponse<AfterSaleView> verdict(@PathVariable String asNo,
                                              @Valid @RequestBody VerdictRequest request) {
        return ApiResponse.ok(afterSalesService.verdict(asNo, request));
    }
}
