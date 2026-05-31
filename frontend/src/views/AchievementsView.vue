<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api, type Achievement, type PlayerProfile, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatAchievementType, formatRarity, formatRewardJson } from '../utils/format'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'

const emit = defineEmits<{
  'profile-updated': [PlayerProfile]
}>()

const route = useRoute()
const router = useRouter()
const playerStore = usePlayerStore()
const achievements = ref<Achievement[]>([])
const titles = ref<Title[]>([])
const activeView = ref('ACTIVE')
const error = ref('')
const loading = ref(false)
const actingTitleCode = ref('')
const highlightedCode = computed(() => typeof route.query.achievement === 'string' ? route.query.achievement : '')
let refreshQueued = false

const completedAchievementCount = computed(() => achievements.value.filter((a) => a.completed).length)
const acquiredTitleCount = computed(() => titles.value.filter((t) => t.acquired).length)
const equippedTitle = computed(() => titles.value.find((t) => t.equipped) ?? null)
const nextAchievement = computed(() => [...achievements.value]
  .filter((achievement) => !achievement.completed)
  .sort((a, b) => progressPercent(b) - progressPercent(a))[0] || null)
const unclaimedTitleCount = computed(() => titles.value.filter((title) => title.acquired && !title.equipped).length)
const primaryAchievementAction = computed(() => {
  if (unclaimedTitleCount.value > 0) {
    return {
      label: '称号可整备',
      title: `${unclaimedTitleCount.value} 个称号可装配`,
      description: '称号会直接影响修士属性，先把已获得名望转成构筑收益，再回主线推进。',
      action: '查看称号',
      view: 'TITLE'
    }
  }

  const next = nextAchievement.value
  if (next) {
    return {
      label: '下一名望',
      title: next.name,
      description: `${formatAchievementType(next.achievementType)} · ${next.progress}/${next.targetCount}。从这里跳回对应玩法，成就只做路线提示。`,
      action: actionForAchievementType(next.achievementType),
      route: routeForAchievementType(next.achievementType)
    }
  }

  return {
    label: '回到主线',
    title: '名望目标已清，继续产生新记录',
    description: '回世界、洞府或斗法推进下一轮结果，新的成就会从主循环自然沉淀。',
    action: '去世界',
    route: '/world'
  }
})

const routeForAchievementType = (type: string) => {
  if (type.includes('BATTLE')) return '/battle'
  if (type.includes('EXPLORE')) return '/explore'
  if (type.includes('REALM') || type.includes('CULTIVATION') || type.includes('BREAKTHROUGH')) return '/'
  if (type.includes('SECT')) return '/sect'
  if (type.includes('WEALTH') || type.includes('MARKET')) return '/market'
  if (type.includes('SKILL') || type.includes('POWER')) return '/character'
  return '/world'
}

const actionForAchievementType = (type: string) => {
  if (type.includes('BATTLE')) return '去斗法'
  if (type.includes('EXPLORE')) return '去探索'
  if (type.includes('REALM') || type.includes('CULTIVATION') || type.includes('BREAKTHROUGH')) return '回洞府'
  if (type.includes('SECT')) return '回宗门'
  if (type.includes('WEALTH') || type.includes('MARKET')) return '看坊市'
  if (type.includes('SKILL') || type.includes('POWER')) return '调构筑'
  return '去世界'
}

const achievementFlows = computed(() => {
  const next = nextAchievement.value
  const targetRoute = next ? routeForAchievementType(next.achievementType) : '/world'
  return [
    {
      key: 'target',
      label: '下一目标',
      title: next ? next.name : '成就已清',
      description: next ? `${formatAchievementType(next.achievementType)} · 进度 ${next.progress}/${next.targetCount}` : '继续主循环会沉淀新的名望目标。',
      route: targetRoute,
      action: next ? actionForAchievementType(next.achievementType) : '去世界'
    },
    {
      key: 'title',
      label: '称号收益',
      title: equippedTitle.value ? equippedTitle.value.name : '未装配称号',
      description: equippedTitle.value ? titleAttrText(equippedTitle.value) : unclaimedTitleCount.value ? `${unclaimedTitleCount.value} 个称号可考虑装配。` : '完成成就后可获得称号属性。',
      route: '/character',
      action: '回修士'
    },
    {
      key: 'loop',
      label: '名望回流',
      title: `${completedAchievementCount.value}/${achievements.value.length} 已达成`,
      description: '名望不是单独刷表，来自修炼、游历、斗法、宗门和经营的长期结果。',
      route: '/records',
      action: '看记录'
    },
    {
      key: 'mainline',
      label: '回到主线',
      title: '继续产生新的名望来源',
      description: '成就只做目标提示，下一步仍回世界、洞府或斗法推进主循环。',
      route: targetRoute,
      action: next ? actionForAchievementType(next.achievementType) : '去世界'
    }
  ]
})
const achievementFlowChips = computed(() => [
  primaryAchievementAction.value.label,
  `成就 ${completedAchievementCount.value} / ${achievements.value.length}`,
  `称号 ${acquiredTitleCount.value} / ${titles.value.length}`,
  `待装配 ${unclaimedTitleCount.value}`
])
const achievementFlowStates = computed(() => [
  {
    label: '当前装配',
    title: equippedTitle.value?.name || '未装配称号',
    description: titleAttrText(equippedTitle.value)
  },
  {
    label: '下一目标',
    title: nextAchievement.value?.name || '暂无未完成目标',
    description: nextAchievement.value ? `${formatAchievementType(nextAchievement.value.achievementType)} · ${nextAchievement.value.progress}/${nextAchievement.value.targetCount}` : '继续主循环沉淀名望'
  },
  {
    label: '回流出口',
    title: '记录 / 构筑 / 世界 / 洞府',
    description: '名望只负责指路，收益最后回到属性、复盘和下一轮行动。'
  }
])

