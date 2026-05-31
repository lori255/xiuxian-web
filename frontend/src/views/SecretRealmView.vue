<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { DoorOpen, Flag, LogOut, MapPinned, Play, RefreshCcw, Route, Sparkles, Trophy } from '@lucide/vue'
import { RouterLink, useRouter } from 'vue-router'
import { api, type NodeWorldMap, type SecretRealm } from '../services/api'
import CompactLog from '../components/CompactLog.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

const router = useRouter()
const realm = ref<SecretRealm | null>(null)
const world = ref<NodeWorldMap | null>(null)
const messages = ref<string[]>([])
const loading = ref(false)
const acting = ref('')
const error = ref('')

type SecretFlow = {
  key: 'prepare' | 'run' | 'claim' | 'return'
  label: string
  title: string
  description: string
  route: string
  action: string
  command: 'start' | 'advance' | 'claim' | 'route'
  active?: boolean
}

const progress = computed(() => {
  if (!realm.value || realm.value.stepCount <= 0) return 0
  return Math.min(100, Math.round((realm.value.currentStep / realm.value.stepCount) * 100))
})

const statusText = computed(() => {
  if (!realm.value) return '尚未进入'
  const labels: Record<string, string> = {
    ACTIVE: '探索中',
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
const currentTile = computed(() => world.value?.currentTile || null)
const entranceTitle = computed(() => realm.value?.realmName || currentNode.value?.name || '未发现入口')
const entranceContext = computed(() => {
  if (!currentNode.value) return '秘境入口来自世界地块、事件链或情报。先在世界地图寻找灵草圃、遗迹等特殊地点。'
  const tileParts = [currentTile.value?.terrainName, currentTile.value?.specialLocationName].filter(Boolean).join(' · ')
  return `${currentNode.value.continentName} / ${currentNode.value.zoneName} · ${currentNode.value.nodeTypeName}${tileParts ? ` · ${tileParts}` : ''}`
})
const entranceHint = computed(() => {
  if (realm.value?.entranceText) return realm.value.entranceText
  if (!currentNode.value) return '当前位置未定位，先回世界地图选择遗迹、灵田或异常地标。'
  if (currentNode.value.nodeType === 'RUINS' || currentNode.value.description.includes('秘境') || currentNode.value.description.includes('遗迹')) return '此地灵机异常，可尝试从当前地块探入口。'
  return '当前地标若没有秘境入口，可先探索线索或回世界地图更换地标。'
})
const rewardReturnRoute = computed(() => rewards.value.length > 0 || realm.value?.canClaim ? '/inventory' : '/world')
const secretFlows = computed<SecretFlow[]>(() => [
  {
    key: 'prepare',
    label: '准备入口',
    title: currentNode.value ? currentNode.value.name : '先定位地标',
    description: entranceHint.value,
    route: currentNode.value ? '/explore' : '/world',
    action: currentNode.value ? '追踪线索' : '看世界',
    command: 'route',
    active: !realm.value && !currentNode.value
  },
  {
    key: 'run',
    label: '进入深入',
    title: realm.value ? `${statusText.value} · ${realm.value.currentStep}/${realm.value.stepCount}` : '尚未开启',
    description: realm.value?.canContinue ? '继续深入会推进下一层并结算本层收益。' : realm.value?.canClaim ? '已到结算节点，先领取本次秘境收益。' : '从当前地块进入，或先探索入口线索。',
    route: '/secret-realm',
    action: realm.value?.canClaim ? '待结算' : realm.value?.canContinue ? '深入' : '尝试进入',
    command: realm.value?.canContinue ? 'advance' : !realm.value ? 'start' : 'route',
    active: Boolean(realm.value?.canContinue) || Boolean(!realm.value && currentNode.value)
  },
  {
    key: 'claim',
    label: '结算奖励',
    title: realm.value?.canClaim ? '可领取本次秘境' : rewards.value.length ? `已获 ${rewards.value.length} 项` : '暂无可结算',
    description: realm.value?.canClaim ? '先领取首通和最终奖励，再回背包分流。' : '秘境结算后奖励会进入背包、坊市和副业链路。',
    route: rewardReturnRoute.value,
    action: realm.value?.canClaim ? '结算并整理' : '看奖励',
    command: realm.value?.canClaim ? 'claim' : 'route',
    active: Boolean(realm.value?.canClaim)
  },
  {
    key: 'return',
    label: '回流整备',
    title: rewards.value.length ? `已获 ${rewards.value.length} 项奖励` : '等待产出',
    description: rewards.value.length ? '把秘境奖励带回背包、坊市和副业，转成下一轮探索补给。' : '秘境收益最终会回到整备、交易和修士成长。',
    route: rewardReturnRoute.value,
    action: rewardReturnRoute.value === '/inventory' ? '整理奖励' : '继续寻路',
    command: 'route',
    active: rewards.value.length > 0 && !realm.value?.canClaim
  }
])

const primarySecretAction = computed(() => {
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
      title: '从当前地块进入秘境',
      description: entranceHint.value,
      action: '进入秘境',
      command: 'start',
      route: '/secret-realm'
    }
  }
  if (rewards.value.length > 0) {
    return {
      label: '奖励回流',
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
    action: currentNode.value ? '去探索' : '去世界',
    command: 'route',
    route: currentNode.value ? '/explore' : '/world'
  }
})
const secretFlowChips = computed(() => [
  primarySecretAction.value.label,
  statusText.value,
  `进度 ${progress.value}%`,
  `奖励 ${rewards.value.length}`
])
const secretFlowStates = computed(() => [
  {
    label: '入口地标',
    title: currentNode.value?.name || '未定位地标',
    description: entranceContext.value
  },
  {
    label: '当前层',
    title: realm.value?.currentTitle || '等待发现',
    description: realm.value ? `${realm.value.currentStep}/${realm.value.stepCount} · ${realm.value.currentType || '入口'}` : expiresText.value
  },
  {
    label: '回流出口',
    title: '世界 / 探索 / 背包 / 坊市',
    description: '入口来自世界，奖励回到整备和交易循环。'
  }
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
    window.dispatchEvent(new CustomEvent('xiuxian:player-updated'))
  } catch (err) {
    error.value = err instanceof Error ? err.message : '秘境结算失败'
  } finally {
    acting.value = ''
  }
}

const applySecretFlow = async (flow: SecretFlow) => {
  if (flow.command === 'start') {
    await start()
    return
  }
  if (flow.command === 'advance') {
    await advance()
    return
  }
  if (flow.command === 'claim') {
    await claim()
    if (!error.value) await router.push(flow.route)
    return
  }
  await router.push(flow.route)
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
          <strong>{{ realm ? `${realm.currentStep}/${realm.stepCount}` : '-' }}</strong>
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
        <Route :size="16" />
        <span>{{ entranceHint }}</span>
      </div>

      <CompactLog class="secret-log-compact" title="秘境记录" :messages="messages" empty-text="进入、推进和结算结果会显示在这里。" :limit="2" />
    </section>

    <section class="secret-realm-main">
      <ModuleFlowPanel
        eyebrow="秘境分流"
        :title="primarySecretAction.title"
        :description="primarySecretAction.description"
        :chips="secretFlowChips"
        :states="secretFlowStates"
        :flows="secretFlows"
        :primary-action="primarySecretAction.action"
        :busy="Boolean(acting)"
        :disabled="loading"
        @primary="applyPrimarySecretAction"
        @flow="applySecretFlow">
        <template #actions>
          <MainlineQuickLinks
            small
            :primary-route="primarySecretAction.route"
            :routes="[primarySecretAction.route, '/world', '/explore', '/inventory', '/market']"
            :labels="{ '/world': '找入口', '/explore': '追线索', '/inventory': '整理奖励', '/market': '坊市流转' }" />
        </template>
      </ModuleFlowPanel>

      <details class="secret-run-details compact-details" :open="Boolean(realm)">
        <summary class="secret-run-details__head">
          <div>
            <span class="text-label">当前 run 详情</span>
            <strong>{{ realm?.currentTitle || '等待发现' }}</strong>
          </div>
          <span class="tag" :class="realm?.firstClearAvailable ? 'tag-warning' : 'tag-success'">
            {{ realm?.firstClearAvailable ? '首通可得' : '首通已记' }}
          </span>
        </summary>

        <header class="secret-hero">
          <div>
            <span class="text-label">当前层</span>
            <h2>{{ realm?.currentTitle || '等待发现' }}</h2>
            <p>{{ realm ? `${realm.entranceText} · ${realm.currentType || '入口'}` : `秘境入口必须来自当前地标的脚下地块。${entranceHint}` }}</p>
          </div>
        </header>

        <div class="secret-progress" aria-label="秘境进度">
          <div class="secret-progress__bar">
            <span :style="{ width: `${progress}%` }" />
          </div>
          <small>{{ progress }}%</small>
        </div>

        <div class="secret-actions">
          <button v-if="!realm" class="secret-action secret-action--primary" type="button" :disabled="Boolean(acting) || loading" @click="start">
            <DoorOpen :size="20" />
            <span>
              <strong>{{ acting === 'start' ? '探入口中' : '从当前地块进入' }}</strong>
              <small>{{ currentNode?.name || '匹配脚下地块的秘境入口' }}</small>
            </span>
          </button>

          <button v-if="realm?.canContinue" class="secret-action secret-action--primary" type="button" :disabled="Boolean(acting)" @click="advance">
            <Play :size="20" />
            <span>
              <strong>{{ acting === 'advance' ? '推进中' : '继续深入' }}</strong>
              <small>进入下一层并结算本层收益</small>
            </span>
          </button>

          <button v-if="realm?.canClaim" class="secret-action secret-action--claim" type="button" :disabled="Boolean(acting)" @click="claim">
            <Trophy :size="20" />
            <span>
              <strong>{{ acting === 'claim' ? '结算中' : '结算秘境' }}</strong>
              <small>领取首通与最终奖励</small>
            </span>
          </button>

          <button v-if="realm?.canRetreat" class="secret-action secret-action--danger" type="button" :disabled="Boolean(acting)" @click="retreat">
            <LogOut :size="20" />
            <span>
              <strong>{{ acting === 'retreat' ? '撤出中' : '撤出秘境' }}</strong>
              <small>结束本次 run，保留已获记录</small>
            </span>
          </button>
        </div>
      </details>

      <div class="secret-rewards">
        <header>
          <span class="text-label">已获奖励</span>
          <strong>{{ rewards.length }}</strong>
        </header>
        <div class="secret-return-strip">
          <span class="text-label">奖励回流</span>
          <strong>{{ rewards.length ? '先整理奖励，再决定变现或继续深入' : '奖励会回到整备循环' }}</strong>
          <small>{{ rewards.length ? '背包承接物品，坊市处理材料，副业把材料转成下一轮补给。' : '秘境不是独立副本，入口来自世界和探索，产出服务修炼、斗法和交易。' }}</small>
        </div>
        <div v-if="rewards.length === 0" class="secret-empty">
          <Sparkles :size="20" />
          <span>暂无已结算奖励。</span>
        </div>
        <div v-else class="secret-reward-list">
          <span v-for="(reward, index) in rewards" :key="index" class="tag tag-primary">{{ reward }}</span>
        </div>
      </div>

      <div class="secret-links">
        <RouterLink class="btn btn-ghost btn-small" to="/world">
          <Flag :size="14" />
          去世界寻找入口
        </RouterLink>
        <RouterLink class="btn btn-ghost btn-small" to="/explore">
          <Sparkles :size="14" />
          追踪事件线索
        </RouterLink>
      </div>
    </section>
  </div>
</template>
