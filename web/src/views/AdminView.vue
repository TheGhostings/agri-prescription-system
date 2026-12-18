<template>
  <div>
    <el-card>
      <template #header><div class="card-title">用户与权限管理</div></template>
      <el-table :data="users" size="small" border>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="realName" label="姓名" />
        <el-table-column prop="roleCode" label="角色" width="120" />
        <el-table-column prop="status" label="状态" width="90" />
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-select v-model="draft[row.id].roleCode" size="small" style="width:110px">
              <el-option v-for="role in roles" :key="role" :label="role" :value="role" />
            </el-select>
            <el-select v-model="draft[row.id].status" size="small" style="width:80px;margin-left:6px">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
            <el-button size="small" type="primary" style="margin-left:6px" @click="save(row)">保存</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card class="result">
      <template #header><div class="card-title">角色权限矩阵</div></template>
      <el-descriptions v-for="(perms, role) in permissions" :key="role" :column="1" border class="desc">
        <el-descriptions-item :label="role">{{ perms.join('、') }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card class="result">
      <template #header><div class="card-title">审计日志</div></template>
      <el-table :data="logs" size="small" border>
        <el-table-column prop="createTime" label="时间" width="170" />
        <el-table-column prop="operation" label="操作" width="180" />
        <el-table-column prop="traceId" label="链路" width="180" />
        <el-table-column prop="operatorId" label="操作人ID" width="100" />
        <el-table-column prop="detail" label="详情" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi, type UserVO, type AuditLogVO } from '@/api/admin'

const users = ref<UserVO[]>([])
const logs = ref<AuditLogVO[]>([])
const permissions = ref<Record<string, string[]>>({})
const roles = ref<string[]>([])
const draft = reactive<Record<number, { roleCode: string; status: number }>>({})

async function load() {
  users.value = await adminApi.users()
  logs.value = await adminApi.auditLogs()
  permissions.value = await adminApi.permissions()
  roles.value = Object.keys(permissions.value)
  users.value.forEach(u => {
    draft[u.id] = { roleCode: u.roleCode, status: u.status }
  })
}

async function save(row: UserVO) {
  const updated = await adminApi.updateUser(row.id, draft[row.id])
  row.roleCode = updated.roleCode
  row.status = updated.status
  ElMessage.success('已保存')
  await load()
}

onMounted(load)
</script>

<style scoped>
.card-title { font-weight: 700; }
.result { margin-top: 18px; }
.desc { margin: 10px 0; }
</style>
