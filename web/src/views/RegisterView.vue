<template>
  <div class="register-page">
    <el-card class="register-card">
      <h1>注册农户账号</h1>
      <p class="sub">注册后默认获得农户权限，可进行问诊与专家预约</p>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model="username" placeholder="3-32 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="password" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="realName" placeholder="可选，默认使用用户名" />
        </el-form-item>
        <el-button type="primary" class="submit" :loading="loading" @click="submit">注册并登录</el-button>
      </el-form>
      <div class="back">
        <el-button link type="primary" @click="router.push('/login')">返回登录</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const username = ref('')
const password = ref('')
const realName = ref('')
const loading = ref(false)
const router = useRouter()
const user = useUserStore()

async function submit() {
  loading.value = true
  try {
    await user.register(username.value, password.value, realName.value)
    ElMessage.success('注册成功')
    router.push('/consult')
  } catch {
    // 错误信息由请求拦截器展示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page { min-height: 100vh; display: grid; place-items: center; background: linear-gradient(135deg, #e8f3eb, #d5e7db); }
.register-card { width: 420px; padding: 18px; }
h1 { font-size: 21px; text-align: center; margin: 0; }
.sub { text-align: center; color: #6b8172; margin: 10px 0 24px; font-size: 13px; }
.submit { width: 100%; }
.back { text-align: center; margin-top: 12px; }
</style>
