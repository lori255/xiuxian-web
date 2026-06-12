<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type Ranking } from '../services/api'
import PlayerActionName from '../components/PlayerActionName.vue'
import { useAsyncAction } from '../composables/useAsyncAction'
import { formatRealm } from '../utils/format'

const rankingTypes = [
  { key: 'power', label: '战力榜' },
  { key: 'realm', label: '境界榜' },
  { key: 'wealth', label: '财富榜' },
  { key: 'exp', label: '修为榜' },
  { key: 'battle', label: '战斗榜' },
  { key: 'explore', label: '探幽榜' },
  { key: 'sect', label: '宗门榜' },
  { key: 'tower', label: '试炼塔榜' }
]

const activeType = ref('power')
const ranking = ref<Ranking | null>(null)

const { loading, error, run } = useAsyncAction(
  (type: string) => api.ranking(type),
  { errorFallback: '排行榜加载失败' }
)

const entries = computed(() => ranking.value?.entries || [])
const activeRankingLabel = computed(() => rankingTypes.find((type) => type.key === activeType.value)?.label || '榜单')

const realmLabel = (realm: string) => formatRealm(realm)

const formatTime = (value: string | null) => {
  if (!value) return '暂无'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const load = async (type = activeType.value) => {
  activeType.value = type
  const result = await run(type)
  if (result && activeType.value === type) {
    ranking.value = result
  }
  return result
}

const changeRanking = () => load(activeType.value)

onMounted(() => load())
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="rankings-page">
      <section class="ranking-board-section">
        <div class="ranking-board-head">
          <div>
            <span class="text-label">榜单对手</span>
            <strong>{{ activeRankingLabel }}</strong>
          </div>
          <label class="ranking-type-select">
            <span class="text-label">切换榜单</span>
            <select v-model="activeType" aria-label="切换排行榜" @change="changeRanking">
              <option v-for="type in rankingTypes" :key="type.key" :value="type.key">{{ type.label }}</option>
            </select>
          </label>
          <small>{{ entries.length ? '只保留追赶需要看的核心指标' : '等待榜单刷新' }}</small>
        </div>
        <div class="scroll-area text-flow ranking-board">
          <div
            v-for="entry in entries"
            :key="entry.playerId"
            class="ranking-entry-card"
            :class="{ 'ranking-entry-card--top': entry.rank <= 3 }">
            <strong class="ranking-entry-rank">#{{ entry.rank }}</strong>
            <div class="ranking-entry-main">
              <strong>
                <PlayerActionName :player-id="entry.playerId" :nickname="entry.nickname" />
              </strong>
              <small>{{ realmLabel(entry.realm) }} {{ entry.realmLevel }}层</small>
            </div>
            <div class="ranking-entry-metric">
              <span>{{ entry.metricLabel || '战力' }}</span>
              <strong>{{ entry.metricValue ?? entry.powerScore }}</strong>
            </div>
            <div class="ranking-entry-side">
              <span>战力 {{ entry.powerScore }}</span>
              <span>修为 {{ entry.exp }}</span>
              <span>灵石 {{ entry.spiritStone }}</span>
            </div>
          </div>

          <div v-if="entries.length === 0" class="ranking-empty text-label">
            {{ loading ? '正在整理榜单...' : '暂无可展示的排行数据。' }}
          </div>
        </div>
      </section>

    </div>
  </div>
</template>
