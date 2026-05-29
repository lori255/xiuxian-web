<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type Ranking } from '../services/api'
import { formatRealm } from '../utils/format'

const rankingTypes = [
  { key: 'power', label: '战力榜' },
  { key: 'realm', label: '境界榜' },
  { key: 'wealth', label: '财富榜' },
  { key: 'exp', label: '修为榜' },
  { key: 'battle', label: '战斗榜' },
  { key: 'explore', label: '秘境榜' },
  { key: 'sect', label: '宗门贡献榜' }
]

const activeType = ref('power')
const ranking = ref<Ranking | null>(null)
const error = ref('')
const loading = ref(false)

const entries = computed(() => ranking.value?.entries || [])

const realmLabel = (realm: string) => {
  return formatRealm(realm)
}

const formatTime = (value: string | null) => {
  if (!value) {
    return '暂无'
  }
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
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
  <section class="notice-bar">
    <strong>排行榜</strong>
    <span>{{ error || '战力、境界、财富、修为、战斗、秘境和宗门贡献榜每 60 秒缓存一次，关键资源变化会主动刷新。' }}</span>
  </section>

  <section class="records-layout">
    <article class="board-panel">
      <div class="panel-title">
        <h2>{{ ranking?.title || '战力榜' }}</h2>
        <span>{{ loading ? '刷新中' : `更新时间 ${formatTime(ranking?.updatedAt || null)}` }}</span>
      </div>

      <div class="tab-row">
        <button
          v-for="tab in rankingTypes"
          :key="tab.key"
          type="button"
          :class="{ active: activeType === tab.key }"
          :disabled="loading"
          @click="load(tab.key)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div v-if="entries.length" class="ranking-table">
        <div class="ranking-row ranking-head">
          <span>排名</span>
          <span>道号</span>
          <span>境界</span>
          <span>战力</span>
          <span>指标</span>
          <span>修为</span>
          <span>灵石</span>
          <span>更新</span>
        </div>
        <div v-for="entry in entries" :key="entry.playerId" class="ranking-row">
          <strong>#{{ entry.rank }}</strong>
          <span>{{ entry.nickname }}</span>
          <span>{{ realmLabel(entry.realm) }} {{ entry.realmLevel }} 层</span>
          <span>{{ entry.powerScore }}</span>
          <span>{{ entry.metricValue === null ? '-' : `${entry.metricValue} ${entry.metricLabel}` }}</span>
          <span>{{ entry.exp }}</span>
          <span>{{ entry.spiritStone }}</span>
          <time>{{ formatTime(entry.updatedAt) }}</time>
        </div>
      </div>

      <p v-else class="empty-hint">{{ loading ? '正在整理榜单。' : '暂无可展示的排行数据。' }}</p>
    </article>
  </section>
</template>
