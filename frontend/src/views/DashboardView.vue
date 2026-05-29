<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, authStore, type CultivationStatus, type MapRegion, type PlayerProfile, type TimelineRecord, type TodayGoals } from '../services/api'

const router = useRouter()
const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()
const player = ref<PlayerProfile | null>(null)
const cultivation = ref<CultivationStatus | null>(null)
const regions = ref<MapRegion[]>([])
const goals = ref<TodayGoals | null>(null)
const records = ref<TimelineRecord[]>([])
const messages = ref<string[]>([])
const breakthroughResult = ref<{ success: boolean; event: string; narrative: string[] } | null>(null)
const showOfflinePreview = ref(false)
const error = ref('')

const progress = computed(() => {
  if (!player.value || player.value.nextBreakthroughExp <= 0) {
    return 0
  }
  return Math.min(100, Math.round((player.value.exp / player.value.nextBreakthroughExp) * 100))
})

const stats = computed(() => {
  if (!player.value || !cultivation.value) {
    return []
  }
  return [
    { label: '当前境界', value: `${player.value.realm} ${player.value.realmLevel} 层`, trend: `突破进度 ${progress.value}%` },
    { label: '灵石储备', value: String(player.value.spiritStone), trend: '突破消耗动态计算' },
    {
      label: '挂机收益',
      value: `${cultivation.value.ratePerHour} / 时辰`,
      trend: cultivation.value.toxicityPenaltyPercent > 0
        ? `丹毒压制 ${cultivation.value.toxicityPenaltyPercent}%`
        : `待结算 ${cultivation.value.gainedExp}`
    },
    { label: '地图区域', value: String(regions.value.length), trend: 'NPC 刷新已接入' }
  ]
})

const recentRecords = computed(() => records.value.slice(0, 5))
const inCultivation = computed(() => Boolean(cultivation.value?.inCultivation))

const recordTypeLabel = (type: string) => {
  const labels: Record<string, string> = {
    REWARD: '奖励',
    BATTLE: '战斗',
    EXPLORE: '探索',
    ITEM_USE: '服丹',
    ACTION: '行为'
  }
  return labels[type] || type
}

const formatRecordTime = (value: string) => {
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
}

const formatOfflineDuration = (seconds: number) => {
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  if (hours > 0) {
    return `${hours} 小时 ${minutes} 分钟`
  }
  if (minutes > 0) {
    return `${minutes} 分钟`
  }
  return `${seconds} 秒`
}

const cultivationEventLabel = (type: string) => {
  const labels: Record<string, string> = {
    INSIGHT: '顿悟',
    AURA_TIDE: '灵气潮汐',
    TOXIN: '丹毒滞脉',
    IDLE: '短暂调息',
    NORMAL: '闭关平稳'
  }
  return labels[type] || type
}

const load = async () => {
  error.value = ''
  if (!authStore.token) {
    await router.push('/login')
    return
  }
  try {
    const [profile, cultivationStatus, regionList, todayGoals, timeline] = await Promise.all([
      api.me(),
      api.cultivationStatus(),
      api.regions(),
      api.todayGoals(),
      api.timelineRecords()
    ])
    player.value = profile
    cultivation.value = cultivationStatus
    regions.value = regionList
    goals.value = todayGoals
    records.value = timeline
    messages.value = [
      todayGoals.worldSummary,
      cultivationStatus.inCultivation
        ? `正在闭关，当前预计可得修为 ${cultivationStatus.gainedExp} 点。`
        : '当前未闭关，点击闭关后开始累积收益。',
      cultivationStatus.toxicityPenaltyPercent > 0
        ? `丹毒压制 ${cultivationStatus.toxicityPenaltyPercent}%，修炼速率 ${cultivationStatus.baseRatePerHour} -> ${cultivationStatus.ratePerHour} / 时辰。`
        : `当前区域修炼速率 ${cultivationStatus.ratePerHour} / 时辰。`,
      `世界地图已加载 ${regionList.length} 个区域。`
    ]
    emit('profile-updated', profile)
    showOfflinePreview.value = false
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
}

const claimGoal = async (taskCode: string) => {
  try {
    const result = await api.claimGoal(taskCode)
    player.value = result.player
    emit('profile-updated', result.player)
    goals.value = await api.todayGoals()
    messages.value.unshift(...result.reward.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '领取失败')
  }
}

const startCultivation = async () => {
  try {
    const result = await api.startCultivation()
    cultivation.value = result
    player.value = result.player
    emit('profile-updated', result.player)
    messages.value.unshift('已入定闭关。闭关期间只能查看状态，出关后结算收益。')
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '闭关失败')
  }
}

const exitCultivation = async () => {
  try {
    const result = await api.settleCultivation()
    cultivation.value = result
    player.value = result.player
    emit('profile-updated', result.player)
    showOfflinePreview.value = false
    messages.value.unshift(`出关完成，获得 ${result.gainedExp} 点修为。`)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '出关失败')
  }
}

