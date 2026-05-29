<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api, type Achievement, type PlayerProfile, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatAchievementType, formatRarity, formatRewardJson } from '../utils/format'

const emit = defineEmits<{
  'profile-updated': [PlayerProfile]
}>()

const route = useRoute()
const playerStore = usePlayerStore()
const achievements = ref<Achievement[]>([])
const titles = ref<Title[]>([])
const activeType = ref('ALL')
const error = ref('')
const loading = ref(false)
const actingTitleCode = ref('')
const highlightedCode = computed(() => typeof route.query.achievement === 'string' ? route.query.achievement : '')
let refreshQueued = false

const completedAchievementCount = computed(() => achievements.value.filter((a) => a.completed).length)
const acquiredTitleCount = computed(() => titles.value.filter((t) => t.acquired).length)
const equippedTitle = computed(() => titles.value.find((t) => t.equipped) ?? null)

const tabs = computed(() => {
  const types = [...new Set(achievements.value.map((a) => a.achievementType))]
  return [{ key: 'ALL', label: '全部' }, ...types.map((type) => ({ key: type, label: formatAchievementType(type) }))]
})

const filteredAchievements = computed(() => {
  if (activeType.value === 'ALL') return achievements.value
  return achievements.value.filter((a) => a.achievementType === activeType.value)
})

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
        <div class="flex-row items-center justify-between" style="margin-bottom: 12px; flex-shrink: 0;">
          <div class="tabs" style="margin-bottom: 0; border: none;">
            <div v-for="tab in tabs" :key="tab.key"
                 class="tab" :class="{ active: activeType === tab.key }"
                 @click="activeType = tab.key">
              {{ tab.label }}
            </div>
          </div>
          <span class="text-label">{{ completedAchievementCount }} / {{ achievements.length }} 已完成</span>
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

        <h3 class="text-label" style="margin-top: 8px;">称号名录</h3>
        <div class="scroll-area flex-col gap-2">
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
      </aside>
    </div>
  </div>
</template>
