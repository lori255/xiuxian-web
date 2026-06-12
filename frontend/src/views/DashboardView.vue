<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  api,
  authStore,
  type CultivationStatus,
  type FacilityOverview,
  type GameObjective,
  type LongTaskList,
  type PlayerLongTask,
  type PlayerProfile,
  type SkyPhenomenonToday,
  type TimelineRecord,
  type WorldChronicle,
  type WorldState
} from '../services/api'
import { usePlayerStore } from '../stores/player'
import {
  addXiuxianEventListener,
  emitXiuxianEvent,
  removeXiuxianEventListener,
  xiuxianEvents
} from '../utils/events'
import { formatRealmWithLevel, formatSpiritRoot } from '../utils/format'
import Modal from '../components/Modal.vue'
import InfoRow from '../components/InfoRow.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'

const router = useRouter()
const emit = defineEmits<{ 'profile-updated': [player: PlayerProfile] }>()
const playerStore = usePlayerStore()
const player = playerStore.player
const goals = playerStore.todayGoals

const cultivation = ref<CultivationStatus | null>(null)
const worldState = ref<WorldState | null>(null)
const skyPhenomenon = ref<SkyPhenomenonToday | null>(null)
const facilityOverview = ref<FacilityOverview | null>(null)
const longTasks = ref<LongTaskList>({ templates: [], tasks: [] })
const chronicles = ref<WorldChronicle[]>([])
const objectives = ref<GameObjective[]>([])
const error = ref('')
const notice = ref('')
const isLoading = ref(false)
const actingLongTaskId = ref('')
const breakthroughResult = ref<{ success: boolean; event: string; narrative: string[] } | null>(null)
const showOfflinePreview = ref(false)
let refreshQueued = false

/* ── 计算属性 ── */
const progress = computed(() => {
  if (!player.value || player.value.nextBreakthroughExp <= 0) return 0
  return Math.min(100, Math.round((player.value.exp / player.value.nextBreakthroughExp) * 100))
})

const inCultivation = computed(() => Boolean(cultivation.value?.inCultivation))
const inRest = computed(() => Boolean(player.value?.cultivationStatus === 'RESTING'))
const breakthroughMaterials = computed(() => cultivation.value?.breakthroughMaterials || [])
const missingMaterials = computed(() => breakthroughMaterials.value.filter(m => !m.sufficient))
const breakthroughReady = computed(() => missingMaterials.value.length === 0 && !inCultivation.value && !inRest.value)

const facilities = computed(() => facilityOverview.value?.facilities || [])
const unlockedFacilities = computed(() => facilities.value.filter(f => f.unlocked))
const activeLongTasks = computed(() => longTasks.value.tasks.filter(t => t.status === 'RUNNING' || t.status === 'READY'))
const readyLongTasks = computed(() => activeLongTasks.value.filter(t => t.status === 'READY'))

const claimableGoals = computed(() => goals.value?.tasks.filter(t => t.completed && !t.claimed) || [])
const primaryObjective = computed(() => objectives.value[0] || null)
const sideGoal = computed(() => {
  const tasks = goals.value?.tasks || []
  return tasks.find(t => t.completed && !t.claimed)
    || tasks.find(t => !t.completed)
    || tasks[0]
    || null
})
const sideGoalTitle = computed(() => {
  if (claimableGoals.value.length > 0) return `${claimableGoals.value.length} 个目标待领取`
  return sideGoal.value?.name || '暂无支线牵引'
})
const briefObjective = computed(() => objectives.value.find(objective => objective.sourceType !== 'GOAL') || null)

