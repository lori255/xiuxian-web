<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, authStore, type CultivationStatus, type MapRegion, type PlayerProfile, type RewardRecord, type TimelineRecord, type WorldChronicle, type WorldState } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatEventType, formatRealmWithLevel, formatSourceType, formatSpiritRoot, formatTaskType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import Tabs from '../components/Tabs.vue'
import Modal from '../components/Modal.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'

const router = useRouter()
const emit = defineEmits<{
  'profile-updated': [player: PlayerProfile]
}>()
const playerStore = usePlayerStore()
const player = playerStore.player
const goals = playerStore.todayGoals
const recentRewards = playerStore.recentRewards
const cultivation = ref<CultivationStatus | null>(null)
const regions = ref<MapRegion[]>([])
const worldState = ref<WorldState | null>(null)
const chronicles = ref<WorldChronicle[]>([])
const records = ref<TimelineRecord[]>([])
const messages = ref<string[]>([])
const breakthroughResult = ref<{ success: boolean; event: string; narrative: string[] } | null>(null)
const showOfflinePreview = ref(false)
const activeTab = ref('goals')
const error = ref('')
let refreshQueued = false

const progress = computed(() => {
  if (!player.value || player.value.nextBreakthroughExp <= 0) {
    return 0
  }
  return Math.min(100, Math.round((player.value.exp / player.value.nextBreakthroughExp) * 100))
})

const recentRecords = computed(() => records.value)
const recentChronicles = computed(() => chronicles.value.slice(0, 5))
const latestRewards = computed<RewardRecord[]>(() => recentRewards.value.slice(0, 3))
const inCultivation = computed(() => Boolean(cultivation.value?.inCultivation))
const breakthroughMaterials = computed(() => cultivation.value?.breakthroughMaterials || [])
const missingBreakthroughMaterials = computed(() => breakthroughMaterials.value.filter((item) => !item.sufficient))
const breakthroughDisabled = computed(() => inCultivation.value || missingBreakthroughMaterials.value.length > 0)
const breakthroughTitle = computed(() => {
  if (inCultivation.value) return '闭关中不能突破'
  if (missingBreakthroughMaterials.value.length > 0) {
    return `缺少 ${missingBreakthroughMaterials.value.map((item) => `${item.name} ${item.ownedQuantity}/${item.requiredQuantity}`).join('、')}`
  }
  return '可尝试突破当前境界'
})

const multiplierLabel = (value: number) => {
  const percent = Math.round((value - 1) * 100)
  if (percent === 0) return '无波动'
  return percent > 0 ? `+${percent}%` : `${percent}%`
}

const recordTypeLabel = (type: string) => {
  const labels: Record<string, string> = { REWARD: '奖励', BATTLE: '战斗', EXPLORE: '探索', ITEM_USE: '服丹', ACTION: '行为' }
  return labels[type] || formatSourceType(type)
}

const formatRecordTime = (value: string) => {
  const d = new Date(value)
  return `${d.getHours().toString().padStart(2, '0')}:${d.getMinutes().toString().padStart(2, '0')}`
}

const load = async () => {
  error.value = ''
  if (!authStore.token) {
    await router.push('/login')
    return
  }
  try {
    const [profile, cultivationStatus, regionList, todayGoals, todayWorldState, worldChronicles, timeline, rewards] = await Promise.all([
      playerStore.refreshPlayer(),
      api.cultivationStatus(),
      api.regions(),
      playerStore.refreshTodayGoals(),
      api.worldToday(),
      api.worldChronicle(4),
      api.timelineRecords(),
      playerStore.refreshRecentRewards()
    ])
    playerStore.setPlayer(profile)
    cultivation.value = cultivationStatus
    regions.value = regionList
    playerStore.setTodayGoals(todayGoals)
    playerStore.setRecentRewards(rewards)
    worldState.value = todayWorldState
    chronicles.value = worldChronicles
    records.value = timeline
    if (cultivationStatus.gainedExp > 0) {
      showOfflinePreview.value = true
    }
    emit('profile-updated', profile)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载失败'
  }
}

const queueRefresh = () => {
  if (refreshQueued) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
}

const claimGoal = async (taskCode: string) => {
  try {
    const result = await api.claimGoal(taskCode)
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    await playerStore.refreshTodayGoals(true)
    await playerStore.refreshRecentRewards(true)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '领取失败'
  }
}

const startCultivation = async () => {
  try {
    const result = await api.startCultivation()
    cultivation.value = result
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '闭关失败'
  }
}

const exitCultivation = async () => {
  try {
    const result = await api.settleCultivation()
    cultivation.value = result
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    showOfflinePreview.value = false
  } catch (err) {
    error.value = err instanceof Error ? err.message : '出关失败'
  }
}

