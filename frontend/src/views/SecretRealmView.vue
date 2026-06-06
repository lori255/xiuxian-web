<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Flag, LogOut, MapPinned, RefreshCcw, Route, Sparkles, Swords } from '@lucide/vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type NodeWorldMap, type SecretRealm } from '../services/api'
import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'
import CompactLog from '../components/CompactLog.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'

const router = useRouter()
const realm = ref<SecretRealm | null>(null)
const world = ref<NodeWorldMap | null>(null)
const messages = ref<string[]>([])
const loading = ref(false)
const acting = ref('')
const error = ref('')

const progress = computed(() => {
  if (!realm.value || realm.value.stepCount <= 0) return 0
  return Math.min(100, Math.round((realm.value.currentStep / realm.value.stepCount) * 100))
})

const statusText = computed(() => {
  if (!realm.value) return '尚未进入'
  const labels: Record<string, string> = {
    ACTIVE: '探索中',
    WAITING_BATTLE: '守关战中',
    READY_TO_CLAIM: '待结算',
    CLAIMED: '已结算',
    RETIRED: '已撤退',
    EXPIRED: '已过期'
  }
  return labels[realm.value.status] || '状态未知'
})

const rewards = computed(() => {
  if (!realm.value?.rewardsJson) return []
  try {
    const parsed = JSON.parse(realm.value.rewardsJson)
    return Array.isArray(parsed) ? parsed.filter(Boolean) : []
  } catch {
    return []
  }
})

const expiresText = computed(() => {
  if (!realm.value?.expiresAt) return '无时限'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(realm.value.expiresAt))
})

const currentNode = computed(() => world.value?.currentNode || null)
const entranceTitle = computed(() => realm.value?.realmName || currentNode.value?.name || '未发现入口')
const runTitle = computed(() => realm.value?.realmName || '尚未进入秘境')
const displayStep = computed(() => realm.value?.pendingStep ?? realm.value?.currentStep ?? 0)
const currentLayerLabel = computed(() => realm.value ? `当前层 ${displayStep.value}/${realm.value.stepCount}` : '入口准备')
const currentLayerTitle = computed(() => {
  if (realm.value) return realm.value.currentTitle || '未命名层'
  if (currentNode.value) return '入口待探'
  return '未定位地标'
})
const currentLayerDescription = computed(() => {
  if (realm.value) return `${realm.value.entranceText} · ${realm.value.currentType || '入口'}`
  return `秘境入口来自当前地标。${entranceHint.value}`
})
const entranceContext = computed(() => {
  if (!currentNode.value) return '秘境入口来自世界地标、事件链或情报。先在世界地图寻找灵草圃、遗迹等特殊地点。'
  return `${currentNode.value.continentName} / ${currentNode.value.zoneName} · ${currentNode.value.nodeTypeName}`
})
const entranceHint = computed(() => {
  if (realm.value?.entranceText) return realm.value.entranceText
  if (!currentNode.value) return '当前位置未定位，先回世界地图选择遗迹、灵田或异常地标。'
  if (currentNode.value.nodeType === 'RUINS' || currentNode.value.description.includes('秘境') || currentNode.value.description.includes('遗迹')) return '此地灵机异常，可尝试从当前地标探入口。'
  return '当前地标若没有秘境入口，可先探索线索或回世界地图更换地标。'
})
const primarySecretAction = computed(() => {
  if (realm.value?.status === 'WAITING_BATTLE' && realm.value.battleRoomId) {
    return {
      label: '守关战',
      title: '先完成秘境守关战',
      description: `${realm.value.currentTitle} 已开启真实战斗房间，胜利后秘境会继续推进。`,
      action: '进入战斗',
      command: 'route',
      route: `/battle?room=${encodeURIComponent(realm.value.battleRoomId)}`
    }
  }
  if (realm.value?.canClaim) {
    return {
      label: '待结算',
      title: '先结算秘境奖励',
      description: '当前秘境已经到达结算节点，领取后奖励会回到背包和整备循环。',
      action: '结算并整理',
      command: 'claim',
      route: '/inventory'
    }
  }
  if (realm.value?.canContinue) {
    return {
      label: '继续深入',
      title: `深入 ${realm.value.realmName}`,
      description: `${realm.value.currentTitle} · 当前 ${realm.value.currentStep}/${realm.value.stepCount} 层。`,
      action: '继续深入',
      command: 'advance',
      route: '/secret-realm'
    }
  }
  if (!realm.value && currentNode.value) {
    return {
      label: '入口可探',
      title: '从当前地标进入秘境',
      description: entranceHint.value,
      action: '进入秘境',
      command: 'start',
      route: '/secret-realm'
    }
  }
  if (rewards.value.length > 0) {
    return {
      label: '奖励去向',
      title: `整理 ${rewards.value.length} 项秘境奖励`,
      description: '奖励先回背包，再决定是变现、炼制、整备还是继续游历。',
      action: '整理背包',
      command: 'route',
      route: '/inventory'
    }
  }
  return {
    label: '寻找入口',
    title: currentNode.value ? '追踪当前地标线索' : '先去世界定位地标',
    description: entranceHint.value,
    action: currentNode.value ? '回世界找线索' : '去世界',
    command: 'route',
    route: currentNode.value ? '/world?intent=CLUE' : '/world'
  }
})
const secretFlowChips = computed(() => [
  primarySecretAction.value.label,
  statusText.value,
  `进度 ${progress.value}%`,
  `奖励 ${rewards.value.length}`
])

