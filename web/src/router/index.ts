import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layouts/MainLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/',
      component: MainLayout,
      redirect: '/consult',
      children: [
        { path: 'consult', name: 'consult', component: () => import('@/views/ConsultView.vue') },
        { path: 'knowledge', name: 'knowledge', component: () => import('@/views/KnowledgeView.vue') },
        { path: 'prescriptions', name: 'prescriptions', component: () => import('@/views/PrescriptionListView.vue') },
        { path: 'prescriptions/:id', name: 'prescription-detail', component: () => import('@/views/PrescriptionDetailView.vue') },
        { path: 'appointments', name: 'appointments', component: () => import('@/views/AppointmentView.vue') },
        { path: 'stats', name: 'stats', component: () => import('@/views/StatsView.vue') }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('agri_token')
  if (to.path !== '/login' && !token) {
    return '/login'
  }
  if (to.path === '/login' && token) {
    return '/consult'
  }
  return true
})

export default router
