<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api, type Achievement, type PlayerProfile, type RulePreviewItem, type Title } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents } from '../utils/events'
import { formatAchievementType, formatPreviewItems, formatRarity, formatSources } from '../utils/format'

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

type ReputationRow =
  | { kind: 'achievement'; achievement: Achievement }
  | { kind: 'title'; title: Title }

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
const achievementTitleCodes = computed(() => new Set(achievements.value.map((achievement) => achievement.title?.code).filter(Boolean)))
const standaloneTitles = computed(() => titles.value.filter((title) => !achievementTitleCodes.value.has(title.code)))
const reputationRows = computed<ReputationRow[]>(() => {
  const achievementRows = filteredAchievements.value.map((achievement) => ({ kind: 'achievement' as const, achievement }))
  if (activeView.value === 'ACTIVE' || standaloneTitles.value.length === 0) return achievementRows
  const titleRows = standaloneTitles.value
    .filter((title) => activeView.value !== 'DONE' || title.acquired)
    .map((title) => ({ kind: 'title' as const, title }))
  return [...achievementRows, ...titleRows]
})
const visibleReputationCount = computed(() => reputationRows.value.length)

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

const rewardText = (items: RulePreviewItem[]) => formatPreviewItems(items)

const formatTime = (value: string | null) => {
  if (!value) return '未完成'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const progressPercent = (achievement: Achievement) => {
  return Math.min(100, Math.round((achievement.progress / Math.max(1, achievement.targetCount)) * 100))
}

const titleStatusLabel = (title: Title) => {
  if (title.equipped) return '已装配'
  if (title.acquired) return '已获得'
  return '未获得'
}

const titleButtonText = (title: Title) => {
  if (title.equipped) return '已装配'
  if (actingTitleCode.value === title.code) return '装配中'
  return '装配'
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
    const [achievementList, titleList] = await Promise.all([api.achievements(), api.titles()])
    achievements.value = achievementList
    titles.value = titleList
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

    <div class="reputation-page">
      <section class="surface-note surface-note--primary reputation-summary">
        <div>
          <span class="text-label">当前装配</span>
          <strong>{{ equippedTitle?.name || '暂无称号' }}</strong>
          <small>{{ equippedTitle ? titleAttrText(equippedTitle) : '达成带称号的成就后可装配属性加持。' }}</small>
        </div>
        <div>
          <span class="text-label">称号获得</span>
          <strong>{{ acquiredTitleCount }} / {{ titles.length }}</strong>
          <small>{{ activeAchievementMode.label }} · {{ visibleReputationCount }} 项</small>
        </div>
      </section>

      <main class="reputation-list-panel">
        <div class="achievement-view-control">
          <div>
            <span class="text-label">名望视角</span>
            <strong>{{ activeAchievementMode.label }} · {{ visibleReputationCount }} 项</strong>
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

        <div class="scroll-area reputation-grid">
          <div v-for="row in reputationRows" :key="row.kind === 'achievement' ? `achievement-${row.achievement.code}` : `title-${row.title.code}`"
               :id="row.kind === 'achievement' ? `achievement-${row.achievement.code}` : undefined"
               class="reputation-card"
               :class="{ 'is-highlighted': row.kind === 'achievement' && highlightedCode === row.achievement.code }">

            <div v-if="row.kind === 'achievement'" class="reputation-card__body">
              <div class="reputation-card__head">
                <strong>{{ row.achievement.name }}</strong>
                <div class="reputation-card__tags">
                  <span class="tag">{{ formatAchievementType(row.achievement.achievementType) }}</span>
                  <span class="tag" :class="row.achievement.completed ? 'tag-success' : ''">{{ row.achievement.completed ? '已达成' : '修行中' }}</span>
                </div>
              </div>
              <span class="text-label reputation-card__line">{{ rewardText(row.achievement.rewardPreview) }}</span>

              <div v-if="row.achievement.title" class="reputation-title-inline">
                <div>
                  <span class="text-label">解锁称号</span>
                  <div class="reputation-card__tags">
                    <span class="tag">{{ rarityLabel(row.achievement.title.rarity) }}</span>
                    <span class="text-value reputation-title-name">{{ row.achievement.title.name }}</span>
                    <span class="tag" :class="row.achievement.title.equipped ? 'tag-success' : ''">{{ titleStatusLabel(row.achievement.title) }}</span>
                  </div>
                  <span class="text-label reputation-card__line">{{ titleAttrText(row.achievement.title) }}</span>
                </div>
                <button class="btn btn-small" :class="row.achievement.title.equipped ? 'btn-ghost' : 'btn-primary'"
                        :disabled="!row.achievement.title.acquired || row.achievement.title.equipped || actingTitleCode === row.achievement.title.code"
                        @click="equipTitle(row.achievement.title.code)">
                  {{ titleButtonText(row.achievement.title) }}
                </button>
              </div>

              <div class="mini-progress">
                <div class="mini-progress__head">
                  <span class="text-label">{{ row.achievement.completed ? formatTime(row.achievement.completedAt) : '进度' }}</span>
                  <span class="text-value">{{ row.achievement.progress }} / {{ row.achievement.targetCount }}</span>
                </div>
                <div class="mini-progress__track">
                  <span class="mini-progress__fill" :style="{ width: `${progressPercent(row.achievement)}%` }"></span>
                </div>
              </div>
            </div>

            <div v-else class="reputation-card__body">
              <div class="reputation-card__head">
                <strong :class="row.title.acquired ? 'text-strong' : 'text-muted'">{{ row.title.name }}</strong>
                <div class="reputation-card__tags">
                  <span class="tag">{{ rarityLabel(row.title.rarity) }}</span>
                  <span class="tag" :class="row.title.equipped ? 'tag-success' : ''">{{ titleStatusLabel(row.title) }}</span>
                </div>
              </div>
              <span class="text-label reputation-card__line">{{ formatSources(row.title.sources) }}</span>
              <span class="text-label text-sm text-warning reputation-card__line">{{ titleAttrText(row.title) }}</span>
              <button class="btn btn-small self-start" :class="row.title.equipped ? 'btn-ghost' : 'btn-primary'"
                      :disabled="!row.title.acquired || row.title.equipped || actingTitleCode === row.title.code"
                      @click="equipTitle(row.title.code)">
                {{ titleButtonText(row.title) }}
              </button>
            </div>
          </div>
          <div v-if="reputationRows.length === 0" class="empty-block">
            暂无名望记录。
          </div>
        </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
.reputation-page {
  display: grid;
  grid-template-rows: auto minmax(0, 1fr);
  gap: 12px;
  min-height: 0;
  height: 100%;
}

.reputation-summary {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 220px);
  gap: 12px;
  min-width: 0;
}

.reputation-summary > div {
  display: grid;
  gap: 3px;
  min-width: 0;
}

.reputation-summary strong,
.reputation-summary small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.reputation-list-panel {
  display: flex;
  min-height: 0;
  min-width: 0;
  flex-direction: column;
}

.reputation-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 360px));
  align-content: start;
  justify-content: start;
  gap: 10px;
  min-height: 0;
  min-width: 0;
  overflow-x: hidden;
  padding-right: 6px;
}

