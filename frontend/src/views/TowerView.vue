<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Gift, RotateCcw, Swords, Sword, Trophy } from '@lucide/vue'
import { api, type TowerRankingEntry, type TowerStatus } from '../services/api'
import PlayerActionName from '../components/PlayerActionName.vue'
import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'

const router = useRouter()

const status = ref<TowerStatus | null>(null)
const ranking = ref<TowerRankingEntry[]>([])
const loading = ref(false)
const acting = ref('')
const error = ref('')
const messages = ref<string[]>([])

const progress = computed(() => status.value?.progress || null)
const highestFloor = computed(() => progress.value?.highestFloor || 0)
const nextFloor = computed(() => status.value?.nextFloor || 1)
const weeklyAuxiliary = computed(() => status.value?.weeklyAuxiliaryEstimate || 0)
const canSweep = computed(() => Boolean(status.value && !progress.value?.sweepUsed && status.value.sweepTargetFloor > highestFloor.value))
const canClaimWeekly = computed(() => Boolean(status.value && !progress.value?.weeklyRewardClaimed && weeklyAuxiliary.value > 0))
const towerPace = computed(() => {
  if (highestFloor.value >= 25) return '筑基争锋'
  if (highestFloor.value >= 10) return '稳步登临'
  return '初试心魔'
})

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [statusData, rankingData] = await Promise.all([
      api.towerStatus(),
      api.towerRanking()
    ])
    status.value = statusData
    ranking.value = rankingData
  } catch (err) {
    error.value = err instanceof Error ? err.message : '试炼塔加载失败'
  } finally {
    loading.value = false
  }
}

const runAction = async (key: string, action: () => Promise<unknown>) => {
  if (acting.value) return
  acting.value = key
  error.value = ''
  messages.value = []
  try {
    const result = await action()
    if (key === 'challenge' && result && typeof result === 'object' && 'messages' in result) {
      messages.value = (result as { messages: string[] }).messages
    }
    if (key === 'claim' && result && typeof result === 'object' && 'messages' in result) {
      messages.value = (result as { messages: string[] }).messages
    }
    await load()
    emitXiuxianEvent(xiuxianEvents.inventoryUpdated)
    emitXiuxianEvent(xiuxianEvents.playerUpdated)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '操作失败'
  } finally {
    acting.value = ''
  }
}

const challenge = () => runAction('challenge', () => api.towerChallenge())
const sweep = () => runAction('sweep', () => api.towerSweep())
const claimWeekly = () => runAction('claim', () => api.towerClaimWeekly())

// 进入战斗：手动出招的真实回合制。sourceId 形如 "2026-W24:3"，由后端按层数缩放守关敌人。
const enterBattle = () => {
  if (acting.value) return
  const floor = nextFloor.value
  const sourceId = `${progress.value?.weekKey || ''}:${floor}`
  router.push({
    path: '/battle',
    query: { sourceType: 'TOWER', sourceId, sourceName: `心魔塔·第 ${floor} 层` }
  })
}

onMounted(load)
</script>

