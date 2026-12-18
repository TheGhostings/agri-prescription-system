<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">后台统计</span>
          <div>
            <el-button v-if="canHandle" size="small" type="success" @click="goHandoffs">处理人工工单</el-button>
            <el-button size="small" type="primary" @click="download">导出处方 CSV</el-button>
          </div>
        </div>
      </template>
      <el-row :gutter="16">
        <el-col :span="8"><el-statistic title="问诊总数" :value="stats?.consultationCount || 0" /></el-col>
        <el-col :span="8"><el-statistic title="处方总数" :value="stats?.prescriptionCount || 0" /></el-col>
        <el-col :span="8"><el-statistic title="未达标拦截" :value="stats?.blockedCount || 0" /></el-col>
      </el-row>
      <el-divider />
      <el-row :gutter="16">
        <el-col :span="8"><el-statistic title="待复核" :value="stats?.pendingCount || 0" /></el-col>
        <el-col :span="8"><el-statistic title="专家预约" :value="stats?.appointmentCount || 0" /></el-col>
        <el-col :span="8"><el-statistic title="知识资料" :value="stats?.documentCount || 0" /></el-col>
      </el-row>
      <el-divider />
      <el-row :gutter="16">
        <el-col :span="8"><el-statistic title="转人工工单" :value="stats?.handoffCount || 0" /></el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { statsApi, type StatsVO } from '@/api/stats'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()
const canHandle = computed(() => user.hasPermission('handoff:handle'))
const stats = ref<StatsVO | null>(null)

onMounted(async () => {
  stats.value = await statsApi.overview()
})

function goHandoffs() {
  router.push('/handoffs')
}

async function download() {
  try {
    await statsApi.exportCsv()
    ElMessage.success('CSV 已开始下载')
  } catch {
    // 错误信息由请求拦截器展示
  }
}
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-weight: 700; }
</style>
