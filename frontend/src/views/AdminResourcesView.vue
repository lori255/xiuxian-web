<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type AdminResource, type AdminResourceType } from '../services/api'
import SplitLayout from '../components/SplitLayout.vue'

const types = ref<AdminResourceType[]>([])
const resources = ref<AdminResource[]>([])
const selectedType = ref('')
const loading = ref(true)
const resourcesLoading = ref(false)
const error = ref('')

const selectedTypeInfo = computed(() => types.value.find((type) => type.type === selectedType.value) || null)

const summaryText = (resource: AdminResource) => {
  const entries = Object.entries(resource.summary || {}).filter(([, value]) => value !== null && value !== undefined && value !== '')
  if (entries.length === 0) return '无摘要'
  return entries.map(([key, value]) => `${key}: ${String(value)}`).join(' / ')
}

const loadResources = async (type: string) => {
  if (!type) return
  resourcesLoading.value = true
  error.value = ''
  try {
    resources.value = await api.adminResources(type)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '资源加载失败'
  } finally {
    resourcesLoading.value = false
  }
}

const selectType = async (type: string) => {
  selectedType.value = type
  await loadResources(type)
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    types.value = await api.adminResourceTypes()
    selectedType.value = types.value[0]?.type || ''
    await loadResources(selectedType.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '资源目录加载失败'
  } finally {
    loading.value = false
  }
}

const reload = async () => {
  loading.value = true
  error.value = ''
  try {
    types.value = await api.reloadAdminResources()
    if (!types.value.some((type) => type.type === selectedType.value)) {
      selectedType.value = types.value[0]?.type || ''
    }
    await loadResources(selectedType.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '资源重载失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <SplitLayout :error="error" narrow-title="资源目录">
    <template #aside>
      <div v-if="loading" class="state-panel state-panel--loading">
        <strong>正在读取资源类型</strong>
        <span>从数据库模板表汇总当前可配置资源。</span>
      </div>

      <div v-else class="scroll-area flex-col gap-2">
        <button
          v-for="type in types"
          :key="type.type"
          class="btn btn-spread"
          :class="selectedType === type.type ? 'btn-primary' : 'btn-ghost'"
          @click="selectType(type.type)"
        >
          <span>{{ type.name }}</span>
          <span>{{ type.enabledCount }}/{{ type.count }}</span>
        </button>
      </div>
    </template>

    <template #default>
      <div class="page-section-head">
        <div>
          <h2>{{ selectedTypeInfo?.name || '资源' }}</h2>
          <span class="text-label">只读预览，用于核对数据库种子和启用状态。</span>
        </div>
        <button class="btn btn-small btn-ghost" :disabled="loading || resourcesLoading" @click="reload">重载</button>
      </div>

      <div class="scroll-area item-list">
        <div v-if="resourcesLoading" class="state-panel">
          <strong>正在读取资源</strong>
          <span>查询 {{ selectedTypeInfo?.name || selectedType }} 列表。</span>
        </div>

        <article v-for="resource in resources" v-else :key="resource.type + resource.id" class="item-row">
          <div class="item-row__main">
            <div class="item-row__title">
              <span class="text-value">{{ resource.name }}</span>
              <span class="tag" :class="resource.enabled ? 'tag-success' : 'tag-danger'">{{ resource.enabled ? '启用' : '停用' }}</span>
            </div>
            <span class="text-label">{{ resource.code }}</span>
          </div>
          <span class="text-label">{{ summaryText(resource) }}</span>
        </article>

        <div v-if="!resourcesLoading && resources.length === 0" class="state-panel">
          <strong>暂无资源</strong>
          <span>当前类型还没有数据库记录。</span>
        </div>
      </div>
    </template>
  </SplitLayout>
</template>
