package com.xiuxian.game.inventory.controller;

import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.inventory.dto.ItemDetailVO;
import com.xiuxian.game.inventory.service.ItemDetailService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemDetailService itemDetailService;

    public ItemController(ItemDetailService itemDetailService) {
        this.itemDetailService = itemDetailService;
    }

    @GetMapping("/{code}/detail")
    public ApiResponse<ItemDetailVO> detail(@PathVariable String code) {
        return ApiResponse.ok(itemDetailService.detail(code));
    }
}
