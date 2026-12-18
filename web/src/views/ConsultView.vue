<template>
  <div>
    <el-card>
      <template #header><div class="card-title">症状咨询</div></template>
      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="作物名称">
              <el-input v-model="form.cropName" placeholder="如：玉米 / 高粱" @change="onCropChange" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="病害猜测">
              <el-input v-model="form.diseaseGuess" placeholder="不知道可留空；如：高粱丝黑穗病" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="症状描述">
          <el-input v-model="form.symptomText" type="textarea" :rows="3" placeholder="描述叶片病斑、颜色、分布等" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="病斑多少">
              <el-select v-model="form.leafLevel" placeholder="请选择" style="width:100%">
                <el-option label="不清楚" value="UNKNOWN" />
                <el-option label="零星几片" value="FEW" />
                <el-option label="少量，约一成" value="LOW" />
                <el-option label="中等，约三成" value="MEDIUM" />
                <el-option label="较多，一半以上" value="HIGH" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="病情轻重">
              <el-select v-model="form.severityLevel" placeholder="请选择" style="width:100%">
                <el-option label="不清楚" value="UNKNOWN" />
                <el-option label="轻" value="LIGHT" />
                <el-option label="中" value="MEDIUM" />
                <el-option label="重" value="HEAVY" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label-width="100px">
          <div class="input-tip">不会算病叶率没关系，选个大概就行；也可以直接写“十片叶子有三片有病斑”。</div>
        </el-form-item>
        <el-form-item label="症状图片">
          <el-upload
            v-model:file-list="fileList"
            class="image-uploader"
            list-type="picture-card"
            accept="image/*"
            :limit="5"
            :multiple="true"
            :http-request="uploadImage"
            :before-upload="beforeUpload"
            :on-exceed="handleExceed"
            :on-remove="handleRemove"
          >
            <el-icon><Plus /></el-icon>
            <template #tip>
              <div class="upload-tip">拖拽图片到这里，或点击上传；最多 5 张，单张不超过 20MB</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="submit">开始咨询</el-button>
          <el-button @click="reset">重置</el-button>
          <el-button @click="loadWeather">查看施药天气窗口</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="result" class="result">
      <template #header>
        <div class="card-title">
          咨询结果
          <el-tag :type="result.status === 'PRESCRIBED' ? 'success' : 'warning'" style="margin-left:12px">
            {{ result.status === 'PRESCRIBED' ? '生成处方' : '未生成处方' }}
          </el-tag>
        </div>
      </template>
      <el-alert v-if="result.reason" :title="result.reason" type="warning" show-icon />
      <el-alert v-if="result.handoff" type="warning" show-icon :closable="false"
                :title="`已生成人工咨询单：${result.handoff.handoffId}（${result.handoff.calendarTrace}）`">
        <template #default>
          <div>原因：{{ result.handoff.reason }}。可在人工工单中查看农技员回复和处方。</div>
          <el-button size="small" type="primary" style="margin-top:8px" @click="router.push('/handoffs')">
            查看人工工单
          </el-button>
        </template>
      </el-alert>
      <el-alert v-if="result.degraded" :title="`已降级：${result.degradeReason || result.hint}`" type="info" show-icon />

      <template v-if="result.prescription">
        <el-descriptions :column="2" border class="desc">
          <el-descriptions-item label="病害名">{{ result.prescription.diseaseName }}</el-descriptions-item>
          <el-descriptions-item label="启动指标">{{ result.prescription.startCondition }}</el-descriptions-item>
          <el-descriptions-item label="药剂">{{ result.prescription.agentName }}</el-descriptions-item>
          <el-descriptions-item label="剂型">{{ result.prescription.formulation }}</el-descriptions-item>
          <el-descriptions-item label="浓度">{{ result.prescription.concentration }}</el-descriptions-item>
          <el-descriptions-item label="亩用量">{{ result.prescription.dosagePerMu }}</el-descriptions-item>
          <el-descriptions-item label="施药窗口">{{ result.prescription.applicationWindow }}</el-descriptions-item>
          <el-descriptions-item label="注意事项">{{ result.prescription.precautions }}</el-descriptions-item>
        </el-descriptions>
      </template>

      <h4>知识出处</h4>
      <el-timeline>
        <el-timeline-item v-for="(hit, i) in result.references" :key="i" :timestamp="hit.docNo">
          <b>{{ hit.title }}</b>
          <div class="quote">{{ hit.quote }}</div>
        </el-timeline-item>
      </el-timeline>
      <template v-if="result.aiExplanation">
        <h4>AI 解释</h4>
        <el-alert :title="result.aiExplanation" type="success" show-icon :closable="false" />
      </template>
      <p class="hint">{{ result.hint }}</p>
    </el-card>

    <el-card v-if="weather" class="result">
      <template #header><div class="card-title">施药天气窗口</div></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="作物">{{ weather.crop }}</el-descriptions-item>
        <el-descriptions-item label="病害">{{ weather.disease }}</el-descriptions-item>
        <el-descriptions-item label="建议窗口">{{ weather.window }}</el-descriptions-item>
        <el-descriptions-item label="说明">{{ weather.advice }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { consultApi, type ConsultResponse } from '@/api/consult'
import { toolApi, type WeatherVO } from '@/api/tools'

const router = useRouter()

const form = reactive<{
  cropName: string
  diseaseGuess: string
  symptomText: string
  leafLevel?: string
  severityLevel?: string
}>({
  cropName: '玉米',
  diseaseGuess: '玉米大斑病',
  symptomText: '叶片有梭形病斑，十片叶子大概有三片有病斑',
  leafLevel: 'MEDIUM',
  severityLevel: 'MEDIUM'
})
const fileList = ref<any[]>([])
const uploadedUrls = ref<string[]>([])
const loading = ref(false)
const result = ref<ConsultResponse | null>(null)
const weather = ref<WeatherVO | null>(null)

async function submit() {
  loading.value = true
  try {
    result.value = await consultApi.consult({
      ...form,
      imageUrls: [...uploadedUrls.value],
      inputType: uploadedUrls.value.length ? 'IMAGE' : 'TEXT'
    })
  } finally {
    loading.value = false
  }
}

async function uploadImage(options: any) {
  try {
    const uploaded = await toolApi.uploadImage(options.file as File)
    uploadedUrls.value.push(uploaded.url)
    options.onSuccess(uploaded)
    ElMessage.success('图片上传成功')
  } catch (error) {
    options.onError(error)
  }
}

function beforeUpload(file: any) {
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.error('单张图片不能超过20MB')
    return false
  }
  return true
}

