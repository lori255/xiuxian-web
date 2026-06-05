<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Activity, Award, Clock, HelpCircle, RefreshCcw, Shield, Skull, Swords } from '@lucide/vue'
import { RouterLink } from 'vue-router'
import { api, type WorldBossCurrent } from '../services/api'
import { addXiuxianEventListener, emitXiuxianEvent, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatRealm, formatRewardJson } from '../utils/format'

const boss = ref<WorldBossCurrent | null>(null)
const loading = ref(false)
const attacking = ref(false)
const claiming = ref(false)
const error = ref('')
const notice = ref('')
const cooldownSeconds = ref(0)
const tierHelpOpen = ref(false)
let timer: number | undefined

const hpPercent = computed(() => {
  const current = boss.value
  if (!current || current.maxHp <= 0) return 0
  return Math.max(0, Math.min(100, (current.remainingHp / current.maxHp) * 100))
})
const myDamagePercent = computed(() => {
  const current = boss.value
  if (!current || current.maxHp <= 0) return 0
  return Math.max(0, Math.min(100, (current.myDamage / current.maxHp) * 100))
})
const defeated = computed(() => boss.value?.status === 'DEFEATED')
const expired = computed(() => boss.value?.status === 'EXPIRED')
const dailyLimitReached = computed(() => Boolean(boss.value && boss.value.dailyAttackCount >= boss.value.dailyAttackLimit))
const canAttack = computed(() => Boolean(boss.value && boss.value.status === 'ACTIVE' && cooldownSeconds.value <= 0 && !dailyLimitReached.value && !attacking.value))
const canClaim = computed(() => Boolean(boss.value?.bestEligibleTier && !boss.value.rewardClaimed && !claiming.value))
const statusText = computed(() => {
  if (!boss.value) return '观测中'
  if (boss.value.status === 'ACTIVE') return '可攻伐'
  if (boss.value.status === 'DEFEATED') return '已击退'
  return '已散去'
})
const bestTierText = computed(() => {
  if (!boss.value) return '暂无'
  if (boss.value.rewardClaimed) return boss.value.claimedTier || '已领取'
  return boss.value.bestEligibleTier ? boss.value.bestEligibleTier.label : '未达档'
})
const attackButtonText = computed(() => {
  if (attacking.value) return '攻伐中'
  if (defeated.value) return '已击退'
  if (expired.value) return '已结束'
  if (dailyLimitReached.value) return '今日次数已尽'
  if (cooldownSeconds.value > 0) return `调息 ${cooldownSeconds.value}s`
  return '攻伐一次'
})
const claimButtonText = computed(() => {
  if (claiming.value) return '领取中'
  if (boss.value?.rewardClaimed) return '已领取'
  if (!boss.value?.bestEligibleTier) return '未达贡献档'
  return `领取${boss.value.bestEligibleTier.label}档`
})

const formatNumber = (value: number) => new Intl.NumberFormat('zh-CN').format(Math.round(value || 0))
const formatPercent = (value: number) => `${Math.max(0, value).toFixed(value >= 10 ? 1 : 2)}%`
const formatTime = (value: string | null) => {
  if (!value) return ''
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}
const syncCooldown = (nextBoss: WorldBossCurrent) => {
  cooldownSeconds.value = Math.max(0, Math.ceil(nextBoss.nextAttackAvailableInSeconds || 0))
}

const load = async (silent = false) => {
  if (loading.value && !silent) return
  loading.value = true
  if (!silent) {
    error.value = ''
    notice.value = ''
  }
  try {
    const next = await api.currentWorldBoss()
    boss.value = next
    syncCooldown(next)
    if (!silent) tierHelpOpen.value = false
  } catch (err) {
    if (!silent) error.value = err instanceof Error ? err.message : '世界 Boss 状态获取失败'
  } finally {
    loading.value = false
  }
}

const attack = async () => {
  const current = boss.value
  if (!current || !canAttack.value) return
  attacking.value = true
  error.value = ''
  notice.value = ''
  try {
    const result = await api.attackWorldBoss(current.spawnId)
    boss.value = result.boss
    syncCooldown(result.boss)
    notice.value = `本次造成 ${formatNumber(result.damage)} 点伤害，累计贡献 ${formatNumber(result.boss.myDamage)}。`
    emitXiuxianEvent(xiuxianEvents.worldBossUpdated)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '攻伐失败'
    await load(true)
  } finally {
    attacking.value = false
  }
}

const claim = async () => {
  const current = boss.value
  if (!current || !canClaim.value) return
  claiming.value = true
  error.value = ''
  notice.value = ''
  try {
    const result = await api.claimWorldBoss(current.spawnId)
    boss.value = result.boss
    syncCooldown(result.boss)
    notice.value = result.reward.messages.length ? result.reward.messages.join('，') : `已领取${result.tierLabel}档贡献奖励。`
    emitXiuxianEvent(xiuxianEvents.playerUpdated)
    emitXiuxianEvent(xiuxianEvents.inventoryUpdated)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '领取失败'
    await load(true)
  } finally {
    claiming.value = false
  }
}