const achievementViewModes = [
  { key: 'ACTIVE', label: '推进中', description: '优先处理接近完成的目标。' },
  { key: 'DONE', label: '已达成', description: '查看已沉淀的名望来源。' },
  { key: 'TITLE', label: '有称号', description: '只看会影响称号和属性的目标。' },
  { key: 'ALL', label: '完整清单', description: '完整成就清单。' }
]

const filteredAchievements = computed(() => {
  if (activeView.value === 'ACTIVE') return achievements.value.filter((a) => !a.completed).sort((a, b) => progressPercent(b) - progressPercent(a))
  if (activeView.value === 'DONE') return achievements.value.filter((a) => a.completed)
  if (activeView.value === 'TITLE') return achievements.value.filter((a) => Boolean(a.title))
  return achievements.value
})

const activeAchievementMode = computed(() => achievementViewModes.find((mode) => mode.key === activeView.value) || achievementViewModes[0])

const rarityLabel = (rarity: string) => formatRarity(rarity)

const titleAttrText = (title: Title | null) => {
  if (!title) return '暂无称号加持'
  try {
    const parsed = JSON.parse(title.attrJson || '{}') as Record<string, number>
    const labels: Record<string, string> = { hp: '气血', mp: '灵力', attack: '攻击', defense: '防御' }
    const parts = Object.entries(parsed).filter(([, v]) => Number(v) > 0).map(([k, v]) => `${labels[k] || k} +${v}`)
    return parts.length ? parts.join(' / ') : '纪念称号'
  } catch { return '称号属性待鉴定' }
}

const rewardText = (rewardJson: string) => formatRewardJson(rewardJson)