<template>
  <div class="view-container tower-page">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <section class="tower-head">
      <div>
        <span class="text-label">心魔试炼</span>
        <h1>试炼塔</h1>
        <p>每周同卷爬层，扫荡与周结算产出灵纹辅料。</p>
      </div>
      <div class="tower-head__stats">
        <span><strong>{{ highestFloor }}</strong>最高层</span>
        <span><strong>{{ nextFloor }}</strong>下层</span>
        <span><strong>{{ weeklyAuxiliary }}</strong>周辅料</span>
      </div>
    </section>

    <section class="tower-action-band">
      <div class="tower-progress-panel">
        <span class="text-label">{{ progress?.weekKey || '本周' }}</span>
        <strong>{{ towerPace }}</strong>
        <small>扫荡目标 {{ status?.sweepTargetFloor || 0 }} 层 · 上周最高 {{ progress?.previousHighestFloor || 0 }} 层</small>
      </div>
      <div class="tower-actions">
        <button class="btn btn-primary" type="button" :disabled="loading || Boolean(acting)" @click="challenge">
          <Swords :size="16" />
          {{ acting === 'challenge' ? '推演中' : `一键速结 ${nextFloor} 层` }}
        </button>
        <button class="btn btn-secondary" type="button" :disabled="loading || Boolean(acting)" @click="enterBattle">
          <Sword :size="16" />
          进入战斗
        </button>
        <button class="btn btn-ghost" type="button" :disabled="!canSweep || Boolean(acting)" @click="sweep">
          <RotateCcw :size="16" />
          {{ progress?.sweepUsed ? '已扫荡' : '扫荡' }}
        </button>
        <button class="btn btn-ghost" type="button" :disabled="!canClaimWeekly || Boolean(acting)" @click="claimWeekly">
          <Gift :size="16" />
          {{ progress?.weeklyRewardClaimed ? '已领取' : '周奖励' }}
        </button>
      </div>
    </section>

    <div v-if="messages.length" class="tower-message-log">
      <span v-for="message in messages" :key="message">{{ message }}</span>
    </div>

    <div class="tower-grid">
      <section class="tower-section">
        <div class="section-head">
          <span class="text-label">本周词条</span>
          <strong>全服一致</strong>
        </div>
        <div class="modifier-list">
          <article v-for="modifier in status?.modifiers || []" :key="modifier.code" class="modifier-row">
            <strong>{{ modifier.name }}</strong>
            <small>{{ modifier.description }}</small>
          </article>
          <div v-if="!loading && !status?.modifiers.length" class="empty-state">暂无词条</div>
        </div>
      </section>

      <section class="tower-section">
        <div class="section-head">
          <span class="text-label">登塔榜</span>
          <strong><Trophy :size="16" /> 本周最高层</strong>
        </div>
        <div class="ranking-list">
          <article v-for="entry in ranking" :key="entry.playerId" class="ranking-row">
            <span class="ranking-rank">#{{ entry.rank }}</span>
            <div>
              <strong><PlayerActionName :player-id="Number(entry.playerId)" :nickname="entry.nickname" /></strong>
              <small>{{ entry.updatedAt || '暂无时间' }}</small>
            </div>
            <b>{{ entry.highestFloor }} 层</b>
          </article>
          <div v-if="!loading && ranking.length === 0" class="empty-state">暂无登塔记录</div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.tower-page {
  display: grid;
  gap: 16px;
}

.tower-head,
.tower-action-band,
.tower-section {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.tower-head {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: end;
  gap: 16px;
  padding: 18px;
}

.tower-head h1 {
  margin: 4px 0 6px;
  font-size: clamp(28px, 5vw, 44px);
}

.tower-head p {
  margin: 0;
  color: var(--color-muted);
}

.tower-head__stats,
.tower-actions,
.tower-message-log {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tower-head__stats span {
  display: grid;
  min-width: 82px;
  gap: 2px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  color: var(--color-muted);
  font-size: 12px;
}

.tower-head__stats strong {
  color: var(--color-text);
  font-size: 22px;
}

.tower-action-band {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 14px;
}

.tower-progress-panel {
  display: grid;
  min-width: 0;
  gap: 3px;
}

.tower-progress-panel strong {
  font-size: 18px;
}

.tower-progress-panel small {
  color: var(--color-muted);
}

.tower-message-log {
  padding: 10px 12px;
  border: 1px solid color-mix(in srgb, var(--color-success) 30%, var(--color-border));
  border-radius: 8px;
  background: color-mix(in srgb, var(--color-success) 8%, var(--color-surface));
}

.tower-message-log span {
  color: var(--color-text);
  font-size: 13px;
}

.tower-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(280px, 0.8fr);
  gap: 16px;
}

.tower-section {
  display: grid;
  gap: 12px;
  padding: 14px;
}

.section-head,
.ranking-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-head strong {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.modifier-list,
.ranking-list {
  display: grid;
  gap: 8px;
}

.modifier-row,
.ranking-row {
  min-height: 64px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-bg);
}

.modifier-row {
  display: grid;
  gap: 4px;
}

.modifier-row small,
.ranking-row small,
.empty-state {
  color: var(--color-muted);
  font-size: 12px;
}

.ranking-rank {
  width: 42px;
  color: var(--color-warning);
  font-weight: 700;
}

.ranking-row > div {
  min-width: 0;
  flex: 1;
}

.ranking-row b {
  white-space: nowrap;
}

@media (max-width: 760px) {
  .tower-head,
  .tower-action-band,
  .tower-grid {
    grid-template-columns: 1fr;
  }

  .tower-actions .btn {
    flex: 1 1 140px;
  }
}
</style>