/* ── 数据加载 ── */
const load = async () => {
  error.value = ''
  if (!authStore.token) { await router.push('/login'); return }
  isLoading.value = true
  try {
    const [profile, cultivationStatus, todayGoals, todayWorldState, todaySky, worldChronicles, objectiveList, facilitiesData, longTaskData] = await Promise.all([
      playerStore.refreshPlayer(true),
      api.cultivationStatus(),
      playerStore.refreshTodayGoals(true),
      api.worldToday(),
      api.skyPhenomenonToday(),
      api.worldChronicle(3),
      api.gameObjectives(),
      api.facilities(),
      api.longTasks()
    ])
    playerStore.setPlayer(profile)
    cultivation.value = cultivationStatus
    playerStore.setTodayGoals(todayGoals)
    worldState.value = todayWorldState
    skyPhenomenon.value = todaySky
    facilityOverview.value = facilitiesData
    longTasks.value = longTaskData
    chronicles.value = worldChronicles
    objectives.value = objectiveList
    if (cultivationStatus.gainedExp > 0) showOfflinePreview.value = true
    emit('profile-updated', profile)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  } finally {
    isLoading.value = false
  }
}

const queueRefresh = () => {
  if (refreshQueued) return
  refreshQueued = true
  window.setTimeout(() => { refreshQueued = false; void load() }, 120)
}

/* ── 操作 ── */
const startCultivation = async () => {
  try {
    const result = await api.startCultivation()
    cultivation.value = result
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
  } catch (err) { error.value = err instanceof Error ? err.message : '闭关失败' }
}

const exitCultivation = async () => {
  try {
    const result = await api.settleCultivation()
    cultivation.value = result
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    showOfflinePreview.value = false
  } catch (err) { error.value = err instanceof Error ? err.message : '出关失败' }
}

const previewExitCultivation = async () => {
  try {
    cultivation.value = await api.cultivationStatus()
    showOfflinePreview.value = true
  } catch (err) { error.value = err instanceof Error ? err.message : '获取状态失败' }
}

const startRest = async () => {
  try {
    const result = await api.startRest()
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
  } catch (err) { error.value = err instanceof Error ? err.message : '打坐失败' }
}

const exitRest = async () => {
  try {
    const result = await api.settleRest()
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    const hp = result.recoveredHp || 0
    const mp = result.recoveredMp || 0
    notice.value = hp > 0 || mp > 0 ? `收功完毕，恢复气血 ${hp} · 灵力 ${mp}` : '收功完毕，气血灵力已充盈'
  } catch (err) { error.value = err instanceof Error ? err.message : '收功失败' }
}

const breakthrough = async () => {
  try {
    const result = await api.breakthrough()
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    cultivation.value = await api.cultivationStatus()
    breakthroughResult.value = { success: result.success, event: result.event, narrative: result.narrative }
  } catch (err) { error.value = err instanceof Error ? err.message : '突破失败' }
}

const claimGoal = async (taskCode: string) => {
  try {
    const result = await api.claimGoal(taskCode)
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    await playerStore.refreshTodayGoals(true)
    await playerStore.refreshRecentRewards(true)
    emitXiuxianEvent(xiuxianEvents.goalsUpdated)
  } catch (err) { error.value = err instanceof Error ? err.message : '领取失败' }
}

const claimAllGoals = async () => {
  for (const task of claimableGoals.value) await claimGoal(task.code)
}

const claimReadyLongTasks = async () => {
  if (readyLongTasks.value.length === 0) return
  for (const task of readyLongTasks.value) {
    actingLongTaskId.value = task.id
    try {
      const result = await api.claimLongTask(task.id)
      playerStore.setPlayer(result.player)
      emit('profile-updated', result.player)
      await playerStore.refreshRecentRewards(true)
    } catch (err) { error.value = err instanceof Error ? err.message : '领取派遣失败'; break }
  }
  actingLongTaskId.value = ''
  longTasks.value = await api.longTasks()
  emitXiuxianEvent(xiuxianEvents.longTaskChanged)
  emitXiuxianEvent(xiuxianEvents.goalsUpdated)
  emitXiuxianEvent(xiuxianEvents.inventoryUpdated)
}

const multiplierLabel = (v: number) => {
  const p = Math.round((v - 1) * 100)
  return p === 0 ? '无波动' : p > 0 ? `+${p}%` : `${p}%`
}

