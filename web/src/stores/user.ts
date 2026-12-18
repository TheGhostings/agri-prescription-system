import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi, type LoginResult } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('agri_token') || '')
  const profile = ref<LoginResult | null>(null)

  async function login(username: string, password: string) {
    const result = await authApi.login(username, password)
    token.value = result.token
    profile.value = result
    localStorage.setItem('agri_token', result.token)
    localStorage.setItem('agri_profile', JSON.stringify(result))
    return result
  }

  async function register(username: string, password: string, realName: string) {
    const result = await authApi.register(username, password, realName)
    token.value = result.token
    profile.value = result
    localStorage.setItem('agri_token', result.token)
    localStorage.setItem('agri_profile', JSON.stringify(result))
    return result
  }

  function restore() {
    const raw = localStorage.getItem('agri_profile')
    if (token.value && raw) {
      try {
        profile.value = JSON.parse(raw)
      } catch {
        profile.value = null
      }
    }
  }

  function logout() {
    token.value = ''
    profile.value = null
    localStorage.removeItem('agri_token')
    localStorage.removeItem('agri_profile')
  }

  function hasPermission(code: string) {
    return profile.value?.permissions.includes(code) || profile.value?.role === 'ADMIN'
  }

  restore()
  return { token, profile, login, register, logout, hasPermission }
})
