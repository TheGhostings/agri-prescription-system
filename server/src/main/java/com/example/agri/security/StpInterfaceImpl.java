package com.example.agri.security;

import cn.dev33.satoken.stp.StpInterface;
import com.example.agri.entity.SysUser;
import com.example.agri.store.DataStore;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class StpInterfaceImpl implements StpInterface {
    private final DataStore dataStore;

    public StpInterfaceImpl(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        SysUser user = user(loginId);
        return user == null ? List.of() : new ArrayList<>(RolePermissions.permissions(user.getRoleCode()));
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        SysUser user = user(loginId);
        return user == null ? List.of() : List.of(user.getRoleCode());
    }

    private SysUser user(Object loginId) {
        if (loginId == null) {
            return null;
        }
        try {
            return dataStore.findUserById(Long.valueOf(loginId.toString()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