const handleWorldBossUpdated = () => {
  void load(true)
}

const refresh = () => {
  void load()
}

const toggleTierHelp = () => {
  tierHelpOpen.value = !tierHelpOpen.value
}

onMounted(() => {
  void load()
  timer = window.setInterval(() => {
    if (cooldownSeconds.value > 0) cooldownSeconds.value -= 1
  }, 1000)
  addXiuxianEventListener(xiuxianEvents.worldBossUpdated, handleWorldBossUpdated)
})

onBeforeUnmount(() => {
  if (timer !== undefined) window.clearInterval(timer)
  removeXiuxianEventListener(xiuxianEvents.worldBossUpdated, handleWorldBossUpdated)
})
</script>

<template>
  <div class="world-boss-page">
    <section class="world-boss-hero">
      <div class="world-boss-hero__main">
        <span class="text-label">大千异动</span>
        <h2>{{ boss?.name || '世界Boss' }}</h2>
        <p>{{ boss ? `${formatRealm(boss.realm)} · ${statusText} · 截止 ${formatTime(boss.endsAt)}` : '正在观测世界灵潮。' }}</p>
      </div>
      <div class="world-boss-hero__actions">
        <RouterLink class="btn btn-small btn-ghost" to="/world">返回地标</RouterLink>
        <button class="btn btn-small btn-ghost" type="button" :disabled="loading" @click="refresh">
          <RefreshCcw :size="14" />
          {{ loading ? '刷新中' : '刷新' }}
        </button>
        <button
          class="icon-button tier-help-trigger"
          type="button"
          title="查看贡献档"
          aria-label="查看贡献档"
          :aria-expanded="tierHelpOpen"
          @click="toggleTierHelp"
        >
          <HelpCircle :size="17" />
        </button>
        <div v-if="boss && tierHelpOpen" class="tier-popover">
          <header>
            <span class="text-label">贡献档</span>
            <strong>{{ bestTierText }}</strong>
          </header>
          <div class="tier-popover__list">
            <div v-for="tier in boss.rewardTiers" :key="tier.code" class="tier-popover__row" :class="{ eligible: tier.eligible }">
              <div>
                <strong>{{ tier.label }}</strong>
                <span>{{ tier.minPercent > 0 ? `${tier.minPercent}%` : formatNumber(tier.minDamage) }}</span>
              </div>
              <small>{{ formatRewardJson(tier.rewardJson, '无奖励') }}</small>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div v-if="error" class="error-banner">{{ error }}</div>
    <div v-if="notice" class="info-banner">{{ notice }}</div>

    <section v-if="boss" class="boss-grid">
      <article class="boss-panel boss-panel--primary">
        <header class="panel-title">
          <span><Skull :size="18" /> Boss气血</span>
          <strong>{{ statusText }}</strong>
        </header>
        <div class="boss-health">
          <div class="boss-health__bar">
            <span :style="{ width: `${hpPercent}%` }"></span>
          </div>
          <div class="boss-health__meta">
            <strong>{{ formatNumber(boss.remainingHp) }} / {{ formatNumber(boss.maxHp) }}</strong>
            <span>剩余 {{ formatPercent(hpPercent) }}</span>
          </div>
        </div>
        <div class="boss-stats">
          <span><Activity :size="16" /> 我的贡献 {{ formatNumber(boss.myDamage) }}</span>
          <span><Swords :size="16" /> 攻伐 {{ boss.myAttackCount }} 次</span>
          <span><Shield :size="16" /> 今日 {{ boss.dailyAttackCount }}/{{ boss.dailyAttackLimit }}</span>
          <span><Clock :size="16" /> 冷却 {{ boss.attackCooldownSeconds }} 秒</span>
        </div>
        <div class="my-progress">
          <div class="my-progress__bar">
            <span :style="{ width: `${myDamagePercent}%` }"></span>
          </div>
          <span>我的伤害占比 {{ formatPercent(myDamagePercent) }}</span>
        </div>
        <div class="boss-actions">
          <button class="btn btn-primary" type="button" :disabled="!canAttack" @click="attack">
            <Swords :size="16" />
            {{ attackButtonText }}
          </button>
          <button class="btn btn-secondary" type="button" :disabled="!canClaim" @click="claim">
            <Award :size="16" />
            {{ claimButtonText }}
          </button>
        </div>
      </article>

      <article class="boss-panel">
        <header class="panel-title">
          <span><Shield :size="18" /> 贡献榜</span>
          <strong>仅展示伤害，不按排名发奖</strong>
        </header>
        <div class="contribution-list">
          <div v-if="boss.topContributions.length === 0" class="empty-state">暂无修士造成贡献伤害。</div>
          <div v-for="(entry, index) in boss.topContributions" :key="`${entry.playerId}-${index}`" class="contribution-row">
            <span class="rank-no">{{ index + 1 }}</span>
            <div>
              <strong>{{ entry.nickname }}</strong>
              <small>{{ entry.attackCount }} 次攻伐 · {{ formatTime(entry.lastAttackAt) || '刚刚' }}</small>
            </div>
            <span>{{ formatNumber(entry.damage) }} / {{ formatPercent(entry.damagePercent) }}</span>
          </div>
        </div>
      </article>
    </section>

    <section v-else class="boss-panel">
      <div class="empty-state">{{ loading ? '正在观测世界 Boss...' : '暂无世界 Boss 数据' }}</div>
    </section>
  </div>
