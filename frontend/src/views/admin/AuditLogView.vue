<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api, type AdminAuditLog } from '../../services/api'

const logs = ref<AdminAuditLog[]>([])
const loading = ref(false)
const error = ref('')
const page = ref(1)
const pages = ref(1)
const operationType = ref('')

const operationOptions = [
  { value: '', label: '全部操作' },
  { value: 'PUBLISH_CONFIG', label: '配置发布' },
  { value: 'ROLLBACK_CONFIG', label: '配置回滚' },
  { value: 'CREATE_CONFIG', label: '配置新增' },
  { value: 'UPDATE_CONFIG', label: '配置编辑' },
  { value: 'TOGGLE_CONFIG', label: '启用/禁用' },
  { value: 'SAVE_DRAFT', label: '保存草稿' },
  { value: 'GRANT_REWARD', label: 'GM 发奖' },
  { value: 'BAN_PLAYER', label: '封禁玩家' },
  { value: 'UNBAN_PLAYER', label: '解封玩家' }
]

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const result = await api.adminAuditLogs({ page: page.value, size: 20, operationType: operationType.value || undefined })
    logs.value = result.records
    pages.value = result.pages
  } catch (err) {
    error.value = err instanceof Error ? err.message : '审计日志加载失败'
  } finally {
    loading.value = false
  }
}

const changeFilter = () => {
  page.value = 1
  load()
}

const prev = () => {
  if (page.value > 1) {
    page.value--
    load()
  }
}

const next = () => {
  if (page.value < pages.value) {
    page.value++
    load()
  }
}

onMounted(load)
</script>

<template>
  <div class="audit-view text-flow">
    <div class="page-section-head">
      <div>
        <h2>审计日志</h2>
        <span class="text-label">所有后台高风险写操作的完整记录。</span>
      </div>
      <select v-model="operationType" class="audit-filter" @change="changeFilter">
        <option v-for="opt in operationOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
      </select>
    </div>

    <div v-if="error" class="state-panel state-panel--loading"><strong>{{ error }}</strong></div>
    <div v-else-if="loading" class="state-panel"><strong>加载中</strong></div>
    <div v-else class="flex-col gap-2">
      <article v-for="log in logs" :key="log.id" class="item-row">
        <div class="item-row__main">
          <div class="item-row__title">
            <span class="text-value">{{ log.operationType }}</span>
            <span class="tag" :class="log.result === 'SUCCESS' ? 'tag-success' : 'tag-danger'">{{ log.result }}</span>
          </div>
          <span class="text-label">目标: {{ log.targetType }}{{ log.targetCode ? ' / ' + log.targetCode : '' }}{{ log.targetId ? ' #' + log.targetId : '' }}</span>
          <span class="text-label">操作者: {{ log.adminUserId }} · IP: {{ log.ipAddress || '-' }} · {{ log.createdAt }}</span>
          <span v-if="log.requestSummary" class="text-label">说明: {{ log.requestSummary }}</span>
          <span v-if="log.errorMessage" class="text-label">失败原因: {{ log.errorMessage }}</span>
        </div>
      </article>
      <div v-if="logs.length === 0" class="state-panel"><strong>暂无审计记录</strong></div>
    </div>

    <div class="flex-row gap-2 justify-center items-center" style="margin-top: 16px;">
      <button class="btn btn-small btn-ghost" :disabled="page <= 1" @click="prev">上一页</button>
      <span class="text-label">第 {{ page }} / {{ pages }} 页</span>
      <button class="btn btn-small btn-ghost" :disabled="page >= pages" @click="next">下一页</button>
    </div>
  </div>
</template>

<style scoped>
.audit-filter {
  padding: 6px 10px;
  border: 1px solid var(--border-color, #ccc);
  border-radius: 4px;
}
</style>