const worldBuffsText = computed(() => {
  if (!worldState.value) return ''
  return `闭关${multiplierLabel(worldState.value.cultivationRateMultiplier)} · 战斗${multiplierLabel(worldState.value.battleRewardMultiplier)} · 探索${multiplierLabel(worldState.value.explorationRewardMultiplier)}`
})
const skyNames = computed(() => {
  const names = skyPhenomenon.value?.phenomena.map(item => item.name) || []
  return names.length ? names.join(' · ') : worldState.value?.name || '天象未明'
})
const skyEffectText = computed(() => {
  const effects = skyPhenomenon.value?.phenomena.flatMap(item => item.effectSummaries) || []
  return effects.length ? effects.join(' · ') : worldState.value?.summary || ''
})

const commandTitle = computed(() => {
  if (inCultivation.value) return '闭关运转中'
  if (inRest.value) return '打坐疗复中'
  if (breakthroughReady.value) return '破境机缘已至'
  return primaryObjective.value?.title || goals.value?.recommendation?.title || '今日修行已开局'
})

const commandDescription = computed(() => {
  if (inCultivation.value) return `丹田仍在周天流转，当前可结算 ${cultivation.value?.gainedExp || 0} 修为。`
  if (inRest.value) return '打坐中：气血 200%/时辰 · 灵力 150%/时辰，可随时收功结算。'
  if (breakthroughReady.value) return '所需材料已齐，当前状态适合尝试冲关破境。'
  return primaryObjective.value?.description || goals.value?.recommendation?.description || '按修炼、世界、行动、整备、内务顺序推进，收益会自然进入角色成长。'
})

const loopCards = computed(() => [
  {
    key: 'cultivation',
    num: '01',
    stage: '修炼',
    status: inCultivation.value ? `闭关中 · +${cultivation.value?.gainedExp || 0}` : inRest.value ? '打坐疗复中' : breakthroughReady.value ? '可破境' : `修速 ${cultivation.value?.ratePerHour || 0}/h`,
    action: inCultivation.value ? '出关结算' : inRest.value ? '收功疗复' : breakthroughReady.value ? '尝试破境' : '入定闭关',
    recommended: inCultivation.value || inRest.value || breakthroughReady.value,
    run: () => inCultivation.value ? previewExitCultivation() : inRest.value ? exitRest() : breakthroughReady.value ? breakthrough() : startCultivation()
  },
  {
    key: 'world',
    num: '02',
    stage: '世界',
    status: worldState.value ? worldState.value.name : '查看地标与天象',
    action: '前往世界',
    recommended: Boolean(worldState.value && worldState.value.rareDropChanceMultiplier > 1),
    run: () => router.push('/world')
  },
  {
    key: 'action',
    num: '03',
    stage: '行动',
    status: primaryObjective.value?.riskText || '世界地标行动',
    action: '推进主线',
    recommended: Boolean(primaryObjective.value),
    run: () => router.push(primaryObjective.value?.routeTarget || '/world?intent=CLUE')
  },
  {
    key: 'return',
    num: '04',
    stage: '整备',
    status: claimableGoals.value.length ? `${claimableGoals.value.length} 个目标待领` : '整备背包与构筑',
    action: claimableGoals.value.length ? '领取目标' : '检查整备',
    recommended: claimableGoals.value.length > 0,
    run: () => claimableGoals.value.length ? claimAllGoals() : router.push('/inventory')
  },
  {
    key: 'homekeeping',
    num: '05',
    stage: '内务',
    status: readyLongTasks.value.length ? `${readyLongTasks.value.length} 个派遣待领` : `${activeLongTasks.value.length} 个派遣进行`,
    action: readyLongTasks.value.length ? '领取派遣' : '管理洞府',
    urgent: readyLongTasks.value.length > 0,
    recommended: readyLongTasks.value.length > 0,
    run: () => readyLongTasks.value.length ? claimReadyLongTasks() : router.push('/facilities')
  }
])

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.playerUpdated, queueRefresh)
  addXiuxianEventListener(xiuxianEvents.goalsUpdated, queueRefresh)
  addXiuxianEventListener(xiuxianEvents.exploreUpdated, queueRefresh)
  addXiuxianEventListener(xiuxianEvents.facilityUpdated, queueRefresh)
  addXiuxianEventListener(xiuxianEvents.longTaskChanged, queueRefresh)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.playerUpdated, queueRefresh)
  removeXiuxianEventListener(xiuxianEvents.goalsUpdated, queueRefresh)
  removeXiuxianEventListener(xiuxianEvents.exploreUpdated, queueRefresh)
  removeXiuxianEventListener(xiuxianEvents.facilityUpdated, queueRefresh)
  removeXiuxianEventListener(xiuxianEvents.longTaskChanged, queueRefresh)
})
</script>