const pushMessages = (result: SecretRealm | null) => {
  if (result?.messages?.length) {
    messages.value.unshift(...result.messages)
  }
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [secret, nodeMap] = await Promise.all([api.secretRealm(), api.nodeWorldMap()])
    realm.value = secret
    world.value = nodeMap
  } catch (err) {
    error.value = err instanceof Error ? err.message : '秘境状态加载失败'
  } finally {
    loading.value = false
  }
}

const start = async () => {
  acting.value = 'start'
  error.value = ''
  try {
    const result = await api.startSecretRealm(null)
    realm.value = result
    world.value = await api.nodeWorldMap()
    pushMessages(result)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '当前地块暂无可进入秘境'
  } finally {
    acting.value = ''
  }
}

const advance = async () => {
  acting.value = 'advance'
  error.value = ''
  try {
    const result = await api.advanceSecretRealm()
    realm.value = result
    pushMessages(result)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '秘境推进失败'
  } finally {
    acting.value = ''
  }
}

const retreat = async () => {
  if (!window.confirm('确定撤出当前秘境？已获得的奖励会保留，但本次秘境进度会结束。')) return
  acting.value = 'retreat'
  error.value = ''
  try {
    const result = await api.retreatSecretRealm()
    realm.value = result
    pushMessages(result)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '撤出失败'
  } finally {
    acting.value = ''
  }
}

const claim = async () => {
  acting.value = 'claim'
  error.value = ''
  try {
    const result = await api.claimSecretRealm()
    realm.value = result
    pushMessages(result)
    emitXiuxianEvent(xiuxianEvents.playerUpdated)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '秘境结算失败'
  } finally {
    acting.value = ''
  }
}

const applyPrimarySecretAction = async () => {
  const action = primarySecretAction.value
  if (action.command === 'claim') {
    await claim()
    if (!error.value) await router.push(action.route)
    return
  }
  if (action.command === 'advance') {
    await advance()
    return
  }
  if (action.command === 'start') {
    await start()
    return
  }
  await router.push(action.route)
}

onMounted(load)
</script>

