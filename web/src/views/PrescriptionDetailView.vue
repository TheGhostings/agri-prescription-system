<template>
  <el-card>
    <template #header><div class="card-title">处方详情与复核</div></template>
    <template v-if="detail">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="病害名">{{ detail.diseaseName }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ detail.status }}</el-descriptions-item>
        <el-descriptions-item label="启动指标">{{ detail.startCondition }}</el-descriptions-item>
        <el-descriptions-item label="药剂">{{ detail.agentName }}</el-descriptions-item>
        <el-descriptions-item label="剂型">{{ detail.formulation }}</el-descriptions-item>
        <el-descriptions-item label="浓度">{{ detail.concentration }}</el-descriptions-item>
        <el-descriptions-item label="亩用量">{{ detail.dosagePerMu }}</el-descriptions-item>
        <el-descriptions-item label="施药窗口">{{ detail.applicationWindow }}</el-descriptions-item>
        <el-descriptions-item label="注意事项" :span="2">{{ detail.precautions }}</el-descriptions-item>
      </el-descriptions>

      <h4>逐句出处</h4>
      <ul>
        <li v-for="(refText, i) in detail.ragRefs" :key="i">{{ refText }}</li>
      </ul>

      <div v-if="canReview" class="review">
        <el-select v-model="reviewStatus" style="width: 180px">
          <el-option label="复核通过" value="APPROVED" />
          <el-option label="驳回" value="REJECTED" />
          <el-option label="待复核" value="PENDING" />
        </el-select>
        <el-input v-model="reviewNote" placeholder="复核意见" style="width: 320px" />
        <el-button type="primary" @click="submitReview">提交复核</el-button>
      </div>
    </template>
  </el-card>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { prescriptionApi } from '@/api/prescriptions'
import type { PrescriptionVO } from '@/api/consult'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const user = useUserStore()
const detail = ref<PrescriptionVO | null>(null)
const reviewStatus = ref('APPROVED')
const reviewNote = ref('')
const canReview = computed(() => user.hasPermission('prescription:review'))

async function load() {
  detail.value = await prescriptionApi.detail(Number(route.params.id))
}

async function submitReview() {
  if (!detail.value) return
  detail.value = await prescriptionApi.review(detail.value.id, reviewStatus.value, reviewNote.value)
  ElMessage.success('复核已提交')
}

onMounted(load)
</script>

<style scoped>
.card-title { font-weight: 700; }
ul { line-height: 1.8; }
.review { display: flex; gap: 12px; margin-top: 20px; }
</style>
