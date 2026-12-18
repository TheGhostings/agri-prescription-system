import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import MainLayout from '@/layouts/MainLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue') },
    {
      path: '/',
      component: MainLayout,
      redirect: '/consult',
      children: [
        { path: 'consult', name: 'consult', component: () => import('@/views/ConsultView.vue'), meta: { title: '症状咨询' } },
        { path: 'knowledge', name: 'knowledge', component: () => import('@/views/KnowledgeView.vue'), meta: { title: '知识检索' } },
        { path: 'prescriptions', name: 'prescriptions', component: () => import('@/views/PrescriptionListView.vue'), meta: { title: '我的处方' } },
        { path: 'prescriptions/:id', name: 'prescription-detail', component: () => import('@/views/PrescriptionDetailView.vue'), meta: { title: '处方详情' } },
        { path: 'appointments', name: 'appointments', component: () => import('@/views/AppointmentView.vue'), meta: { title: '专家预约' } },
        { path: 'handoffs', name: 'handoffs', component: () => import('@/views/HandoffView.vue'), meta: { title: '人工工单', permission: 'handoff:read' } },
        { path: 'stats', name: 'stats', component: () => import('@/views/StatsView.vue'), meta: { title: '后台统计', permission: 'stats:read' } },
        { path: 'admin', name: 'admin', component: () => import('@/views/AdminView.vue'), meta: { title: '系统管理', permission: 'system:manage' } }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('agri_token')
  const isAuthPage = to.path === '/login' || to.path === '/register'

  if (!isAuthPage && !token) {
    return '/login'
  }
  if (isAuthPage && token) {
    return '/consult'
  }

  const required = to.meta.permission as string | undefined
  if (required) {
    const raw = localStorage.getItem('agri_profile')
    let profile: { role?: string; permissions?: string[] } | null = null
    try {
      profile = raw ? (JSON.parse(raw) as { role?: string; permissions?: string[] }) : null
    } catch {
      profile = null
    }
    const allowed = profile?.role === 'ADMIN' || !!profile?.permissions?.includes(required)
    if (!allowed) {
      ElMessage.warning('当前角色无权访问该页面')
      return '/consult'
    }
  }
  return true
})

export default router
