<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type Ranking } from '../services/api'
import { formatRealm } from '../utils/format'
import Tabs from '../components/Tabs.vue'
import ListItem from '../components/ListItem.vue'

const rankingTypes = [
  { key: 'power', label: '战力榜' },
  { key: 'realm', label: '境界榜' },
  { key: 'wealth', label: '财富榜' },
  { key: 'exp', label: '修为榜' },
  { key: 'battle', label: '战斗榜' },
  { key: 'explore', label: '秘境榜' },
  { key: 'sect', label: '宗门榜' }
]

const activeType = ref('power')
const ranking = ref<Ranking | null>(null)
const error = ref('')
const loading = ref(false)

const entries = computed(() => ranking.value?.entries || [])

const realmLabel = (realm: string) => formatRealm(realm)

const formatTime = (value: string | null) => {
  if (!value) return '暂无'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const load = async (type = activeType.value) => {
  loading.value = true
  error.value = ''
  activeType.value = type
  try {
    ranking.value = await api.ranking(type)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '排行榜加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(() => load())
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="flex-col gap-4" style="height: 100%;">

      <div class="flex-row justify-between items-center" style="flex-shrink: 0;">
        <Tabs :tabs="rankingTypes" v-model="activeType" @update:model-value="load" :border="false" style="margin-bottom: 0;" />
        <div class="flex-col gap-1 items-end">
          <span class="text-value">{{ ranking?.title || '榜单' }}</span>
          <span class="text-label" style="font-size: 12px;">{{ loading ? '刷新中...' : `更新于 ${formatTime(ranking?.updatedAt || null)}` }}</span>
        </div>
      </div>
      <hr style="margin-top: 0; margin-bottom: 0;" />

      <div class="flex-col" style="flex: 1; overflow: hidden;">
        <div class="scroll-area text-flow">
          <ListItem v-for="entry in entries" :key="entry.playerId" style="margin-bottom: 12px;">
            <div class="flex-row items-center gap-4" style="width: 100%;">

              <!-- 排名与名字 -->
              <div class="flex-row items-center gap-3" style="width: 180px;">
                <span class="text-value" :style="entry.rank <= 3 ? 'color: var(--color-warning); font-size: 18px; font-weight: bold;' : 'color: var(--color-muted);'">
                  #{{ entry.rank }}
                </span>
                <span class="text-value">{{ entry.nickname }}</span>
              </div>

              <!-- 境界 -->
              <div class="flex-col gap-1" style="width: 120px;">
                <span class="tag tag-primary" style="align-self: flex-start;">{{ realmLabel(entry.realm) }} {{ entry.realmLevel }}层</span>
              </div>

              <!-- 核心指标 -->
              <div class="flex-col gap-1" style="flex: 1;">
                <span class="text-value" style="color: var(--color-warning);">战力 {{ entry.powerScore }}</span>
                <span v-if="entry.metricValue !== null" class="text-label" style="font-size: 12px;">{{ entry.metricLabel }}: {{ entry.metricValue }}</span>
              </div>

              <!-- 其它属性 -->
              <div class="flex-col gap-1 items-end" style="width: 120px; font-size: 12px;">
                <span class="text-label">修为: <span class="text-value">{{ entry.exp }}</span></span>
                <span class="text-label">灵石: <span class="text-value">{{ entry.spiritStone }}</span></span>
              </div>

            </div>
          </ListItem>

          <div v-if="entries.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
            {{ loading ? '正在整理榜单...' : '暂无可展示的排行数据。' }}
          </div>
        </div>
      </div>

    </div>
  </div>
</template>
