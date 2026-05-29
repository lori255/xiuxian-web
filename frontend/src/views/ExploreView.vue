<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { api, type ExploreChoice, type ExploreEvent, type ExploreStatus, type MapRegion, type PlayerProfile } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatRegionType } from '../utils/format'
import SplitLayout from '../components/SplitLayout.vue'
import ListItem from '../components/ListItem.vue'

const regions = ref<MapRegion[]>([])
const selectedRegionId = ref(2002)
const event = ref<ExploreEvent | null>(null)
const playerStore = usePlayerStore()
const player = playerStore.player
const status = ref<ExploreStatus | null>(null)
const messages = ref<string[]>([])
const narrative = ref<string[]>([])
const rewardMessages = ref<string[]>([])
const lastResult = ref<{ eventName: string; choiceLabel: string; success: boolean } | null>(null)
const loading = ref(false)
const revealing = ref(false)
const buyingIntel = ref(false)
const error = ref('')
let refreshQueued = false

const selectedRegion = computed(() => regions.value.find((region) => region.id === selectedRegionId.value))
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')

const cooldownText = computed(() => {
  if (!status.value || status.value.cooldownSeconds <= 0) return ''
  return `${status.value.cooldownSeconds} 秒后可再次探索`
})

const startDisabledReason = computed(() => {
  if (loading.value) return '探索中'
  if (inCultivation.value) return '闭关中不能探索'
  if (event.value || status.value?.hasActiveSession) return '请先结算当前探索'
  if (status.value && status.value.remainingCount <= 0) return '今日探索次数已用尽'
  if (cooldownText.value) return cooldownText.value
  return ''
})

const selectedRegionHasIntel = computed(() => status.value?.intelRegionId === selectedRegionId.value && (status.value?.intelRiskReduction || 0) > 0)

const intelText = computed(() => {
  if (!status.value?.intelRegionId || status.value.intelRiskReduction <= 0) return '暂无情报'
  const region = regions.value.find((item) => item.id === status.value?.intelRegionId)
  return `${region?.name || '未知区域'}：风险 -${status.value.intelRiskReduction}% · ${status.value.intelRewardHint || '收益未明'}`
})

const riskLabel = (risk: number) => {
  if (risk >= 30) return '高风险'
  if (risk >= 10) return '有风险'
  return '低风险'
}

const realmRank = (realm: string) => {
  const ranks: Record<string, number> = { QI_REFINING: 0, FOUNDATION: 1, GOLDEN_CORE: 2, NASCHANT_SOUL: 3 }
  return ranks[realm] ?? 0
}

const rewardPreview = (choice: ExploreChoice) => {
  try {
    const reward = JSON.parse(choice.rewardJson || '{}') as { exp?: number; spiritStone?: number; items?: Array<{ code?: string }> }
    const labels: string[] = []
    if (typeof reward.exp === 'number' && reward.exp > 0) labels.push('修为')
    if (typeof reward.spiritStone === 'number' && reward.spiritStone > 0) labels.push('灵石')
    if (Array.isArray(reward.items) && reward.items.length > 0) labels.push('物品')
    return labels.length > 0 ? labels : ['无固定收益']
  } catch {
    return ['奖励待辨']
  }
}

const load = async () => {
  error.value = ''
  try {
    const [profile, regionList, exploreStatus] = await Promise.all([playerStore.refreshPlayer(), api.regions(), api.exploreStatus()])
    playerStore.setPlayer(profile)
    status.value = exploreStatus
    regions.value = regionList.filter((region) => realmRank(profile.realm) >= realmRank(region.minRealm))
    selectedRegionId.value = regions.value[0]?.id || regionList[0]?.id || 2002
  } catch (err) {
    error.value = err instanceof Error ? err.message : '探索初始化失败'
  }
}

const queueRefresh = () => {
  if (refreshQueued || loading.value) return
  refreshQueued = true
  window.setTimeout(() => {
    refreshQueued = false
    void load()
  }, 120)
}

const startExplore = async () => {
  loading.value = true
  error.value = ''
  narrative.value = []
  rewardMessages.value = []
  lastResult.value = null
  try {
    event.value = await api.startExplore(selectedRegionId.value)
    status.value = await api.exploreStatus()
    messages.value.unshift(`发现事件：${event.value.name}`)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '探索失败'
  } finally {
    loading.value = false
  }
}

const buyIntel = async () => {
  if (!selectedRegion.value || buyingIntel.value) return
  buyingIntel.value = true
  error.value = ''
  try {
    const result = await api.buyExploreIntel(selectedRegionId.value)
    status.value = result.status
    messages.value.unshift(`打听到${result.regionName}情报：风险降低 ${result.riskReduction}%，可能收获 ${result.rewardHint}`)
    playerStore.setPlayer(await playerStore.refreshPlayer(true))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '情报打听失败'
  } finally {
    buyingIntel.value = false
  }
}