function handleExceed() {
  ElMessage.warning('最多上传5张图片')
}

function handleRemove(file: any) {
  const url = file.response?.url || file.url
  if (url) {
    uploadedUrls.value = uploadedUrls.value.filter(item => item !== url)
  }
}

function onCropChange() {
  form.diseaseGuess = ''
}

function reset() {
  form.cropName = '玉米'
  form.diseaseGuess = '玉米大斑病'
  form.symptomText = ''
  form.leafLevel = 'MEDIUM'
  form.severityLevel = 'MEDIUM'
  fileList.value = []
  uploadedUrls.value = []
  result.value = null
}

async function loadWeather() {
  try {
    weather.value = await toolApi.weather(form.cropName, form.diseaseGuess)
    ElMessage.success('已获取天气窗口')
  } catch {
    // 已由拦截器提示
  }
}
</script>

<style scoped>
.card-title { font-weight: 700; }
.result { margin-top: 18px; }
.desc { margin: 16px 0; }
.quote { color: #53665b; font-size: 13px; margin-top: 4px; }
.hint { color: #8a6d3b; font-size: 12px; }
.input-tip { color: #6b7c70; font-size: 12px; line-height: 1.5; }
.upload-tip { color: #84928a; font-size: 12px; margin-top: 6px; }
.image-uploader { width: 100%; }
</style>