const previewExitCultivation = async () => {
  try {
    cultivation.value = await api.cultivationStatus()
    showOfflinePreview.value = true
  } catch (err) {
    error.value = err instanceof Error ? err.message : '获取状态失败'
  }
}

const breakthrough = async () => {
  try {
    const result = await api.breakthrough()
    playerStore.setPlayer(result.player)
    emit('profile-updated', result.player)
    cultivation.value = await api.cultivationStatus()
    breakthroughResult.value = { success: result.success, event: result.event, narrative: result.narrative }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '突破失败'
  }
}

const worldBuffsTooltip = computed(() => {
  if (!worldState.value) return ''
  return `闭关 ${multiplierLabel(worldState.value.cultivationRateMultiplier)}\n战斗 ${multiplierLabel(worldState.value.battleRewardMultiplier)}\n探索 ${multiplierLabel(worldState.value.explorationRewardMultiplier)}\n掉落 ${multiplierLabel(worldState.value.rareDropChanceMultiplier)}`
})

onMounted(() => {
  load()
  window.addEventListener('xiuxian:player-updated', queueRefresh)
  window.addEventListener('xiuxian:goals-updated', queueRefresh)
  window.addEventListener('xiuxian:explore-updated', queueRefresh)
  window.addEventListener('xiuxian:facility-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
  window.removeEventListener('xiuxian:goals-updated', queueRefresh)
  window.removeEventListener('xiuxian:explore-updated', queueRefresh)
  window.removeEventListener('xiuxian:facility-updated', queueRefresh)
})
</script>

<template>
  <SplitLayout v-if="player && cultivation" :error="error" narrow-title="修仙境地">
    <template #aside>
        <div class="flex-col gap-2">
          <h1>{{ player.nickname }}</h1>
          <div class="text-row">
            <span class="has-tooltip" v-tooltip="`灵根：${formatSpiritRoot(player.spiritRoot)}`">
              {{ formatRealmWithLevel(player.realm, player.realmLevel) }}
            </span>
            <span class="tag" :class="inCultivation ? 'tag-primary' : 'tag-warning'">
              {{ inCultivation ? '闭关中' : '在线游历' }}
            </span>
          </div>
        </div>

        <hr />

        <div class="flex-col gap-3">
          <InfoRow label="破境进度" :value="`${progress}%`" />
          <InfoRow label="气血池" :value="`${player.hp} / ${player.maxHp}`" />
          <InfoRow label="灵力海" :value="`${player.mp} / ${player.maxMp}`" />
          <InfoRow label="储备灵石" :value="player.spiritStone" />
          <InfoRow label="周天运转" :value="`${cultivation.ratePerHour} / 时辰`">
            <template #label>
              <span class="has-tooltip" v-tooltip="cultivation.toxicityPenaltyPercent > 0 ? `丹毒压制 ${cultivation.toxicityPenaltyPercent}%` : '基础修炼速率'">
                周天运转
              </span>
            </template>
          </InfoRow>
        </div>

        <div class="flex-col gap-2" style="margin-top: 24px;">
          <button v-if="!inCultivation" class="btn btn-primary" @click="startCultivation">入定闭关</button>
          <button v-else class="btn btn-primary" @click="previewExitCultivation">出关结算</button>

          <button class="btn btn-ghost" :class="{ 'has-tooltip': breakthroughTitle }" v-tooltip="breakthroughTitle" :disabled="breakthroughDisabled" @click="breakthrough">
            尝试破境
          </button>
        </div>
    </template>

    <template #default>
        <div class="flex-row items-center gap-4" style="margin-bottom: 24px;">
          <h2 class="has-tooltip text-label" style="margin: 0;" v-tooltip="worldBuffsTooltip">
            天象：{{ worldState?.name || '平稳' }}
          </h2>
          <span class="text-label">|</span>
          <span class="text-label">今日机缘：{{ goals?.recommendation.title || '探索四方' }}</span>
          <button class="btn btn-small btn-ghost" style="margin-left: auto;" @click="router.push(goals?.recommendation.route || '/explore')">前往</button>
        </div>

        <Tabs :tabs="[
          { key: 'goals', label: '日常目标' },
          { key: 'chronicles', label: '世界风云' },
          { key: 'records', label: '个人记录' }
        ]" v-model="activeTab" />

        <div class="scroll-area text-flow">
          <!-- 日常目标紧凑列表 -->
          <template v-if="activeTab === 'goals'">
            <div v-if="latestRewards.length > 0" class="flex-row gap-2" style="margin-bottom: 12px;">
              <span class="text-label">近期收获</span>
              <span v-for="reward in latestRewards" :key="reward.id" class="tag tag-success">{{ reward.sourceName }}</span>
            </div>
            <ListItem v-for="task in goals?.tasks || []" :key="task.code" style="margin-bottom: 12px;">
              <div class="flex-row items-center justify-between" style="width: 100%;">
                <div class="flex-col gap-1">
                  <span class="text-value">{{ task.name }}</span>
                  <span class="text-label" style="font-size: 13px;">{{ formatTaskType(task.taskType) }} · 进度: <span :style="{ color: task.completed ? 'var(--color-success)' : 'inherit' }">{{ task.progress }}/{{ task.targetCount }}</span></span>
                </div>
                <button v-if="task.completed && !task.claimed" class="btn btn-small btn-primary" :disabled="inCultivation" @click="claimGoal(task.code)">领取</button>
                <span v-else-if="task.claimed" class="tag tag-success">已得</span>
              </div>
            </ListItem>
            <div v-if="!goals?.tasks.length" class="text-label" style="font-size: 13px; text-align: center; padding: 32px 0;">暂无日常目标。</div>
          </template>

          <!-- 世界纪事 -->
          <template v-if="activeTab === 'chronicles'">
            <ListItem v-for="item in chronicles" :key="item.id" style="margin-bottom: 12px; align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value" style="color: var(--color-primary);">{{ item.title }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatRecordTime(item.createdAt) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px; line-height: 1.5;">{{ item.content }}</span>
                </div>
              </div>
            </ListItem>
            <button v-if="chronicles.length > 0" class="btn btn-ghost" style="width: 100%; margin-top: 8px;" @click="router.push('/chronicle')">查看更多历史纪事</button>
            <div v-if="chronicles.length === 0" class="text-label" style="font-size: 13px; text-align: center; padding: 32px 0;">近期天下太平。</div>
          </template>

          <!-- 个人记录 -->
          <template v-if="activeTab === 'records'">
            <ListItem v-for="record in recentRecords" :key="record.id" style="margin-bottom: 12px; align-items: flex-start;">
              <div class="flex-row items-start" style="width: 100%;">
                <div class="flex-col gap-1" style="flex: 1;">
                  <div class="flex-row items-center justify-between">
                    <span class="text-value">{{ recordTypeLabel(record.type) }}：{{ record.title }}</span>
                    <span class="text-label" style="font-size: 12px;">{{ formatRecordTime(record.createdAt) }}</span>
                  </div>
                  <span class="text-label" style="font-size: 13px;">{{ record.summary }}</span>
                </div>
              </div>
            </ListItem>
            <button v-if="recentRecords.length > 0" class="btn btn-ghost" style="width: 100%; margin-top: 8px;" @click="router.push('/records')">翻阅完整个人手札</button>
            <div v-if="recentRecords.length === 0" class="text-label" style="font-size: 13px; text-align: center; padding: 32px 0;">暂无修行记录。</div>
          </template>
        </div>
    </template>
  </SplitLayout>

  <!-- 弹窗：离线/闭关收益预览 -->
  <Modal v-if="showOfflinePreview && cultivation" :show="true" @update:show="showOfflinePreview = false"
         title="修仙岁月" :tag="formatEventType(cultivation.eventType) || '闭关静修'">
    <div class="flex-col gap-2">
      <InfoRow label="流逝时长" :value="`${Math.floor((cultivation.offlineSeconds || 0) / 60)} 分钟`" />
      <InfoRow label="沉淀修为" :value="`+${cultivation.gainedExp}`" value-color="var(--color-success)" />
      <InfoRow label="运转周天" :value="`${cultivation.ratePerHour} / 时辰`" />
    </div>

    <div v-if="cultivation.narrative?.length" class="scroll-area flex-col gap-1" style="max-height: 120px; background: var(--color-surface-muted); padding: 12px; border-radius: 6px; margin-top: 8px;">
      <span v-for="(line, idx) in cultivation.narrative" :key="idx" class="text-label" style="font-size: 13px;">{{ line }}</span>
    </div>

    <template #footer>
      <button class="btn btn-ghost" @click="showOfflinePreview = false">暂且搁置</button>
      <button class="btn btn-primary" @click="exitCultivation">纳入丹田 (结算)</button>
    </template>
  </Modal>

  <!-- 弹窗：突破结果 -->
  <Modal v-if="breakthroughResult" :show="true" @update:show="breakthroughResult = null"
         :title="breakthroughResult.success ? '破境成功' : '冲关受阻'" :tag="breakthroughResult.event">
    <p class="text-label" v-for="(line, idx) in breakthroughResult.narrative" :key="idx">{{ line }}</p>
    <template #footer>
      <button class="btn btn-primary" @click="breakthroughResult = null">收起玉简</button>
    </template>
  </Modal>
</template>
