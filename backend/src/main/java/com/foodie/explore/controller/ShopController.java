package com.foodie.explore.controller;

import com.foodie.explore.common.PageResult;
import com.foodie.explore.common.R;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.ShopService;
import com.foodie.explore.vo.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/shops")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @GetMapping
    public R<PageResult<ShopVO>> page(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "12") int size,
                                      @RequestParam(required = false) Long categoryId,
                                      @RequestParam(required = false) String region,
                                      @RequestParam(required = false) Integer minPrice,
                                      @RequestParam(required = false) Integer maxPrice,
                                      @RequestParam(required = false) String keyword,
                                      @RequestParam(defaultValue = "latest") String sort) {
        return R.ok(shopService.page(page, size, categoryId, region, minPrice, maxPrice,
                keyword, sort, SecurityUtils.userId()));
    }

    @GetMapping("/hot")
    public R<List<ShopVO>> hot(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(shopService.hot(limit));
    }

    @GetMapping("/regions")
    public R<List<String>> regions() {
        return R.ok(shopService.regions());
    }

    @GetMapping("/{id}")
    public R<ShopVO> detail(@PathVariable Long id) {
        return R.ok(shopService.detail(id, SecurityUtils.userId()));
    }

    @PostMapping("/{id}/favorite")
    public R<Boolean> favorite(@PathVariable Long id,
                               @RequestParam(defaultValue = "true") boolean favorite) {
        return R.ok(shopService.favorite(id, SecurityUtils.require().getId(), favorite));
    }
}