<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Gavel, MessageSquare, RefreshCcw, ScrollText, ShieldQuestion } from '@lucide/vue'
import { api, type SocialCard } from '../services/api'
import { resultRouteShortLabel } from '../utils/resultRoute'
import ListItem from '../components/ListItem.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

const router = useRouter()
const cards = ref<SocialCard[]>([])
const activeType = ref<'ALL' | 'INTEL' | 'ASSIST' | 'AUCTION'>('ALL')
const loading = ref(false)
const error = ref('')

const socialModes = [
  { key: 'ALL', label: '全部消息', description: '情报、求援和交易传闻同屏看，按可执行行动处理。' },
  { key: 'INTEL', label: '情报线索', description: '探索、世界传闻和事件链产出的线索。' },
  { key: 'ASSIST', label: '求援委托', description: '战斗、宗门或世界事件接成可执行目标。' },
  { key: 'AUCTION', label: '交易传闻', description: '竞拍和行商消息回流到坊市、背包和副业。' }
]

const filteredCards = computed(() => {
  if (activeType.value === 'ALL') return cards.value
  return cards.value.filter((card) => card.cardType === activeType.value)
})
const activeSocialMode = computed(() => socialModes.find((mode) => mode.key === activeType.value) || socialModes[0])
const intelCards = computed(() => cards.value.filter((card) => card.cardType === 'INTEL'))
const assistCards = computed(() => cards.value.filter((card) => card.cardType === 'ASSIST'))
const auctionCards = computed(() => cards.value.filter((card) => card.cardType === 'AUCTION'))
const actionableCards = computed(() => cards.value.filter((card) => card.routeTarget))
const primarySocialCard = computed(() => actionableCards.value[0] || null)

const socialFlows = computed(() => [
  {
    key: 'intel',
    label: '情报线索',
    title: intelCards.value.length ? `${intelCards.value.length} 条可追踪` : '暂无新线索',
    description: intelCards.value[0]?.summary || '探索、世界传闻和事件链产出的线索会在这里汇总。',
    route: intelCards.value[0]?.routeTarget || '/explore',
    tab: 'INTEL' as const,
    action: intelCards.value.length ? resultRouteShortLabel(intelCards.value[0].routeTarget) : '去探索',
    active: activeType.value === 'INTEL' || primarySocialAction.value.tab === 'INTEL'
  },
  {
    key: 'assist',
    label: '求援委托',
    title: assistCards.value.length ? `${assistCards.value.length} 条待处理` : '暂无求援',
    description: assistCards.value[0]?.summary || '求援会把战斗、宗门或世界事件接成可执行目标。',
    route: assistCards.value[0]?.routeTarget || '/world',
    tab: 'ASSIST' as const,
    action: assistCards.value.length ? resultRouteShortLabel(assistCards.value[0].routeTarget) : '看世界',
    active: activeType.value === 'ASSIST' || primarySocialAction.value.tab === 'ASSIST'
  },
  {
    key: 'trade',
    label: '交易传闻',
    title: auctionCards.value.length ? `${auctionCards.value.length} 条行情` : '暂无行情',
    description: auctionCards.value[0]?.summary || '竞拍和行商消息会回流到坊市、背包和副业。',
    route: auctionCards.value[0]?.routeTarget || '/market',
    tab: 'AUCTION' as const,
    action: auctionCards.value.length ? resultRouteShortLabel(auctionCards.value[0].routeTarget) : '去坊市',
    active: activeType.value === 'AUCTION' || primarySocialAction.value.tab === 'AUCTION'
  },
  {
    key: 'mainline',
    label: '回到主线',
    title: actionableCards.value.length ? `${actionableCards.value.length} 条消息可执行` : '回洞府整理下一步',
    description: '传闻处理完后回洞府或世界，把线索变成修炼、探索、斗法和交易的下一轮行动。',
    route: '/',
    tab: 'ALL' as const,
    action: '回洞府',
    active: actionableCards.value.length === 0
  }
])

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    cards.value = await api.socialCards()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '社交消息加载失败'
  } finally {
    loading.value = false
  }
}