const breakthrough = async () => {
  try {
    const result = await api.breakthrough()
    player.value = result.player
    emit('profile-updated', result.player)
    cultivation.value = await api.cultivationStatus()
    breakthroughResult.value = {
      success: result.success,
      event: result.event,
      narrative: result.narrative
    }
    messages.value.unshift(result.event)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '突破失败')
  }
}

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>系统通知</strong>
    <span>{{ error || goals?.worldSummary || '今日建议：先结算离线收益，再按推荐区域执行一次探索。' }}</span>
  </section>

  <template v-if="player && cultivation">
    <section class="dashboard-grid">
      <article class="profile-panel">
        <div class="panel-title">
          <h2>个人信息</h2>
          <span class="status-tag">{{ inCultivation ? '闭关中' : '在线' }}</span>
        </div>
        <div class="profile-body">
          <div class="avatar">{{ player.nickname.slice(0, 1) }}</div>
          <div>
            <h3>{{ player.nickname }}</h3>
            <p>{{ player.spiritRoot }} · {{ player.realm }} {{ player.realmLevel }} 层</p>
          </div>
        </div>
        <div class="meter-group">
          <label>
            <span>突破进度</span>
            <i>{{ progress }}%</i>
          </label>
          <div class="meter"><span :style="{ width: `${progress}%` }" /></div>
          <label>
            <span>灵力</span>
            <i>{{ player.mp }} / {{ player.maxMp }}</i>
          </label>
          <div class="meter mana"><span :style="{ width: `${Math.round(player.mp / player.maxMp * 100)}%` }" /></div>
        </div>
      </article>

      <article v-for="item in stats" :key="item.label" class="stat-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.trend }}</small>
      </article>
    </section>

    <section class="work-grid">
      <article class="next-action-panel">
        <div class="panel-title">
          <h2>下一步行动</h2>
          <span>推荐</span>
        </div>
        <div class="next-action-body">
          <strong>{{ goals?.recommendation.title || '完成一次区域探索' }}</strong>
          <p>{{ goals?.recommendation.description || '当前角色适合从低风险区域开始，积累修为和基础材料后再挑战精英 NPC。' }}</p>
          <div class="inline-actions">
            <button v-if="!inCultivation" type="button" @click="startCultivation">闭关</button>
            <button v-else type="button" @click="exitCultivation">出关</button>
            <button type="button" :disabled="inCultivation" :title="inCultivation ? '闭关中不能行动' : ''" @click="router.push(goals?.recommendation.route || '/explore')">前往处理</button>
          </div>
        </div>
      </article>

      <article class="board-panel">
        <div class="panel-title">
          <h2>今日目标</h2>
          <span>{{ goals?.tasks.filter((task) => task.completed).length || 0 }} / {{ goals?.tasks.length || 0 }}</span>
        </div>
        <div class="task-list">
          <div v-for="task in goals?.tasks || []" :key="task.code" class="task-item">
            <div>
              <strong>{{ task.name }}</strong>
              <span>{{ task.taskType }} · {{ task.progress }} / {{ task.targetCount }}</span>
            </div>
            <div class="mini-progress">
              <span :style="{ width: `${Math.min(100, Math.round(task.progress / task.targetCount * 100))}%` }" />
            </div>
            <button v-if="task.completed && !task.claimed" type="button" class="small-button" :disabled="inCultivation" :title="inCultivation ? '闭关中不能领取' : ''" @click="claimGoal(task.code)">领取</button>
            <span v-else-if="task.claimed" class="status-tag">已领</span>
          </div>
        </div>
      </article>

      <article class="activity-panel">
        <div class="panel-title">
          <h2>最近事件</h2>
          <span>修行轨迹</span>
        </div>
        <div v-if="recentRecords.length" class="recent-records">
          <div v-for="record in recentRecords" :key="record.id">
            <strong>{{ record.title }}</strong>
            <span>{{ recordTypeLabel(record.type) }} · {{ record.summary }}</span>
            <time>{{ formatRecordTime(record.createdAt) }}</time>
          </div>
        </div>
        <div class="inline-actions">
          <button v-if="!inCultivation" type="button" @click="startCultivation">闭关</button>
          <button v-else type="button" @click="exitCultivation">出关</button>
          <button type="button" :disabled="inCultivation" :title="inCultivation ? '闭关中不能突破' : ''" @click="breakthrough">突破</button>
          <button type="button" @click="router.push('/records')">全部记录</button>
        </div>
        <ol class="message-list">
          <li v-for="message in messages" :key="message">{{ message }}</li>
        </ol>
      </article>
    </section>

    <div v-if="showOfflinePreview && cultivation" class="modal-backdrop" @click.self="showOfflinePreview = false">
      <article class="modal-panel">
        <div class="panel-title">
          <h2>闭关收获</h2>
          <span>{{ cultivationEventLabel(cultivation.eventType) }}</span>
        </div>
        <div class="summary-grid">
          <span>离线时长<strong>{{ formatOfflineDuration(cultivation.offlineSeconds) }}</strong></span>
          <span>可得修为<strong>{{ cultivation.gainedExp }}</strong></span>
          <span>修炼速率<strong>{{ cultivation.ratePerHour }} / 时辰</strong></span>
        </div>
        <ol class="message-list narrative-list">
          <li v-for="(line, index) in cultivation.narrative" :key="line">
            <strong>第 {{ index + 1 }} 段</strong>
            <span>{{ line }}</span>
          </li>
        </ol>
        <div class="inline-actions modal-actions">
          <button type="button" @click="showOfflinePreview = false">稍后</button>
          <button type="button" @click="exitCultivation">出关结算</button>
        </div>
      </article>
    </div>

    <div v-if="breakthroughResult" class="modal-backdrop" @click.self="breakthroughResult = null">
      <article class="modal-panel">
        <div class="panel-title">
          <h2>{{ breakthroughResult.success ? '破境成功' : '冲关受阻' }}</h2>
          <span>{{ breakthroughResult.event }}</span>
        </div>
        <ol class="message-list narrative-list">
          <li v-for="(line, index) in breakthroughResult.narrative" :key="line">
            <strong>第 {{ index + 1 }} 段</strong>
            <span>{{ line }}</span>
          </li>
        </ol>
        <div class="inline-actions modal-actions">
          <button type="button" @click="breakthroughResult = null">收起</button>
          <button type="button" @click="router.push('/character')">查看角色</button>
        </div>
      </article>
    </div>
  </template>
</template>
