package com.example.agri.service;

import cn.dev33.satoken.stp.SaLoginConfig;
import cn.dev33.satoken.stp.StpUtil;
import com.example.agri.common.BusinessException;
import com.example.agri.dto.request.LoginRequest;
import com.example.agri.dto.response.LoginResponse;
import com.example.agri.entity.SysUser;
import com.example.agri.security.PasswordUtil;
import com.example.agri.security.RolePermissions;
import com.example.agri.store.DataStore;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final DataStore dataStore;

    public AuthService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    public LoginResponse login(LoginRequest request) {
        SysUser user = dataStore.findUserByUsername(request.username());
        if (user == null || user.getStatus() == null || user.getStatus() != 1
                || !PasswordUtil.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        StpUtil.login(user.getId(), SaLoginConfig
                .setExtra("username", user.getUsername())
                .setExtra("role", user.getRoleCode()));
        return response(user, StpUtil.getTokenValue());
    }

    public LoginResponse current(String token) {
        StpUtil.checkLogin();
        SysUser user = dataStore.findUserById(StpUtil.getLoginIdAsLong());
        if (user == null) {
            throw new BusinessException(401, "登录已过期");
        }
        return response(user, token);
    }

    private LoginResponse response(SysUser user, String token) {
        return new LoginResponse(token, user.getUsername(), user.getRealName(), user.getRoleCode(),
                RolePermissions.permissions(user.getRoleCode()));
    }
}
