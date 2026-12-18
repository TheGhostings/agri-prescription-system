package com.example.agri.controller;

import com.example.agri.common.BusinessException;
import com.example.agri.common.Result;
import com.example.agri.dto.request.AdminUserUpdateRequest;
import com.example.agri.dto.response.AuditLogVO;
import com.example.agri.dto.response.UserVO;
import com.example.agri.entity.AuditLog;
import com.example.agri.entity.SysUser;
import com.example.agri.security.RolePermissions;
import com.example.agri.service.AuditService;
import com.example.agri.store.DataStore;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final DataStore dataStore;
    private final AuditService auditService;

    public AdminController(DataStore dataStore, AuditService auditService) {
        this.dataStore = dataStore;
        this.auditService = auditService;
    }

    @GetMapping("/users")
    public Result<List<UserVO>> users() {
        return Result.ok(dataStore.allUsers().stream().map(this::toVO).toList());
    }

    @PutMapping("/users/{id}")
    public Result<UserVO> updateUser(@PathVariable Long id,
                                     @Valid @RequestBody AdminUserUpdateRequest request) {
        SysUser user = dataStore.findUserById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!RolePermissions.ROLES.contains(request.roleCode())) {
            throw new BusinessException(400, "不支持的角色");
        }
        if (request.status() != 0 && request.status() != 1) {
            throw new BusinessException(400, "状态只能是 0 或 1");
        }
        String before = user.getRoleCode() + "/" + user.getStatus();
        user.setRoleCode(request.roleCode());
        user.setStatus(request.status());
        dataStore.updateUser(user);
        auditService.record("USER_UPDATE", Map.of(
                "userId", id,
                "before", before,
                "after", request.roleCode() + "/" + request.status()
        ));
        return Result.ok(toVO(user));
    }

    @GetMapping("/permissions")
    public Result<Map<String, List<String>>> permissions() {
        return Result.ok(RolePermissions.asMap());
    }

    @GetMapping("/audit-logs")
    public Result<List<AuditLogVO>> auditLogs() {
        return Result.ok(dataStore.allAuditLogs().stream().map(this::toVO).toList());
    }

    private UserVO toVO(SysUser user) {
        return new UserVO(user.getId(), user.getUsername(), user.getRealName(),
                user.getRoleCode(), user.getStatus());
    }

    private AuditLogVO toVO(AuditLog log) {
        return new AuditLogVO(log.getId(), log.getTraceId(), log.getOperatorId(),
                log.getOperation(), log.getDetail(), log.getCreateTime());
    }
}