const formatTime = (value: string | null) => {
  if (!value) return '未完成'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const progressPercent = (achievement: Achievement) => {
  return Math.min(100, Math.round((achievement.progress / Math.max(1, achievement.targetCount)) * 100))
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const [achievementList, titleList] = await Promise.all([api.achievements(), api.titles()])
    achievements.value = achievementList
    titles.value = titleList
    await nextTick()
    if (highlightedCode.value) {
      document.getElementById(`achievement-${highlightedCode.value}`)?.scrollIntoView({ block: 'center' })
    }
  } catch (err) {
    error.value = err instanceof Error ? err.message : '成就加载失败'
  } finally {
    loading.value = false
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

const equipTitle = async (titleCode: string) => {
  actingTitleCode.value = titleCode
  error.value = ''
  try {
    const profile = await api.equipTitle(titleCode)
    playerStore.setPlayer(profile)
    emit('profile-updated', profile)
    titles.value = await api.titles()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '称号装配失败'
  } finally {
    actingTitleCode.value = ''
  }
}

const applyAchievementFlow = async (routeTarget: string) => {
  await router.push(routeTarget)
}

const applyPrimaryAchievementAction = async () => {
  const action = primaryAchievementAction.value
  if ('view' in action && action.view) {
    activeView.value = action.view
    return
  }
  if ('route' in action && action.route) await router.push(action.route)
}

onMounted(() => {
  load()
  window.addEventListener('xiuxian:achievements-updated', queueRefresh)
})

onUnmounted(() => {
  window.removeEventListener('xiuxian:achievements-updated', queueRefresh)
})
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="split-view">
      <!-- 左侧：成就列表 -->
      <main class="split-pane">
        <ModuleFlowPanel
          eyebrow="名望主行动"
          :title="primaryAchievementAction.title"
          :description="primaryAchievementAction.description"
          :chips="achievementFlowChips"
          :states="achievementFlowStates"
          :flows="achievementFlows"
          :primary-action="primaryAchievementAction.action"
          :busy="loading"
          @primary="applyPrimaryAchievementAction"
          @flow="(flow) => applyAchievementFlow(flow.route)">
          <template #actions>
            <button class="btn btn-ghost" type="button" @click="activeView = 'ACTIVE'">看推进中</button>
            <button class="btn btn-ghost" type="button" @click="activeView = 'TITLE'">看称号</button>
            <MainlineQuickLinks :routes="['/records', '/world']" />
          </template>
        </ModuleFlowPanel>

        <div class="achievement-view-control">
          <div>
            <span class="text-label">名望视角</span>
            <strong>{{ activeAchievementMode.label }} · {{ filteredAchievements.length }} 项</strong>
            <small>{{ activeAchievementMode.description }}</small>
          </div>
          <label class="achievement-mode-select">
            <span class="text-label">切换</span>
            <select v-model="activeView" aria-label="切换成就名望视角">
              <option v-for="mode in achievementViewModes" :key="mode.key" :value="mode.key">{{ mode.label }}</option>
            </select>
          </label>
        </div>
        <hr style="margin-top: 0;" />

        <div class="scroll-area text-flow">
          <div v-for="achievement in filteredAchievements" :key="achievement.code"
               :id="`achievement-${achievement.code}`"
               class="list-item"
               style="margin-bottom: 12px; align-items: flex-start;"
               :style="highlightedCode === achievement.code ? 'border: 1px solid var(--color-primary);' : ''">

            <div class="flex-col gap-2" style="flex: 1;">
              <div class="flex-row items-center justify-between">
                <span class="text-value">{{ achievement.name }} <span class="tag" style="margin-left: 8px;">{{ formatAchievementType(achievement.achievementType) }}</span></span>
                <span class="tag" :class="achievement.completed ? 'tag-success' : ''">{{ achievement.completed ? '已达成' : '修行中' }}</span>
              </div>
              <span class="text-label" style="font-size: 12px;">{{ rewardText(achievement.rewardJson) }}</span>

              <div v-if="achievement.title" class="text-row items-center" style="font-size: 12px;">
                <span class="text-label">解锁称号:</span>
                <span class="tag">{{ rarityLabel(achievement.title.rarity) }}</span>
                <span class="text-value">{{ achievement.title.name }}</span>
                <span class="text-label">({{ titleAttrText(achievement.title) }})</span>
              </div>

              <!-- 进度条简易实现 -->
              <div class="flex-col gap-1" style="margin-top: 4px;">
                <div class="flex-row justify-between" style="font-size: 11px;">
                  <span class="text-label">{{ achievement.completed ? formatTime(achievement.completedAt) : '进度' }}</span>
                  <span class="text-value">{{ achievement.progress }} / {{ achievement.targetCount }}</span>
                </div>
                <div style="height: 4px; background: var(--color-border); border-radius: 2px; overflow: hidden;">
                  <div :style="`height: 100%; background: var(--color-primary); width: ${progressPercent(achievement)}%;`"></div>
                </div>
              </div>
            </div>
          </div>
          <div v-if="filteredAchievements.length === 0" class="text-label" style="text-align: center; padding: 40px 0;">
            暂无成就。
          </div>
        </div>
      </main>

      <!-- 右侧：称号库 -->
      <aside class="split-pane text-flow">
        <div class="flex-row items-center justify-between">
          <h2>名扬四海</h2>
          <span class="text-label">称号获得 {{ acquiredTitleCount }} / {{ titles.length }}</span>
        </div>
        <hr />

        <div v-if="equippedTitle" class="flex-col gap-2" style="margin-bottom: 16px; padding: 16px; border: 1px solid var(--color-primary-soft); border-radius: 8px; background: color-mix(in srgb, var(--color-primary) 5%, transparent);">
          <span class="text-label">当前装配</span>
          <div class="flex-row items-center gap-2">
            <span class="tag tag-primary">{{ rarityLabel(equippedTitle.rarity) }}</span>
            <span class="text-value" style="font-size: 16px;">{{ equippedTitle.name }}</span>
          </div>
          <span class="text-label" style="font-size: 13px;">属性加持: {{ titleAttrText(equippedTitle) }}</span>
        </div>

        <details class="title-catalog compact-details">
          <summary class="title-catalog__head">
            <span class="text-label">称号名录</span>
            <span class="tag">{{ acquiredTitleCount }} / {{ titles.length }}</span>
          </summary>
        <div class="scroll-area flex-col gap-2 title-catalog__list">
          <div v-for="title in titles" :key="title.code" class="list-item">
            <div class="flex-col gap-1" style="flex: 1;">
              <div class="flex-row items-center gap-2">
                <span class="text-value" :style="title.acquired ? 'color: var(--color-text);' : 'color: var(--color-muted);'">{{ title.name }}</span>
                <span class="tag">{{ rarityLabel(title.rarity) }}</span>
                <span v-if="title.equipped" class="tag tag-success">已装配</span>
                <span v-else-if="title.acquired" class="tag">已获得</span>
              </div>
              <span class="text-label" style="font-size: 12px;">{{ title.sourceText }}</span>
              <span class="text-label" style="font-size: 12px; color: var(--color-warning);">{{ titleAttrText(title) }}</span>
            </div>

            <button class="btn btn-small" :class="title.equipped ? 'btn-ghost' : 'btn-primary'"
                    :disabled="!title.acquired || title.equipped || actingTitleCode === title.code"
                    @click="equipTitle(title.code)">
              {{ title.equipped ? '已装配' : actingTitleCode === title.code ? '装配中' : '装配' }}
            </button>
          </div>
        </div>
        </details>
      </aside>
    </div>
  </div>
</template>