.reputation-card {
  display: grid;
  min-width: 0;
  min-height: 270px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.reputation-card.is-highlighted {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--color-primary) 28%, transparent);
}

.reputation-card__body {
  display: grid;
  grid-template-rows: auto auto minmax(118px, auto) auto;
  align-content: stretch;
  gap: 10px;
  height: 100%;
  min-width: 0;
}

.reputation-card__head {
  display: grid;
  gap: 6px;
  min-width: 0;
}

.reputation-card__head strong {
  overflow: hidden;
  color: var(--color-text);
  font-size: 15px;
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.reputation-card__tags {
  display: flex;
  min-width: 0;
  max-width: 100%;
  flex-wrap: wrap;
  align-items: center;
  gap: 5px;
}

.reputation-card__tags .tag {
  max-width: min(100%, 142px);
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}

.reputation-card__line {
  display: block;
  max-width: 100%;
  overflow: hidden;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.reputation-title-name {
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.reputation-title-inline {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 8px;
  align-self: start;
  min-width: 0;
  min-height: 112px;
  max-width: 100%;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.reputation-title-inline > div {
  display: grid;
  min-width: 0;
  gap: 6px;
}

.reputation-title-inline .btn,
.reputation-card__body > .btn {
  justify-self: start;
  max-width: min(100%, 160px);
  min-width: 0;
  overflow: hidden;
  padding-right: 8px;
  padding-left: 8px;
  text-overflow: ellipsis;
}

.reputation-card .mini-progress {
  align-self: end;
  min-width: 0;
}

@media (max-width: 760px) {
  .reputation-summary {
    grid-template-columns: 1fr;
  }

  .reputation-title-inline {
    grid-template-columns: 1fr;
    align-items: start;
  }

  .reputation-grid {
    grid-template-columns: 1fr;
  }
}
</style>