</template>

<style scoped>
.world-boss-page {
  display: grid;
  gap: 12px;
}

.world-boss-hero {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  padding: 14px 16px;
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  border-radius: 8px;
}

.world-boss-hero__main h2 {
  margin: 2px 0 4px;
  font-size: 24px;
}

.world-boss-hero__main p {
  margin: 0;
  color: var(--color-muted);
}

.world-boss-hero__actions,
.boss-actions,
.boss-stats {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}

.world-boss-hero__actions {
  position: relative;
}

.tier-help-trigger {
  width: 32px;
  height: 32px;
}

.tier-popover {
  position: absolute;
  z-index: 20;
  top: 38px;
  right: 0;
  display: grid;
  gap: 10px;
  width: min(420px, calc(100vw - 32px));
  max-height: min(520px, calc(100vh - 140px));
  overflow-y: auto;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
  box-shadow: 0 18px 44px rgba(0, 0, 0, .16);
}

.tier-popover header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.tier-popover__list {
  display: grid;
  gap: 8px;
}

.tier-popover__row {
  display: grid;
  grid-template-columns: minmax(86px, .4fr) minmax(0, 1fr);
  gap: 8px;
  padding: 9px 10px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-surface-muted);
}

.tier-popover__row.eligible {
  border-color: rgba(22, 163, 74, .45);
  background: rgba(22, 163, 74, .08);
}

.tier-popover__row span,
.tier-popover__row small {
  display: block;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.4;
}

.boss-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(320px, .82fr);
  gap: 12px;
}

.boss-panel {
  display: grid;
  gap: 12px;
  padding: 14px;
  border: 1px solid var(--color-border);
  background: var(--color-surface);
  border-radius: 8px;
}

.panel-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.panel-title span,
.boss-stats span {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.panel-title strong {
  color: var(--color-muted);
  font-size: 13px;
}

.boss-health,
.my-progress {
  display: grid;
  gap: 8px;
}

.boss-health__bar,
.my-progress__bar {
  height: 14px;
  overflow: hidden;
  border-radius: 999px;
  background: var(--color-surface-muted);
  border: 1px solid var(--color-border);
}

.boss-health__bar span,
.my-progress__bar span {
  display: block;
  height: 100%;
  transition: width .25s ease;
}

.boss-health__bar span {
  background: linear-gradient(90deg, #dc2626, #f59e0b);
}

.my-progress__bar {
  height: 8px;
}

.my-progress__bar span {
  background: linear-gradient(90deg, #2563eb, #16a34a);
}

.boss-health__meta,
.my-progress {
  color: var(--color-muted);
}

.boss-health__meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.boss-stats {
  color: var(--color-muted);
  font-size: 13px;
}

.contribution-list {
  display: grid;
  gap: 8px;
}

.contribution-row {
  display: grid;
  gap: 8px;
  padding: 10px;
  border: 1px solid var(--color-border);
  background: var(--color-surface-muted);
  border-radius: 8px;
}

.contribution-row small {
  display: block;
  color: var(--color-muted);
}

.contribution-row {
  grid-template-columns: 32px minmax(0, 1fr) auto;
  align-items: center;
}

.rank-no {
  width: 28px;
  height: 28px;
  display: inline-grid;
  place-items: center;
  border-radius: 999px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  font-weight: 700;
}

.empty-state {
  color: var(--color-muted);
  padding: 16px;
  text-align: center;
}

@media (max-width: 860px) {
  .world-boss-hero,
  .boss-health__meta {
    flex-direction: column;
  }

  .world-boss-hero__actions {
    align-self: stretch;
  }

  .tier-popover {
    left: 0;
    right: auto;
    width: min(100%, calc(100vw - 32px));
  }

  .boss-grid,
  .tier-popover__row,
  .contribution-row {
    grid-template-columns: 1fr;
  }

  .contribution-row {
    align-items: start;
  }
}
</style>
