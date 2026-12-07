<template>
  <el-card>
    <template #header><div class="card-title">知识库检索</div></template>
    <el-form inline>
      <el-form-item label="检索词">
        <el-input v-model="query" placeholder="如：玉米大斑病" clearable />
      </el-form-item>
      <el-form-item label="作物">
        <el-input v-model="crop" placeholder="如：玉米" clearable />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="search">检索</el-button>
      </el-form-item>
    </el-form>
    <el-alert v-if="degradeReason" :title="degradeReason" type="info" show-icon class="alert" />
    <el-empty v-if="searched && hits.length === 0" description="未检索到资料" />
    <el-timeline v-else>
      <el-timeline-item v-for="(hit, i) in hits" :key="i" :timestamp="`${hit.docNo} · 相似度 ${hit.score.toFixed(3)}`">
        <b>{{ hit.title }}</b>
        <div class="quote">{{ hit.quote }}</div>
      </el-timeline-item>
    </el-timeline>
  </el-card>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { knowledgeApi } from '@/api/knowledge'
import type { KnowledgeHit } from '@/api/consult'

const query = ref('玉米大斑病')
const crop = ref('玉米')
const hits = ref<KnowledgeHit[]>([])
const searched = ref(false)
const degradeReason = ref('')

async function search() {
  searched.value = true
  const result = await knowledgeApi.search(query.value, crop.value || undefined)
  hits.value = result.hits
  degradeReason.value = result.degradeReason || ''
}
</script>

<style scoped>
.card-title { font-weight: 700; }
.quote { color: #53665b; font-size: 13px; margin-top: 4px; }
.alert { margin-bottom: 16px; }
</style>
