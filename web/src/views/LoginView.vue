<template>
  <div class="login-page">
    <el-card class="login-card">
      <h1>农作物病虫害防治处方推荐系统</h1>
      <p class="sub">检索增强 · 阈值判定 · 结构化处方 · 出处可追溯</p>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model="username" placeholder="farmer / agronomist / admin" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="password" type="password" show-password placeholder="123456" />
        </el-form-item>
        <el-button type="primary" class="submit" :loading="loading" @click="submit">登录</el-button>
      </el-form>
      <div class="back">
        <el-button link type="primary" @click="router.push('/register')">注册新账号</el-button>
      </div>
      <div class="quick">
        <el-button size="small" @click="fill('farmer')">农户</el-button>
        <el-button size="small" @click="fill('agronomist')">农技员</el-button>
        <el-button size="small" @click="fill('admin')">管理员</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const username = ref('farmer')
const password = ref('123456')
const loading = ref(false)
const router = useRouter()
const user = useUserStore()

function fill(name: string) {
  username.value = name
  password.value = '123456'
}

async function submit() {
  loading.value = true
  try {
    await user.login(username.value, password.value)
    ElMessage.success('登录成功')
    router.push('/consult')
  } catch {
    // 错误信息由请求拦截器展示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page { min-height: 100vh; display: grid; place-items: center; background: linear-gradient(135deg, #e8f3eb, #d5e7db); }
.login-card { width: 420px; padding: 18px; }
h1 { font-size: 21px; text-align: center; margin: 0; }
.sub { text-align: center; color: #6b8172; margin: 10px 0 24px; font-size: 13px; }
.submit { width: 100%; }
.back { text-align: center; margin-top: 10px; }
.quick { display: flex; gap: 8px; justify-content: center; margin-top: 16px; }
</style>
