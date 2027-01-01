package com.foodie.explore.controller;

import com.foodie.explore.common.R;
import com.foodie.explore.dto.CreatorApplyDTO;
import com.foodie.explore.security.SecurityUtils;
import com.foodie.explore.service.CreatorService;
import com.foodie.explore.vo.CreatorApplyVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/creator")
@RequiredArgsConstructor
public class CreatorController {

    private final CreatorService creatorService;

    @PostMapping("/apply")
    public R<CreatorApplyVO> apply(@Valid @RequestBody CreatorApplyDTO dto) {
        return R.ok(creatorService.apply(SecurityUtils.require().getId(), dto));
    }

    @GetMapping("/apply/latest")
    public R<CreatorApplyVO> latest() {
        return R.ok(creatorService.latest(SecurityUtils.require().getId()));
    }
}