const formatTime = (value: string | null) => {
  if (!value) return '时间未知'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const iconFor = (card: SocialCard) => {
  if (card.cardType === 'AUCTION') return Gavel
  if (card.cardType === 'ASSIST') return ShieldQuestion
  if (card.cardType === 'INTEL') return ScrollText
  return MessageSquare
}

const actionRoute = (card: SocialCard, action: string) => {
  if (action.includes('备战')) return '/battle'
  return card.routeTarget || '/'
}

const go = async (card: SocialCard, action: string) => {
  await router.push(actionRoute(card, action))
}

const primarySocialAction = computed(() => {
  const card = primarySocialCard.value
  if (card) {
    const action = card.actions[0] || '前往'
    const route = actionRoute(card, action)
    return {
      label: card.cardTypeName,
      title: card.title,
      description: card.summary,
      action: action === '前往' ? resultRouteShortLabel(route) : action,
      route,
      tab: card.cardType as 'INTEL' | 'ASSIST' | 'AUCTION'
    }
  }

  if (intelCards.value.length > 0) {
    return {
      label: '情报线索',
      title: intelCards.value[0].title,
      description: intelCards.value[0].summary,
      action: '去探索',
      route: intelCards.value[0].routeTarget || '/explore',
      tab: 'INTEL' as const
    }
  }

  return {
    label: '回到主线',
    title: '暂无可执行传闻',
    description: '先回世界或洞府推进主线，新的情报、求援和交易消息会在这里汇总。',
    action: '看世界',
    route: '/world',
    tab: 'ALL' as const
  }
})
const socialFlowChips = computed(() => [
  primarySocialAction.value.label,
  `可执行 ${actionableCards.value.length}`,
  `情报 ${intelCards.value.length}`,
  `交易 ${auctionCards.value.length}`
])
const socialFlowStates = computed(() => [
  {
    label: '当前队列',
    title: `${filteredCards.value.length} 条消息`,
    description: `${activeSocialMode.value.label} · ${activeSocialMode.value.description}`
  },
  {
    label: '优先消息',
    title: primarySocialCard.value?.sourceName || '系统消息',
    description: primarySocialCard.value?.tags.slice(0, 3).join(' / ') || '暂无标签'
  },
  {
    label: '回流出口',
    title: '世界 / 探索 / 斗法 / 坊市',
    description: '传闻只负责发现线索，行动结果回到记录、背包和整备循环。'
  }
])

const applyPrimarySocialAction = async () => {
  activeType.value = primarySocialAction.value.tab
  await router.push(primarySocialAction.value.route)
}

const openFlowRoute = async (flow: { route: string; tab?: 'ALL' | 'INTEL' | 'ASSIST' | 'AUCTION' }) => {
  if (flow.tab) activeType.value = flow.tab
  if (flow.route) await router.push(flow.route)
}

onMounted(load)
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="social-page">
      <ModuleFlowPanel
        eyebrow="消息主行动"
        :title="primarySocialAction.title"
        :description="primarySocialAction.description"
        :chips="socialFlowChips"
        :states="socialFlowStates"
        :flows="socialFlows"
        :primary-action="primarySocialAction.action"
        :busy="loading"
        @primary="applyPrimarySocialAction"
        @flow="openFlowRoute">
        <template #actions>
          <MainlineQuickLinks
            small
            :primary-route="primarySocialAction.route"
            :routes="[primarySocialAction.route, '/world', '/explore', '/battle', '/market', '/']"
            :labels="{ '/world': '看世界', '/explore': '去探索', '/battle': '去斗法', '/market': '去坊市', '/': '回洞府' }" />
          <button class="btn btn-ghost" type="button" @click="activeType = 'INTEL'">看情报</button>
          <button class="btn btn-ghost" type="button" @click="activeType = 'ASSIST'">看求援</button>
          <button class="btn btn-ghost" type="button" @click="activeType = 'AUCTION'">看交易</button>
        </template>
      </ModuleFlowPanel>

      <header class="social-toolbar">
        <div class="social-view-control">
          <div>
            <span class="text-label">消息视角</span>
            <strong>{{ activeSocialMode.label }} · {{ filteredCards.length }} 条</strong>
            <small>{{ activeSocialMode.description }}</small>
          </div>
          <label class="social-mode-select">
            <span class="text-label">切换</span>
            <select v-model="activeType" aria-label="切换社交消息视角">
              <option v-for="mode in socialModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
            </select>
          </label>
        </div>
        <button class="icon-button" type="button" title="刷新" :disabled="loading" @click="load">
          <RefreshCcw :size="18" />
        </button>
      </header>

      <div class="scroll-area text-flow social-feed">
        <ListItem v-for="card in filteredCards" :key="card.id" style="margin-bottom: 10px; align-items: flex-start;">
          <div class="social-card">
            <div class="social-card__icon">
              <component :is="iconFor(card)" :size="20" />
            </div>

            <div class="social-card__body">
              <div class="social-card__head">
                <div class="social-card__title">
                  <strong>{{ card.title }}</strong>
                  <span class="tag tag-primary">{{ card.cardTypeName }}</span>
                </div>
                <span class="text-label">{{ formatTime(card.createdAt) }}</span>
              </div>

              <p class="text-label social-card__summary">{{ card.summary }}</p>

              <div class="social-card__meta">
                <span class="tag">{{ card.sourceName || '系统消息' }}</span>
                <span v-for="tag in card.tags.slice(0, 4)" :key="tag" class="tag">{{ tag }}</span>
              </div>

              <div class="social-card__actions">
                <button
                  v-for="action in card.actions"
                  :key="action"
                  class="btn btn-small"
                  :class="action === '前往' || action.includes('查看') || action.includes('进入') ? 'btn-primary' : 'btn-ghost'"
                  type="button"
                  @click="go(card, action)"
                >
                  {{ action === '前往' ? resultRouteShortLabel(card.routeTarget) : action }}
                </button>
              </div>
            </div>
          </div>
        </ListItem>

        <div v-if="filteredCards.length === 0" class="notification-empty">
          <MessageSquare :size="22" />
          <strong>{{ loading ? '整理消息中' : '暂无消息' }}</strong>
          <span>情报、求援和竞拍建议会在这里汇总。</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.social-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 100%;
  min-height: 0;
}