<template>
  <div class="secret-realm-page">
    <section class="secret-realm-side">
      <header class="section-header">
        <div>
          <span class="text-label">秘境入口</span>
          <h2>{{ entranceTitle }}</h2>
        </div>
        <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="load">
          <RefreshCcw :size="18" />
        </button>
      </header>

      <div v-if="error" class="error-banner">{{ error }}</div>

      <div class="secret-realm-summary">
        <div class="secret-stat">
          <span>状态</span>
          <strong>{{ statusText }}</strong>
        </div>
        <div class="secret-stat">
          <span>层数</span>
          <strong>{{ realm ? `${displayStep}/${realm.stepCount}` : '-' }}</strong>
        </div>
        <div class="secret-stat">
          <span>时限</span>
          <strong>{{ expiresText }}</strong>
        </div>
      </div>

      <div class="secret-location-card">
        <MapPinned :size="17" />
        <span>
          <strong>{{ currentNode?.name || '未定位地标' }}</strong>
          <small>{{ entranceContext }}</small>
        </span>
        <RouterLink class="btn btn-small btn-ghost" to="/world">更换地标</RouterLink>
      </div>

      <div class="secret-source">
        <Swords v-if="realm?.status === 'WAITING_BATTLE'" :size="16" />
        <Route v-else :size="16" />
        <span>{{ entranceHint }}</span>
      </div>

      <CompactLog class="secret-log-compact" title="秘境记录" :messages="messages" empty-text="暂无秘境推进记录。" :limit="2" />
    </section>

    <section class="secret-realm-main">
      <PrimaryActionPanel
        eyebrow="秘境主行动"
        :title="primarySecretAction.title"
        :description="primarySecretAction.description"
        :chips="secretFlowChips"
        :primary-action="primarySecretAction.action"
        :busy="Boolean(acting)"
        :disabled="loading"
        @primary="applyPrimarySecretAction">
        <template #actions>
          <button
            v-if="realm?.canRetreat"
            class="btn btn-danger btn-small"
            type="button"
            :disabled="Boolean(acting)"
            @click="retreat"
          >
            <LogOut :size="14" />
            {{ acting === 'retreat' ? '撤出中' : '撤出秘境' }}
          </button>
        </template>
      </PrimaryActionPanel>

      <section class="secret-run-details">
        <header class="secret-run-summary">
          <div class="secret-run-title">
            <span class="text-label">{{ currentLayerLabel }}</span>
            <strong>{{ runTitle }}</strong>
            <small>{{ currentLayerTitle }}</small>
          </div>
          <span class="tag" :class="realm?.firstClearAvailable ? 'tag-warning' : 'tag-success'">
            {{ !realm ? '入口未开' : realm.firstClearAvailable ? '首通可得' : '首通已记' }}
          </span>
        </header>

        <div class="secret-run-summary__body">
          <p>{{ currentLayerDescription }}</p>
          <div class="secret-progress" aria-label="秘境进度">
            <div class="secret-progress__bar">
              <span :style="{ width: `${progress}%` }" />
            </div>
            <small>{{ progress }}%</small>
          </div>
        </div>

        <div class="secret-run-facts">
          <div class="secret-run-fact">
            <span class="text-label">状态</span>
            <strong>{{ statusText }}</strong>
          </div>
          <div class="secret-run-fact">
            <span class="text-label">层数</span>
            <strong>{{ realm ? `${displayStep}/${realm.stepCount}` : '-' }}</strong>
          </div>
          <div class="secret-run-fact">
            <span class="text-label">时限</span>
            <strong>{{ expiresText }}</strong>
          </div>
          <div class="secret-run-fact">
            <span class="text-label">已获奖励</span>
            <strong>{{ rewards.length }}</strong>
          </div>
        </div>
      </section>

      <div class="secret-rewards">
        <header>
          <span class="text-label">已获奖励</span>
          <strong>{{ rewards.length }}</strong>
        </header>
        <div class="secret-return-strip">
          <span class="text-label">奖励去向</span>
          <strong>{{ rewards.length ? '先整理奖励，再决定变现或继续深入' : '奖励会回到整备循环' }}</strong>
          <small>{{ rewards.length ? '背包承接物品，坊市处理材料，副业把材料转成下一轮补给。' : '秘境不是独立副本，入口来自世界和探索，产出服务修炼、斗法和交易。' }}</small>
        </div>
        <div v-if="rewards.length === 0" class="secret-empty">
          <Sparkles :size="20" />
          <span>暂无已结算奖励。</span>
        </div>
        <div v-else class="secret-reward-list">
          <span v-for="(reward, index) in rewards" :key="index" class="secret-reward-item">{{ reward }}</span>
        </div>
      </div>

      <div class="secret-links">
        <RouterLink class="btn btn-ghost btn-small" to="/world">
          <Flag :size="14" />
          去世界寻找入口
        </RouterLink>
        <RouterLink class="btn btn-ghost btn-small" to="/world?intent=CLUE">
          <Sparkles :size="14" />
          回世界追踪线索
        </RouterLink>
      </div>
    </section>
  </div>
</template>
