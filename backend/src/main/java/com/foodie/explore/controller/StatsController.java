package com.foodie.explore.controller;

import com.foodie.explore.common.R;
import com.foodie.explore.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        return R.ok(statsService.home());
    }
}