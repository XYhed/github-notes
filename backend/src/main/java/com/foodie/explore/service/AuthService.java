package com.foodie.explore.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.foodie.explore.common.BizException;
import com.foodie.explore.dto.CreatorRegisterDTO;
import com.foodie.explore.dto.LoginDTO;
import com.foodie.explore.dto.RegisterDTO;
import com.foodie.explore.entity.CreatorApply;
import com.foodie.explore.entity.User;
import com.foodie.explore.mapper.CreatorApplyMapper;
import com.foodie.explore.mapper.UserMapper;
import com.foodie.explore.security.JwtUtil;
import com.foodie.explore.security.LoginUser;
import com.foodie.explore.vo.LoginVO;
import com.foodie.explore.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DEFAULT_AVATAR = "/images/avatars/avatar-1.jpg";

    private final UserMapper userMapper;
    private final CreatorApplyMapper creatorApplyMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RoleNoticeService roleNoticeService;

    /**
     * 普通游客注册：注册成功即为普通游客（USER），可浏览、收藏、评论，但不能发布探店内容。
     */
    @Transactional
    public LoginVO register(RegisterDTO dto) {
        checkUsernameAvailable(dto.getUsername());
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setAvatar(DEFAULT_AVATAR);
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        User saved = userMapper.selectById(user.getId());
        return new LoginVO(jwtUtil.createToken(toLoginUser(saved)), UserVO.from(saved));
    }

    /**
     * 探店创作者注册：先创建普通游客账号，同时生成一条待审核的创作者申请。
     * 审核通过后账号角色才会升级为 CREATOR，审核期间可正常浏览与收藏。
     */
    @Transactional
    public LoginVO registerCreator(CreatorRegisterDTO dto) {
        checkUsernameAvailable(dto.getUsername());
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setPhone(dto.getPhone());
        user.setAvatar(DEFAULT_AVATAR);
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);

        CreatorApply apply = new CreatorApply();
        apply.setUserId(user.getId());
        apply.setRealName(dto.getRealName());
        apply.setPhone(dto.getPhone());
        apply.setIntro(dto.getIntro());
        apply.setWorks(dto.getWorks());
        apply.setStatus(0);
        creatorApplyMapper.insert(apply);

        User saved = userMapper.selectById(user.getId());
        return new LoginVO(jwtUtil.createToken(toLoginUser(saved)), UserVO.from(saved));
    }

    public LoginVO login(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用，请联系管理员");
        }
        LoginVO vo = new LoginVO(jwtUtil.createToken(toLoginUser(user)), UserVO.from(user));
        vo.setRoleNotice(roleNoticeService.latestUnread(user.getId()));
        return vo;
    }

    public LoginUser toLoginUser(User user) {
        return new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }

    private void checkUsernameAvailable(String username) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BizException("该账号已被注册");
        }
    }
}
