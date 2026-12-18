import request from './request'

export interface UserVO {
  id: number
  username: string
  realName: string
  roleCode: string
  status: number
}

export interface AuditLogVO {
  id: number
  traceId: string
  operatorId: number
  operation: string
  detail: string
  createTime: string
}

export const adminApi = {
  users() {
    return request.get<UserVO[]>('/admin/users')
  },
  updateUser(id: number, data: { roleCode: string; status: number }) {
    return request.put<UserVO>(`/admin/users/${id}`, data)
  },
  permissions() {
    return request.get<Record<string, string[]>>('/admin/permissions')
  },
  auditLogs() {
    return request.get<AuditLogVO[]>('/admin/audit-logs')
  }
}
