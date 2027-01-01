package com.foodie.explore.controller;

import com.foodie.explore.common.R;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public R<Map<String, Object>> search(@RequestParam(required = false) String keyword,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "12") int size,
                                         @RequestParam(defaultValue = "hot") String sort) {
        return R.ok(searchService.search(keyword, page, size, sort, SecurityUtils.userId()));
    }

    @GetMapping("/hot-keywords")
    public R<List<Map<String, Object>>> hotKeywords(@RequestParam(defaultValue = "10") int limit) {
        return R.ok(searchService.hotKeywords(limit));
    }

    @GetMapping("/suggest")
    public R<List<Map<String, Object>>> suggest(@RequestParam(required = false) String keyword,
                                                @RequestParam(defaultValue = "8") int limit) {
        return R.ok(searchService.suggest(keyword, limit));
    }
}
