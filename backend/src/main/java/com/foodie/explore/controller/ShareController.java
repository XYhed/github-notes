package com.foodie.explore.controller;

import com.foodie.explore.common.R;
import com.foodie.explore.dto.ShareDTO;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.ShareService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 分享：游客也可产生分享记录（userId 允许为空）。
 */
@RestController
@RequestMapping("/api/shares")
@RequiredArgsConstructor
public class ShareController {

    private final ShareService shareService;

    @PostMapping
    public R<Map<String, Object>> share(@RequestBody ShareDTO dto) {
        return R.ok(shareService.share(dto, SecurityUtils.userId()));
    }
}
