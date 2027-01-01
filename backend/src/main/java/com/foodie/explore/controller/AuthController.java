package com.foodie.explore.controller;

import com.foodie.explore.common.R;
import com.foodie.explore.dto.CreatorRegisterDTO;
import com.foodie.explore.dto.LoginDTO;
import com.foodie.explore.dto.RegisterDTO;
import com.foodie.explore.service.AuthService;
import com.foodie.explore.vo.LoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** 普通游客注册 */
    @PostMapping("/register")
    public R<LoginVO> register(@Valid @RequestBody RegisterDTO dto) {
        return R.ok(authService.register(dto));
    }

    /** 探店创作者注册：注册后进入平台审核 */
    @PostMapping("/register/creator")
    public R<LoginVO> registerCreator(@Valid @RequestBody CreatorRegisterDTO dto) {
        return R.ok(authService.registerCreator(dto));
    }

    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return R.ok(authService.login(dto));
    }
}
