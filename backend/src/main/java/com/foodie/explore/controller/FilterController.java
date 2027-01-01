package com.foodie.explore.controller;

import com.foodie.explore.common.R;
import com.foodie.explore.entity.FilterOption;
import com.foodie.explore.service.FilterOptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/filters")
@RequiredArgsConstructor
public class FilterController {

    private final FilterOptionService filterOptionService;

    @GetMapping
    public R<List<FilterOption>> list(@RequestParam(required = false) String type) {
        return R.ok(filterOptionService.list(type, true));
    }
}