.social-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-shrink: 0;
}

.social-view-control {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(180px, 240px);
  align-items: center;
  gap: 12px;
  flex: 1;
  min-width: 0;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.social-view-control > div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.social-view-control strong,
.social-view-control small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.social-view-control strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.social-view-control small {
  color: var(--color-muted);
  font-size: 12px;
}

.social-mode-select {
  display: grid;
  gap: 5px;
  min-width: 0;
}

.social-mode-select select {
  width: 100%;
}

.social-feed {
  flex: 1;
  min-height: 0;
}

.social-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  width: 100%;
  min-width: 0;
}

.social-card__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  color: var(--color-primary);
  background: var(--color-surface-muted);
  flex: 0 0 auto;
}

.social-card__body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.social-card__head,
.social-card__title,
.social-card__meta,
.social-card__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.social-card__head {
  justify-content: space-between;
}

.social-card__title {
  flex-wrap: wrap;
}

.social-card__summary {
  margin: 0;
  overflow-wrap: anywhere;
}

.social-card__meta,
.social-card__actions {
  flex-wrap: wrap;
}

@media (max-width: 720px) {
  .social-toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .social-view-control {
    grid-template-columns: 1fr;
  }

  .social-view-control strong,
  .social-view-control small {
    white-space: normal;
  }

  .social-card__head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
