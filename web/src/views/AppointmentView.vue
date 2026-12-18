<template>
  <el-card>
    <template #header><div class="card-title">专家预约与日程</div></template>
    <el-form :inline="true">
      <el-form-item label="专家">
        <el-input v-model="form.expertName" placeholder="如：王农技" />
      </el-form-item>
      <el-form-item label="时间">
        <el-input v-model="form.appointmentTime" placeholder="2026-12-10 09:00" />
      </el-form-item>
      <el-form-item label="主题">
        <el-input v-model="form.topic" placeholder="如：玉米大斑病防治复核" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="create">创建预约</el-button>
      </el-form-item>
    </el-form>
    <el-table :data="list" border>
      <el-table-column prop="expertName" label="专家" />
      <el-table-column prop="appointmentTime" label="预约时间" />
      <el-table-column prop="topic" label="主题" />
      <el-table-column prop="calendarTrace" label="日程轨迹" />
      <el-table-column label="日历服务">
        <template #default="{ row }">
          <el-tag v-if="row.degraded" type="warning" size="small">本地降级</el-tag>
          <el-tag v-else type="success" size="small">已写入</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" />
    </el-table>
    <el-empty v-if="list.length === 0" description="暂无预约" />
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { toolApi, type AppointmentVO } from '@/api/tools'

const form = reactive({ expertName: '王农技', appointmentTime: '2026-12-10 09:00', topic: '玉米大斑病防治复核' })
const list = ref<AppointmentVO[]>([])

async function load() {
  list.value = await toolApi.appointments()
}

async function create() {
  const result = await toolApi.createAppointment({ ...form })
  ElMessage.success('预约已创建')
  if (result.degraded) {
    ElMessage.warning(result.degradeReason || '日历服务未启用，已使用本地轨迹')
  }
  await load()
}

onMounted(load)
</script>

<style scoped>
.card-title { font-weight: 700; }
</style>
