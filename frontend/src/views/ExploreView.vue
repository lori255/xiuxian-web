<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type ExploreChoice, type ExploreEvent, type ExploreStatus, type MapRegion, type PlayerProfile } from '../services/api'

const regions = ref<MapRegion[]>([])
const selectedRegionId = ref(2002)
const event = ref<ExploreEvent | null>(null)
const player = ref<PlayerProfile | null>(null)
const status = ref<ExploreStatus | null>(null)
const messages = ref<string[]>([])
const narrative = ref<string[]>([])
const rewardMessages = ref<string[]>([])
const lastResult = ref<{ eventName: string; choiceLabel: string; success: boolean } | null>(null)
const loading = ref(false)
const revealing = ref(false)
const error = ref('')

const selectedRegion = computed(() => regions.value.find((region) => region.id === selectedRegionId.value))
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const cooldownText = computed(() => {
  if (!status.value || status.value.cooldownSeconds <= 0) {
    return ''
  }
  return `${status.value.cooldownSeconds} 秒后可再次探索`
})
const startDisabledReason = computed(() => {
  if (loading.value) {
    return '探索中'
  }
  if (inCultivation.value) {
    return '闭关中不能探索'
  }
  if (event.value || status.value?.hasActiveSession) {
    return '请先结算当前探索'
  }
  if (status.value && status.value.remainingCount <= 0) {
    return '今日探索次数已用尽'
  }
  if (cooldownText.value) {
    return cooldownText.value
  }
  return ''
})

const riskLabel = (risk: number) => {
  if (risk >= 30) {
    return '高风险'
  }
  if (risk >= 10) {
    return '有风险'
  }
  return '低风险'
}

const rewardPreview = (choice: ExploreChoice) => {
  try {
    const reward = JSON.parse(choice.rewardJson || '{}') as {
      exp?: number
      spiritStone?: number
      items?: Array<{ code?: string }>
    }
    const labels: string[] = []
    if (typeof reward.exp === 'number' && reward.exp > 0) {
      labels.push('修为')
    }
    if (typeof reward.spiritStone === 'number' && reward.spiritStone > 0) {
      labels.push('灵石')
    }
    if (Array.isArray(reward.items) && reward.items.length > 0) {
      labels.push('物品')
    }
    return labels.length > 0 ? labels : ['无固定收益']
  } catch {
    return ['奖励待辨']
  }
}

const load = async () => {
  error.value = ''
  try {
    const [profile, regionList, exploreStatus] = await Promise.all([api.me(), api.regions(), api.exploreStatus()])
    player.value = profile
    status.value = exploreStatus
    regions.value = regionList.filter((region) => region.id === 2002 || region.id === 2003)
    selectedRegionId.value = regions.value[0]?.id || 2002
  } catch (err) {
    error.value = err instanceof Error ? err.message : '探索初始化失败'
  }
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

const choose = async (choiceCode: string) => {
  if (!event.value) {
    return
  }
  loading.value = true
  revealing.value = true
  narrative.value = []
  rewardMessages.value = []
  lastResult.value = null
  try {
    const result = await api.resolveExplore(event.value.sessionId, choiceCode)
    await new Promise((resolve) => window.setTimeout(resolve, 450))
    player.value = result.player
    narrative.value = result.narrative
    rewardMessages.value = result.reward.messages.length > 0 ? result.reward.messages : result.messages
    lastResult.value = {
      eventName: result.eventName,
      choiceLabel: result.choiceLabel,
      success: result.success
    }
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

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>区域探索</strong>
    <span>{{ error || '选择区域后触发事件，不同选项会带来不同风险和奖励。' }}</span>
  </section>

  <section class="dashboard-grid">
    <article class="profile-panel">
      <div class="panel-title">
        <h2>探索准备</h2>
        <span class="status-tag">V3</span>
      </div>
      <div v-if="player" class="resource-list">
        <div><span>气血</span><strong>{{ player.hp }} / {{ player.maxHp }}</strong></div>
        <div><span>灵力</span><strong>{{ player.mp }} / {{ player.maxMp }}</strong></div>
        <div><span>灵石</span><strong>{{ player.spiritStone }}</strong></div>
        <div v-if="status"><span>今日探索</span><strong>{{ status.remainingCount }} / {{ status.dailyLimit }}</strong></div>
        <div v-if="status"><span>冷却</span><strong>{{ cooldownText || '可探索' }}</strong></div>
      </div>
    </article>

    <article v-for="region in regions" :key="region.id" class="stat-card selectable-card" :class="{ active: selectedRegionId === region.id }" @click="selectedRegionId = region.id">
      <span>{{ region.regionType }}</span>
      <strong>{{ region.name }}</strong>
      <small>{{ region.description }}</small>
    </article>
  </section>

  <section class="work-grid">
    <article class="next-action-panel">
      <div class="panel-title">
        <h2>{{ event?.name || selectedRegion?.name || '选择区域' }}</h2>
        <span>风险 {{ selectedRegion?.riskLevel || 0 }}</span>
      </div>
      <div class="next-action-body">
        <template v-if="event">
          <strong>{{ event.description }}</strong>
          <p v-if="revealing">灵识正在回拢，结果即将揭晓。</p>
          <div class="choice-grid">
            <button v-for="choice in event.choices" :key="choice.code" type="button" :disabled="loading || inCultivation" :title="inCultivation ? '闭关中不能结算探索' : ''" @click="choose(choice.code)">
              <strong>{{ choice.label }}</strong>
              <span>{{ riskLabel(choice.risk) }} · 风险 {{ choice.risk }}%<template v-if="choice.costSpiritStone"> · 消耗 {{ choice.costSpiritStone }} 灵石</template></span>
              <small class="choice-preview">
                <span v-for="label in rewardPreview(choice)" :key="label">{{ label }}</span>
              </small>
            </button>
          </div>
        </template>
        <template v-else>
          <template v-if="lastResult">
            <strong>{{ lastResult.success ? '探索有成' : '探索受阻' }} · {{ lastResult.eventName }}</strong>
            <p>你刚刚选择了“{{ lastResult.choiceLabel }}”。</p>
          </template>
          <template v-else>
            <strong>开始一次探索</strong>
            <p>当前区域会随机出现采集、行商、风险事件。完成后会推进今日探索目标。</p>
          </template>
          <button type="button" :disabled="Boolean(startDisabledReason)" :title="startDisabledReason" @click="startExplore">
            {{ startDisabledReason || '开始探索' }}
          </button>
        </template>
      </div>
    </article>

    <article class="activity-panel">
      <div class="panel-title">
        <h2>探索揭晓</h2>
        <span>{{ revealing ? '推演中' : '最近' }}</span>
      </div>
      <div v-if="revealing" class="reveal-box">
        <span />
        <strong>灵识探查中</strong>
      </div>
      <ol v-if="narrative.length" class="message-list narrative-list">
        <li v-for="(line, index) in narrative" :key="line">
          <strong>第 {{ index + 1 }} 段</strong>
          <span>{{ line }}</span>
        </li>
      </ol>
      <ol v-if="rewardMessages.length" class="message-list compact reward-list">
        <li v-for="message in rewardMessages" :key="message">{{ message }}</li>
      </ol>
      <ol class="message-list">
        <li v-for="message in messages" :key="message">{{ message }}</li>
      </ol>
    </article>
  </section>
</template>
