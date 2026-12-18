<template>
  <el-row :gutter="16">
    <el-col :span="9">
      <el-card>
        <template #header>
          <div class="card-header">
            <span class="card-title">人工工单</span>
            <el-button size="small" @click="load">刷新</el-button>
          </div>
        </template>

        <div
          v-for="ticket in tickets"
          :key="ticket.id"
          class="ticket-item"
          :class="{ active: ticket.id === selectedId }"
          @click="selectTicket(ticket.id)"
        >
          <div class="ticket-head">
            <strong>{{ ticket.farmerName }}</strong>
            <el-tag :type="statusType(ticket.status)" size="small">{{ statusLabel(ticket.status) }}</el-tag>
          </div>
          <div class="ticket-line">{{ ticket.crop || '作物未填' }} / {{ ticket.disease || '病害未明确' }}</div>
          <div class="ticket-muted">{{ ticket.reason }}</div>
          <div class="ticket-foot">
            <span>{{ ticket.createTime }}</span>
            <span>{{ ticket.messageCount }} 条沟通</span>
          </div>
        </div>

        <el-empty v-if="tickets.length === 0" description="暂无人工工单" />
      </el-card>
    </el-col>

    <el-col :span="15">
      <el-card v-if="detail">
        <template #header>
          <div class="card-header">
            <span class="card-title">工单 #{{ detail.ticket.id }}</span>
            <el-tag :type="statusType(detail.ticket.status)" size="small">
              {{ statusLabel(detail.ticket.status) }}
            </el-tag>
          </div>
        </template>

        <el-descriptions :column="2" border>
          <el-descriptions-item label="农户">{{ detail.ticket.farmerName }}</el-descriptions-item>
          <el-descriptions-item label="咨询轨迹">{{ detail.ticket.traceId }}</el-descriptions-item>
          <el-descriptions-item label="作物">{{ detail.ticket.crop || '未填' }}</el-descriptions-item>
          <el-descriptions-item label="病害">{{ detail.ticket.disease || '未明确' }}</el-descriptions-item>
          <el-descriptions-item label="症状描述" :span="2">{{ detail.ticket.symptom || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="转人工原因" :span="2">{{ detail.ticket.reason }}</el-descriptions-item>
          <el-descriptions-item label="日程轨迹">{{ detail.ticket.calendarTrace }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.ticket.createTime }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">沟通记录</el-divider>
        <div class="message-list">
          <div
            v-for="message in detail.messages"
            :key="message.id || `${message.type}-${message.createTime}`"
            class="message"
            :class="{ mine: message.senderRole !== 'FARMER' }"
          >
            <div class="message-head">
              <strong>{{ message.senderName }}</strong>
              <span>{{ roleLabel(message.senderRole) }}</span>
              <time>{{ message.createTime }}</time>
            </div>
            <div class="message-content">{{ message.content }}</div>
            <el-button
              v-if="message.prescriptionId"
              link
              type="primary"
              @click="openPrescription(message.prescriptionId)"
            >
              查看处方 #{{ message.prescriptionId }}
            </el-button>
          </div>
          <el-empty v-if="detail.messages.length === 0" description="暂无沟通记录" :image-size="60" />
        </div>

        <el-divider content-position="left">发送回复</el-divider>
        <el-input
          v-model="replyContent"
          type="textarea"
          :rows="3"
          placeholder="农技员可填写诊断建议；农户可补充症状或照片说明"
        />
        <div class="actions">
          <el-button type="primary" :loading="replying" @click="sendReply">发送回复</el-button>
        </div>

        <template v-if="canHandle">
          <el-divider content-position="left">人工开方</el-divider>
          <el-alert
            v-if="detail.ticket.status === 'RESOLVED'"
            type="success"
            show-icon
            :closable="false"
            title="该工单已开具处方，可在处方列表中查看"
          />
          <el-form v-else :model="prescriptionForm" label-width="90px">
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="病害名">
                  <el-input v-model="prescriptionForm.diseaseName" placeholder="如：高粱丝黑穗病" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="药剂">
                  <el-input v-model="prescriptionForm.agentName" placeholder="如：戊唑醇" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="剂型">
                  <el-input v-model="prescriptionForm.formulation" placeholder="如：25%悬浮剂" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="浓度/倍数">
                  <el-input v-model="prescriptionForm.concentration" placeholder="如：1500倍液" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="亩用量">
                  <el-input v-model="prescriptionForm.dosagePerMu" placeholder="如：30-40毫升/亩" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="施药窗口">
                  <el-input v-model="prescriptionForm.applicationWindow" placeholder="如：发病初期晴天下午" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="注意事项">
              <el-input v-model="prescriptionForm.precautions" type="textarea" :rows="2" />
            </el-form-item>
            <el-form-item>
              <el-button type="success" :loading="prescribing" @click="createPrescription">开具处方并通知农户</el-button>
            </el-form-item>
          </el-form>
        </template>
      </el-card>

      <el-card v-else>
        <el-empty description="请选择一个人工工单" />
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { handoffApi, type HandoffDetail, type HandoffTicket } from '@/api/handoff'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()
const canHandle = computed(() => user.hasPermission('handoff:handle'))

const tickets = ref<HandoffTicket[]>([])
const detail = ref<HandoffDetail | null>(null)
const selectedId = ref<number | null>(null)
const replyContent = ref('')
const replying = ref(false)
const prescribing = ref(false)

const prescriptionForm = reactive({
  diseaseName: '',
  agentName: '',
  formulation: '',
  concentration: '',
  dosagePerMu: '',
  applicationWindow: '',
  precautions: ''
})

async function load() {
  tickets.value = await handoffApi.list()
}

async function selectTicket(id: number) {
  selectedId.value = id
  detail.value = await handoffApi.detail(id)
  replyContent.value = ''
  prescriptionForm.diseaseName = detail.value.ticket.disease || ''
  prescriptionForm.agentName = ''
  prescriptionForm.formulation = ''
  prescriptionForm.concentration = ''
  prescriptionForm.dosagePerMu = ''
  prescriptionForm.applicationWindow = ''
  prescriptionForm.precautions = ''
}

async function sendReply() {
  if (!selectedId.value) return
  const content = replyContent.value.trim()
  if (!content) {
    ElMessage.warning('请先填写回复内容')
    return
  }
  replying.value = true
  try {
    await handoffApi.reply(selectedId.value, content)
    replyContent.value = ''
    ElMessage.success('回复已发送')
    await Promise.all([selectTicket(selectedId.value), load()])
  } finally {
    replying.value = false
  }
}

async function createPrescription() {
  if (!selectedId.value) return
  if (!prescriptionForm.diseaseName.trim() || !prescriptionForm.agentName.trim()) {
    ElMessage.warning('病害名和药剂不能为空')
    return
  }
  prescribing.value = true
  try {
    const prescription = await handoffApi.createPrescription(selectedId.value, { ...prescriptionForm })
    ElMessage.success('处方已生成，农户可在“我的处方”查看')
    await Promise.all([selectTicket(selectedId.value), load()])
    router.push(`/prescriptions/${prescription.id}`)
  } finally {
    prescribing.value = false
  }
}

function openPrescription(id: number) {
  router.push(`/prescriptions/${id}`)
}

function statusLabel(status: string) {
  if (status === 'ESCALATED') return '待处理'
  if (status === 'PROCESSING') return '沟通中'
  if (status === 'RESOLVED') return '已开方'
  return status
}

function statusType(status: string) {
  if (status === 'ESCALATED') return 'warning'
  if (status === 'PROCESSING') return 'primary'
  if (status === 'RESOLVED') return 'success'
  return 'info'
}

function roleLabel(role: string) {
  const map: Record<string, string> = {
    FARMER: '农户',
    AGRONOMIST: '农技员',
    ADMIN: '管理员'
  }
  return map[role] || role
}

onMounted(async () => {
  await load()
  if (tickets.value.length > 0) {
    await selectTicket(tickets.value[0].id)
  }
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { font-weight: 700; }
.ticket-item { padding: 12px; border: 1px solid #e4e9e5; border-radius: 6px; margin-bottom: 10px; cursor: pointer; background: #fff; }
.ticket-item.active { border-color: #2f7d52; background: #f1f8f3; }
.ticket-head { display: flex; justify-content: space-between; align-items: center; }
.ticket-line { margin-top: 8px; font-size: 14px; }
.ticket-muted { color: #6b7c70; font-size: 12px; margin-top: 4px; }
.ticket-foot { display: flex; justify-content: space-between; color: #98a49c; font-size: 12px; margin-top: 8px; }
.message-list { max-height: 320px; overflow-y: auto; }
.message { padding: 10px 12px; border-radius: 6px; background: #f4f8f5; margin-bottom: 10px; }
.message.mine { background: #edf5ef; }
.message-head { display: flex; gap: 10px; align-items: center; font-size: 12px; color: #5f7066; }
.message-head time { margin-left: auto; }
.message-content { margin-top: 6px; line-height: 1.6; white-space: pre-wrap; }
.actions { display: flex; justify-content: flex-end; margin-top: 10px; }
</style>