<template>
  <div class="dash">
    <main v-if="error && (!player || !cultivation)" class="dash-main dash-state-main">
      <section class="dash-state dash-state--error">
        <span class="section-label">洞府数据</span>
        <h1>载入失败</h1>
        <p>{{ error }}</p>
        <button class="btn btn-primary" type="button" @click="load">重新载入</button>
      </section>
    </main>

    <main v-else-if="isLoading && (!player || !cultivation)" class="dash-main dash-state-main" aria-busy="true">
      <section class="dash-skeleton">
        <SkeletonBlock height="36px" width="42%" radius="8px" />
        <SkeletonBlock height="110px" radius="8px" />
        <div class="dash-skeleton-grid">
          <SkeletonBlock v-for="idx in 5" :key="idx" height="126px" radius="8px" />
        </div>
        <div class="dash-skeleton-grid dash-skeleton-grid--three">
          <SkeletonBlock v-for="idx in 3" :key="idx" height="168px" radius="8px" />
        </div>
      </section>
    </main>

    <main v-else-if="!player || !cultivation" class="dash-main dash-state-main">
      <section class="dash-state">
        <span class="section-label">洞府数据</span>
        <h1>暂无角色数据</h1>
        <p>当前无法读取角色或修炼状态。</p>
        <button class="btn btn-primary" type="button" @click="load">重新载入</button>
      </section>
    </main>

    <template v-else>
      <div v-if="error" class="dash-error">{{ error }}</div>
      <div v-else-if="notice" class="dash-notice">{{ notice }}</div>

      <main class="dash-main">
      <section v-if="worldState" class="world-state-banner">
        <span class="world-state-icon">天</span>
        <div class="world-state-copy">
          <span class="section-label">今日天象</span>
          <strong>{{ skyNames }}</strong>
          <small>{{ skyEffectText }}</small>
        </div>
        <div class="world-state-buffs">{{ worldBuffsText }}</div>
      </section>

      <section class="command-card">
        <div class="command-meta-row">
          <span class="chip chip-jade">{{ formatRealmWithLevel(player.realm, player.realmLevel) }}</span>
          <span class="chip chip-gold">{{ formatSpiritRoot(player.spiritRoot) }}</span>
          <span v-if="readyLongTasks.length" class="chip chip-cinnabar">{{ readyLongTasks.length }} 个派遣待领</span>
          <span v-else class="chip chip-ink">灵石 {{ player.spiritStone }}</span>
        </div>
        <h1 class="command-title">{{ commandTitle }}</h1>
        <p class="command-desc">{{ commandDescription }}</p>
        <div class="btn-row">
          <button v-if="inCultivation" class="btn btn-primary" @click="previewExitCultivation">出关结算 +{{ cultivation.gainedExp }}</button>
          <button v-else-if="inRest" class="btn btn-primary" @click="exitRest">收功疗复</button>
          <button v-else-if="breakthroughReady" class="btn btn-primary" @click="breakthrough">尝试破境</button>
          <button v-else class="btn btn-primary" @click="startCultivation">入定闭关</button>
          <button v-if="!inCultivation && !inRest" class="btn btn-ghost" @click="startRest">打坐疗复</button>
          <button v-if="primaryObjective" class="btn btn-ghost" @click="router.push(primaryObjective.routeTarget || '/')">推进主线</button>
          <button
            v-if="readyLongTasks.length > 0"
            class="btn btn-danger"
            :disabled="Boolean(actingLongTaskId)"
            @click="claimReadyLongTasks"
          >{{ actingLongTaskId ? '领取中' : `领取派遣 ${readyLongTasks.length}` }}</button>
        </div>
        <div v-if="!inCultivation && missingMaterials.length > 0" class="material-hint">
          破境尚缺：{{ missingMaterials.map(m => m.name).join(' / ') }}
        </div>
      </section>

      <section class="loop-grid" aria-label="修行循环">
        <button
          v-for="card in loopCards"
          :key="card.key"
          class="loop-card"
          :class="{ recommended: card.recommended, urgent: card.urgent }"
          type="button"
          @click="card.run"
        >
          <span class="loop-num">{{ card.num }}</span>
          <span class="loop-stage">{{ card.stage }}</span>
          <span class="loop-status">{{ card.status }}</span>
          <span class="loop-action">{{ card.action }}</span>
        </button>
      </section>

      <section class="utility-grid">
        <article class="utility-card">
          <div class="utility-title">洞府</div>
          <div class="utility-main">{{ unlockedFacilities.length }}/{{ facilities.length }} 处设施已开</div>
          <div class="utility-actions">
            <button class="utility-btn" :class="{ urgent: inCultivation || inRest }" @click="inCultivation ? previewExitCultivation() : inRest ? exitRest() : startCultivation()">
              <span>{{ inCultivation ? '出关' : inRest ? '收功' : '闭关' }}</span>
              <strong>{{ inCultivation ? `+${cultivation.gainedExp}` : inRest ? '疗复' : '入定' }}</strong>
            </button>
            <button v-if="!inCultivation && !inRest" class="utility-btn" @click="startRest">
              <span>打坐</span>
              <strong>疗复</strong>
            </button>
            <button class="utility-btn" @click="router.push('/facilities')">
              <span>设施</span>
              <strong>修缮</strong>
            </button>
            <button class="utility-btn" :class="{ urgent: readyLongTasks.length > 0 }" @click="router.push('/long-tasks')">
              <span>派遣</span>
              <strong>{{ readyLongTasks.length ? `${readyLongTasks.length}待领` : `${activeLongTasks.length}进行` }}</strong>
            </button>
          </div>
          <div class="progress-bar-container">
            <div class="progress-label">
              <span>破境进度</span>
              <span>{{ progress }}%</span>
            </div>
            <div class="progress-track"><div class="progress-fill" :style="{ width: `${progress}%` }"></div></div>
          </div>
        </article>

        <article class="utility-card">
          <div class="utility-title">支线</div>
          <div class="utility-main">{{ sideGoalTitle }}</div>
          <div v-if="goals?.tasks.length" class="goal-list">
            <div
              v-for="task in goals.tasks.slice(0, 4)"
              :key="task.code"
              class="goal-item"
              :class="{ done: task.completed, claimed: task.claimed }"
            >
              <span class="goal-dot"></span>
              <span class="goal-name">{{ task.name }}</span>
              <button v-if="task.completed && !task.claimed" class="goal-claim-btn" @click="claimGoal(task.code)">领取</button>
              <span v-else-if="task.claimed" class="goal-done-text">已领</span>
            </div>
          </div>
          <div v-else class="empty-tip">暂无今日目标</div>
          <button
            v-if="claimableGoals.length > 0"
            class="btn btn-ghost btn-small utility-wide-action"
            @click="claimAllGoals"
          >全部领取 {{ claimableGoals.length }}</button>
        </article>

        <article class="utility-card">
          <div class="utility-title">简报</div>
          <div class="utility-main">{{ briefObjective?.title || worldState?.name || '世界仍在流转' }}</div>
          <div v-if="chronicles.length" class="chronicle-list">
            <div v-for="item in chronicles.slice(0, 3)" :key="item.id" class="chronicle-item">
              <span class="chronicle-dot"></span>
              <span>{{ item.title }}</span>
            </div>
          </div>
          <div v-else class="empty-tip">暂无世界纪事</div>
          <div v-if="activeLongTasks.length" class="task-list">
            <div
              v-for="task in activeLongTasks.slice(0, 2)"
              :key="task.id"
              class="task-item"
              :class="{ ready: task.status === 'READY' }"
            >
              <span class="task-name">{{ task.name }}</span>
              <span class="task-status">{{ task.status === 'READY' ? '可领取' : '进行中' }}</span>
            </div>
          </div>
        </article>
      </section>
      </main>
    </template>
  </div>

  <Modal
    v-if="showOfflinePreview && cultivation"
    :show="true"
    title="修仙岁月"
    @update:show="showOfflinePreview = false"
  >
    <div class="flex-col gap-2">
      <InfoRow label="流逝时长" :value="`${Math.floor((cultivation.offlineSeconds || 0) / 60)} 分钟`" />
      <InfoRow label="沉淀修为" :value="`+${cultivation.gainedExp}`" value-color="var(--color-success)" />
      <InfoRow v-if="cultivation.recoveredHp > 0" label="恢复气血" :value="`+${cultivation.recoveredHp}`" value-color="var(--color-success)" />
      <InfoRow v-if="cultivation.recoveredMp > 0" label="恢复灵力" :value="`+${cultivation.recoveredMp}`" value-color="var(--color-success)" />
      <InfoRow label="运转速率" :value="`${cultivation.ratePerHour} / 时辰`" />
    </div>
    <div
      v-if="cultivation.narrative?.length"
      class="offline-narrative"
    >
      <span v-for="(line, idx) in cultivation.narrative" :key="idx">{{ line }}</span>
    </div>
    <template #footer>
      <button class="btn btn-ghost" @click="showOfflinePreview = false">暂且搁置</button>
      <button class="btn btn-primary" @click="exitCultivation">收功结算</button>
    </template>
  </Modal>

  <!-- 突破结果弹窗 -->
  <Modal
    v-if="breakthroughResult"
    :show="true"
    :title="breakthroughResult.success ? '破境成功' : '冲关受阻'"
    :tag="breakthroughResult.event"
    @update:show="breakthroughResult = null"
  >
    <p
      v-for="(line, idx) in breakthroughResult.narrative"
      :key="idx"
      class="text-label"
    >{{ line }}</p>
    <template #footer>
      <button class="btn btn-primary" @click="breakthroughResult = null">收起玉简</button>
    </template>
  </Modal>
