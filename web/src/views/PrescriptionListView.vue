<template>
  <el-card>
    <template #header><div class="card-title">我的处方</div></template>
    <el-table :data="list" v-loading="loading" border>
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column prop="diseaseName" label="病害名" />
      <el-table-column prop="agentName" label="药剂" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'PRESCRIBED' ? 'success' : 'warning'">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="生成时间" width="180" />
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-button link type="primary" @click="open(row.id)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!loading && list.length === 0" description="暂无处方，请先进行症状咨询" />
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { prescriptionApi } from '@/api/prescriptions'
import type { PrescriptionVO } from '@/api/consult'

const list = ref<PrescriptionVO[]>([])
const loading = ref(false)
const router = useRouter()

function statusLabel(status: string) {
  const map: Record<string, string> = { PRESCRIBED: '已生成', BLOCKED: '已拦截', PENDING: '待复核' }
  return map[status] || status
}

function open(id: number) {
  router.push(`/prescriptions/${id}`)
}

onMounted(async () => {
  loading.value = true
  try {
    list.value = await prescriptionApi.mine()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.card-title { font-weight: 700; }
</style>