const choose = async (choiceCode: string) => {
  if (!event.value) return
  loading.value = true
  revealing.value = true
  narrative.value = []
  rewardMessages.value = []
  lastResult.value = null
  try {
    const result = await api.resolveExplore(event.value.sessionId, choiceCode)
    await new Promise((resolve) => window.setTimeout(resolve, 450))
    playerStore.setPlayer(result.player)
    narrative.value = result.narrative
    rewardMessages.value = result.reward.messages.length > 0 ? result.reward.messages : result.messages
    lastResult.value = { eventName: result.eventName, choiceLabel: result.choiceLabel, success: result.success }
    messages.value.unshift(...result.messages)
    event.value = null
    status.value = await api.exploreStatus()
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '探索结算失败')
  } finally {
    loading.value = false
    revealing.value = false
  }
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:explore-updated', queueRefresh)
  window.addEventListener('xiuxian:player-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:explore-updated', queueRefresh)
  window.removeEventListener('xiuxian:player-updated', queueRefresh)
})
</script>

<template>
  <SplitLayout :error="error">
    <template #aside>
      <h2>大千世界</h2>
      <hr />

      <div v-if="player && status" class="flex-row items-center gap-2">
        <span class="text-label">今日游历次数</span>
        <span class="text-value">{{ status.remainingCount }} / {{ status.dailyLimit }}</span>
        <span v-if="cooldownText" class="tag tag-warning">{{ cooldownText }}</span>
      </div>

      <div v-if="intelText !== '暂无情报'" class="text-row" style="margin-top: 8px;">
        <span class="tag tag-primary">情报</span>
        <span class="text-label">{{ intelText }}</span>
      </div>

      <h3 class="text-label" style="margin-top: 16px;">选择区域</h3>
      <div class="scroll-area flex-col gap-2">
        <ListItem v-for="region in regions" :key="region.id"
                  clickable
                  :selected="selectedRegionId === region.id"
                  @click="selectedRegionId = region.id">
          <div class="flex-col gap-1">
            <span class="text-value">{{ region.name }} <span class="tag" style="margin-left: 8px;">{{ formatRegionType(region.regionType) }}</span></span>
            <span class="text-label" style="font-size: 12px;">风险 {{ region.riskLevel }} · {{ region.description }}</span>
          </div>
        </ListItem>
      </div>
    </template>

    <template #default>
        <div class="flex-row items-center justify-between" style="margin-bottom: 16px;">
          <h2>{{ event?.name || selectedRegion?.name || '静候天机' }}</h2>
          <div class="flex-row gap-2">
            <button class="btn btn-ghost"
                    :disabled="buyingIntel || inCultivation || selectedRegionHasIntel || !selectedRegion"
                    @click="buyIntel">
              {{ selectedRegionHasIntel ? '已有情报' : buyingIntel ? '打听中' : '打听情报(18灵石)' }}
            </button>
            <button class="btn btn-primary"
                    :disabled="Boolean(startDisabledReason)"
                    :title="startDisabledReason"
                    @click="startExplore">
              {{ startDisabledReason || '踏上旅途' }}
            </button>
          </div>
        </div>
        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <!-- 当前事件选项 -->
          <div v-if="event" class="flex-col gap-3" style="background: var(--color-surface-muted); padding: 16px; border-radius: 8px;">
            <p class="text-value">{{ event.description }}</p>
            <p v-if="revealing" class="text-label">灵识正在回拢，结果即将揭晓...</p>

            <div class="flex-col gap-2">
              <ListItem v-for="choice in event.choices" :key="choice.code"
                        clickable show-arrow
                        :disabled="loading || inCultivation"
                        @click="choose(choice.code)">
                <div class="flex-col gap-1">
                  <span class="text-value">{{ choice.label }} <span class="tag" style="margin-left: 8px;">{{ riskLabel(choice.risk) }} {{ choice.risk }}%</span></span>
                  <span class="text-label" style="font-size: 12px;">可能获得：{{ rewardPreview(choice).join(', ') }} <template v-if="choice.costSpiritStone">| 需消耗 {{ choice.costSpiritStone }} 灵石</template></span>
                </div>
              </ListItem>
            </div>
          </div>

          <!-- 最近探索结果展示 -->
          <div v-else-if="lastResult" class="flex-col gap-2" style="margin-bottom: 24px;">
            <span class="tag" :class="lastResult.success ? 'tag-success' : 'tag-danger'">
              {{ lastResult.success ? '探索有成' : '探索受阻' }} · {{ lastResult.eventName }}
            </span>
            <p class="text-label">决断：{{ lastResult.choiceLabel }}</p>

            <div v-if="narrative.length" class="flex-col gap-1" style="margin-top: 8px;">
              <span v-for="(line, idx) in narrative" :key="idx" class="text-value">{{ line }}</span>
            </div>
            <div v-if="rewardMessages.length" class="flex-col gap-1" style="margin-top: 8px; color: var(--color-warning);">
              <span v-for="(msg, idx) in rewardMessages" :key="idx">{{ msg }}</span>
            </div>
          </div>

          <!-- 历史日志 -->
          <h3 class="text-label" style="margin-top: 24px;">游历日志</h3>
          <div v-for="(msg, index) in messages" :key="index" class="text-row" style="font-size: 13px; opacity: 0.8;">
            <span class="text-label">·</span>
            <span>{{ msg }}</span>
          </div>
        </div>
    </template>
  </SplitLayout>
</template>
