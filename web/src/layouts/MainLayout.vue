<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <div class="brand-title">病虫害防治处方系统</div>
        <div class="brand-sub">毕业设计演示系统</div>
      </div>
      <el-menu :default-active="route.path" router background-color="#10231c" text-color="#cfe3d6"
               active-text-color="#8fd694">
        <el-menu-item index="/consult">
          <el-icon><EditPen /></el-icon><span>症状咨询</span>
        </el-menu-item>
        <el-menu-item index="/knowledge">
          <el-icon><Search /></el-icon><span>知识检索</span>
        </el-menu-item>
        <el-menu-item index="/prescriptions">
          <el-icon><Document /></el-icon><span>我的处方</span>
        </el-menu-item>
        <el-menu-item index="/appointments">
          <el-icon><Calendar /></el-icon><span>专家预约</span>
        </el-menu-item>
        <el-menu-item v-if="canHandoff" index="/handoffs">
          <el-icon><ChatDotRound /></el-icon><span>人工工单</span>
        </el-menu-item>
        <el-menu-item v-if="canStats" index="/stats">
          <el-icon><DataAnalysis /></el-icon><span>后台统计</span>
        </el-menu-item>
        <el-menu-item v-if="canManage" index="/admin">
          <el-icon><Setting /></el-icon><span>系统管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="crumb">{{ route.meta.title || '工作台' }}</div>
        <div class="user">
          <el-tag type="success">{{ roleLabel }}</el-tag>
          <span>{{ user.profile?.realName || user.profile?.username }}</span>
          <el-button size="small" @click="logout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const canStats = computed(() => user.hasPermission('stats:read'))
const canHandoff = computed(() => user.hasPermission('handoff:read'))
const canManage = computed(() => user.hasPermission('system:manage'))
const roleLabel = computed(() => {
  const map: Record<string, string> = { FARMER: '农户', AGRONOMIST: '农技员', ADMIN: '管理员' }
  return map[user.profile?.role || ''] || '未知角色'
})

function logout() {
  user.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #10231c; }
.brand { padding: 20px 16px; border-bottom: 1px solid #244235; }
.brand-title { color: #eaf6ee; font-weight: 700; font-size: 16px; }
.brand-sub { color: #8fae9b; font-size: 12px; margin-top: 6px; }
.header { background: #fff; display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #e8eee9; }
.crumb { font-weight: 600; }
.user { display: flex; gap: 12px; align-items: center; }
.main { background: #f4f8f5; padding: 20px; }
</style>
