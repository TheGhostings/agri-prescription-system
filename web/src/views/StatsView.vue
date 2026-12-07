<template>
  <div>
    <el-card>
      <template #header><div class="card-title">后台统计</div></template>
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
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { statsApi, type StatsVO } from '@/api/stats'

const stats = ref<StatsVO | null>(null)

onMounted(async () => {
  stats.value = await statsApi.overview()
})
</script>

<style scoped>
.card-title { font-weight: 700; }
</style>
