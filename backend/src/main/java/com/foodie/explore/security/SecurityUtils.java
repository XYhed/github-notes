package com.foodie.explore.security;

import com.foodie.explore.common.BizException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户工具类。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser user) {
            return user;
        }
        return null;
    }

    public static Long userId() {
        LoginUser user = current();
        return user == null ? null : user.getId();
    }

    public static LoginUser require() {
        LoginUser user = current();
        if (user == null) {
            throw new BizException(401, "请先登录");
        }
        return user;
    }

    public static boolean isAdmin() {
        LoginUser user = current();
        return user != null && "ADMIN".equals(user.getRole());
    }
}