</template>

<style scoped>
.dash {
  height: 100%;
  overflow: hidden;
}

.dash-error {
  position: fixed;
  top: 70px;
  left: 50%;
  z-index: 200;
  transform: translateX(-50%);
  border-radius: 6px;
  background: var(--color-danger);
  color: #fff;
  padding: 8px 16px;
  font-size: 13px;
}

.dash-notice {
  position: fixed;
  top: 70px;
  left: 50%;
  z-index: 200;
  transform: translateX(-50%);
  border-radius: 6px;
  background: var(--color-success, #2e7d32);
  color: #fff;
  padding: 8px 16px;
  font-size: 13px;
}

.dash-main {
  display: flex;
  height: 100%;
  flex-direction: column;
  gap: 16px;
  overflow-y: auto;
  padding: 20px;
}

.dash-state-main {
  justify-content: center;
}

.dash-state,
.dash-skeleton {
  display: grid;
  width: min(760px, 100%);
  gap: 14px;
  align-self: center;
  padding: 22px;
  border: 0.5px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.dash-state h1 {
  font-size: 24px;
}

.dash-state p {
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.7;
}

.dash-state .btn {
  justify-self: start;
}

.dash-state--error {
  border-color: color-mix(in srgb, var(--color-danger) 34%, var(--color-border));
}

.dash-skeleton-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 8px;
}

.dash-skeleton-grid--three {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.world-state-banner {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  border: 0.5px solid color-mix(in srgb, var(--color-warning) 24%, var(--color-border));
  border-radius: 6px;
  background: var(--gold-soft);
}

.world-state-icon {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 6px;
  background: color-mix(in srgb, var(--color-warning) 16%, transparent);
  color: var(--color-warning);
  font-family: var(--font-display);
  font-size: 18px;
}

.world-state-copy {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.world-state-copy strong,
.world-state-copy small,
.world-state-buffs {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.world-state-copy strong {
  color: var(--color-warning);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 1px;
}

.world-state-copy small,
.world-state-buffs {
  color: var(--color-muted);
  font-size: 12px;
}

.section-label,
.utility-title {
  color: var(--color-muted);
  font-size: 10px;
  font-weight: 500;
  letter-spacing: 3px;
}

.command-card,
.loop-card,
.utility-card {
  position: relative;
  border: 0.5px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, rgba(255, 252, 245, 0.2), transparent 58%),
    var(--color-surface);
}

.command-card {
  overflow: hidden;
  padding: 20px 22px;
  border-color: var(--color-border-strong);
}

.command-card::after {
  content: '';
  position: absolute;
  top: -24px;
  right: -20px;
  width: 132px;
  height: 132px;
  background: radial-gradient(circle, var(--color-primary-soft) 0%, transparent 70%);
  pointer-events: none;
}

.command-meta-row,
.btn-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.command-meta-row {
  margin-bottom: 10px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border: 0.5px solid var(--color-border);
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.chip-jade { border-color: color-mix(in srgb, var(--color-primary) 24%, transparent); background: var(--color-primary-soft); color: var(--color-primary); }
.chip-gold { border-color: color-mix(in srgb, var(--color-warning) 24%, transparent); background: var(--gold-soft); color: var(--color-warning); }
.chip-cinnabar { border-color: color-mix(in srgb, var(--color-danger) 28%, transparent); background: var(--cinnabar-soft); color: var(--color-danger); }
.chip-ink { background: rgba(90, 70, 40, 0.08); color: var(--ink-muted); }

.command-title {
  margin-bottom: 6px;
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 400;
  line-height: 1.25;
  letter-spacing: 2px;
}

.command-desc {
  max-width: 760px;
  margin-bottom: 16px;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.75;
  letter-spacing: 0.3px;
}

.material-hint {
  margin-top: 10px;
  color: var(--color-danger);
  font-size: 12px;
}

.loop-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 8px;
}

.loop-card {
  display: grid;
  min-height: 126px;
  gap: 5px;
  padding: 12px;
  text-align: left;
  transition: border-color var(--motion-fast), background var(--motion-fast), transform var(--motion-fast);
}

.loop-card:hover {
  border-color: var(--color-border-strong);
  background: var(--paper-solid);
  transform: translateY(-1px);
}

.loop-card.recommended {
  border-color: color-mix(in srgb, var(--color-primary) 34%, transparent);
  background: color-mix(in srgb, var(--color-primary) 6%, var(--color-surface));
}

.loop-card.urgent {
  border-color: color-mix(in srgb, var(--color-danger) 36%, transparent);
  background: var(--cinnabar-soft);
}

.loop-card.recommended::before {
  content: '▲';
  position: absolute;
  top: 6px;
  right: 8px;
  color: var(--color-primary);
  font-size: 8px;
}

.loop-card.urgent::before {
  color: var(--color-danger);
}

.loop-num {
  color: var(--color-muted);
  font-size: 10px;
  letter-spacing: 1px;
}

.loop-stage {
  font-family: var(--font-display);
  color: var(--color-text);
  font-size: 18px;
  letter-spacing: 1px;
}

.loop-status {
  min-height: 34px;
  color: var(--color-muted);
  font-size: 11px;
  line-height: 1.5;
}

.loop-action {
  align-self: end;
  width: max-content;
  border-bottom: 0.5px solid currentColor;
  color: var(--color-primary);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.loop-card.urgent .loop-action {
  color: var(--color-danger);
}

.utility-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  min-height: 0;
}

.utility-card {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 10px;
  padding: 14px;
}

.utility-main {
  min-height: 38px;
  color: var(--color-text);
  font-size: 14px;
  font-weight: 700;
  line-height: 1.45;
  letter-spacing: 0.5px;
}

.utility-actions {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(72px, 1fr));
  gap: 6px;
}

.utility-btn {
  display: grid;
  min-width: 0;
  gap: 2px;
  padding: 7px 6px;
  border: 0.5px solid var(--color-border);
  border-radius: 4px;
  background: var(--color-bg-accent);
  text-align: center;
}

.utility-btn:hover {
  border-color: var(--color-border-strong);
  background: var(--color-surface-strong);
}

.utility-btn.urgent {
  border-color: color-mix(in srgb, var(--color-danger) 34%, transparent);
  background: var(--cinnabar-soft);
}

.utility-btn span {
  color: var(--color-muted);
  font-size: 10px;
}

.utility-btn strong {
  overflow: hidden;
  color: var(--ink-muted);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.utility-wide-action {
  align-self: flex-start;
}

.progress-bar-container {
  margin-top: auto;
}

.progress-label {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
  color: var(--color-muted);
  font-size: 10px;
}

.progress-track {
  height: 4px;
  overflow: hidden;
  border-radius: 999px;
  background: rgba(90, 70, 40, 0.1);
}

.progress-fill {
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--color-primary), var(--color-primary-strong));
}

.goal-list,
.chronicle-list,
.task-list {
  display: grid;
  gap: 3px;
}

.goal-item,
.chronicle-item,
.task-item {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 6px;
}

.goal-item:hover,
.task-item:hover {
  background: var(--color-surface-muted);
}

.goal-dot,
.chronicle-dot {
  width: 5px;
  height: 5px;
  flex-shrink: 0;
  border-radius: 999px;
  background: var(--color-border-strong);
}

.goal-item.done .goal-dot { background: var(--color-success); }
.goal-item.claimed .goal-dot { background: var(--color-surface-strong); }

.goal-name,
.chronicle-item span:last-child,
.task-name {
  min-width: 0;
  flex: 1;
  overflow: hidden;
  color: var(--color-text);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goal-item.claimed .goal-name {
  color: var(--color-muted);
  text-decoration: line-through;
}

.goal-claim-btn {
  flex-shrink: 0;
  border: 1px solid color-mix(in srgb, var(--color-success) 25%, transparent);
  border-radius: 4px;
  background: color-mix(in srgb, var(--color-success) 10%, transparent);
  color: var(--color-success);
  padding: 3px 9px;
  font-size: 11px;
  font-weight: 600;
}

.goal-done-text,
.task-status,
.empty-tip {
  flex-shrink: 0;
  color: var(--color-muted);
  font-size: 11px;
}

.task-item.ready .task-status {
  color: var(--color-danger);
  font-weight: 700;
}

.offline-narrative {
  display: flex;
  max-height: 120px;
  flex-direction: column;
  gap: 4px;
  overflow-y: auto;
  margin-top: 8px;
  border-radius: 6px;
  background: var(--color-surface-muted);
  padding: 10px 12px;
}

.offline-narrative span {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
}

@media (max-width: 1120px) {
  .dash-skeleton-grid,
  .loop-grid,
  .utility-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dash-skeleton-grid--three {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 700px) {
  .dash {
    height: auto;
    overflow: visible;
  }

  .dash-main {
    height: auto;
    overflow: visible;
    padding: 14px;
  }

  .world-state-banner,
  .dash-skeleton-grid,
  .dash-skeleton-grid--three,
  .loop-grid,
  .utility-grid {
    grid-template-columns: 1fr;
  }

  .world-state-buffs {
    white-space: normal;
  }
}
</style>
