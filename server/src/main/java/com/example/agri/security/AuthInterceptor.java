package com.example.agri.security;

import cn.dev33.satoken.stp.StpUtil;
import com.example.agri.common.TraceContext;
import com.example.agri.entity.SysUser;
import com.example.agri.store.DataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final DataStore dataStore;

    public AuthInterceptor(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        StpUtil.checkLogin();
        long userId = StpUtil.getLoginIdAsLong();
        SysUser user = dataStore.findUserById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            StpUtil.logout();
            throw new com.example.agri.common.BusinessException(401, "账号已禁用");
        }
        UserContext.set(user.getId(), user.getUsername(), user.getRoleCode());

        String required = PermissionRegistry.required(request.getMethod(), request.getRequestURI());
        if (required != null) {
            StpUtil.checkPermission(required);
        }
        TraceContext.get();
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
