<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api, type Achievement, type PlayerProfile, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatAchievementType, formatRarity, formatRewardJson } from '../utils/format'

const emit = defineEmits<{
  'profile-updated': [PlayerProfile]
}>()

const route = useRoute()
const playerStore = usePlayerStore()
const achievements = ref<Achievement[]>([])
const titles = ref<Title[]>([])
const activeView = ref('ACTIVE')
const error = ref('')
const loading = ref(false)
const actingTitleCode = ref('')
const highlightedCode = computed(() => typeof route.query.achievement === 'string' ? route.query.achievement : '')
let refreshQueued = false

const acquiredTitleCount = computed(() => titles.value.filter((t) => t.acquired).length)
const equippedTitle = computed(() => titles.value.find((t) => t.equipped) ?? null)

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

onMounted(() => {
  load()
  addXiuxianEventListener(xiuxianEvents.achievementsUpdated, queueRefresh)
})

onUnmounted(() => {
  removeXiuxianEventListener(xiuxianEvents.achievementsUpdated, queueRefresh)
})
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="split-view">
      <!-- 左侧：成就列表 -->
      <main class="split-pane">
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
        <hr />

        <div class="scroll-area item-list">
          <div v-for="achievement in filteredAchievements" :key="achievement.code"
               :id="`achievement-${achievement.code}`"
               class="item-row item-row--stack"
               :class="{ 'is-highlighted': highlightedCode === achievement.code }">

            <div class="item-row__main">
              <div class="item-row__title justify-between">
                <span class="text-value">{{ achievement.name }}</span>
                <span class="tag">{{ formatAchievementType(achievement.achievementType) }}</span>
                <span class="tag" :class="achievement.completed ? 'tag-success' : ''">{{ achievement.completed ? '已达成' : '修行中' }}</span>
              </div>
              <span class="text-label">{{ rewardText(achievement.rewardJson) }}</span>

              <div v-if="achievement.title" class="text-row">
                <span class="text-label">解锁称号:</span>
                <span class="tag">{{ rarityLabel(achievement.title.rarity) }}</span>
                <span class="text-value">{{ achievement.title.name }}</span>
                <span class="text-label">({{ titleAttrText(achievement.title) }})</span>
              </div>

              <div class="mini-progress">
                <div class="mini-progress__head">
                  <span class="text-label">{{ achievement.completed ? formatTime(achievement.completedAt) : '进度' }}</span>
                  <span class="text-value">{{ achievement.progress }} / {{ achievement.targetCount }}</span>
                </div>
                <div class="mini-progress__track">
                  <span class="mini-progress__fill" :style="{ width: `${progressPercent(achievement)}%` }"></span>
                </div>
              </div>
            </div>
          </div>
          <div v-if="filteredAchievements.length === 0" class="empty-block">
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

        <div v-if="equippedTitle" class="surface-note surface-note--primary surface-note--loose">
          <span class="text-label">当前装配</span>
          <div class="flex-row items-center gap-2">
            <span class="tag tag-primary">{{ rarityLabel(equippedTitle.rarity) }}</span>
            <span class="text-value text-strong">{{ equippedTitle.name }}</span>
          </div>
          <span class="text-label">属性加持: {{ titleAttrText(equippedTitle) }}</span>
        </div>

        <section class="title-catalog">
          <header class="title-catalog__head">
            <span class="text-label">称号名录</span>
            <span class="tag">{{ acquiredTitleCount }} / {{ titles.length }}</span>
          </header>
        <div class="scroll-area item-list title-catalog__list">
          <div v-for="title in titles" :key="title.code" class="item-row">
            <div class="item-row__main">
              <div class="item-row__title">
                <span class="text-value" :class="title.acquired ? 'text-strong' : 'text-muted'">{{ title.name }}</span>
                <span class="tag">{{ rarityLabel(title.rarity) }}</span>
                <span v-if="title.equipped" class="tag tag-success">已装配</span>
                <span v-else-if="title.acquired" class="tag">已获得</span>
              </div>
              <span class="text-label">{{ title.sourceText }}</span>
              <span class="text-label text-sm text-warning">{{ titleAttrText(title) }}</span>
            </div>

            <button class="btn btn-small" :class="title.equipped ? 'btn-ghost' : 'btn-primary'"
                    :disabled="!title.acquired || title.equipped || actingTitleCode === title.code"
                    @click="equipTitle(title.code)">
              {{ title.equipped ? '已装配' : actingTitleCode === title.code ? '装配中' : '装配' }}
            </button>
          </div>
        </div>
        </section>
      </aside>
    </div>
  </div>
</template>
