<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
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

const completedAchievementCount = computed(() => achievements.value.filter((achievement) => achievement.completed).length)
const acquiredTitleCount = computed(() => titles.value.filter((title) => title.acquired).length)
const equippedTitle = computed(() => titles.value.find((title) => title.equipped) ?? null)
const tabs = computed(() => {
  const types = [...new Set(achievements.value.map((achievement) => achievement.achievementType))]
  return [{ key: 'ALL', label: '全部' }, ...types.map((type) => ({ key: type, label: achievementTypeLabel(type) }))]
})
const filteredAchievements = computed(() => {
  if (activeType.value === 'ALL') {
    return achievements.value
  }
  return achievements.value.filter((achievement) => achievement.achievementType === activeType.value)
})

const achievementTypeLabel = (type: string) => {
  return formatAchievementType(type)
}

const rarityLabel = (rarity: string) => {
  return formatRarity(rarity)
}

const titleAttrText = (title: Title | null) => {
  if (!title) {
    return '暂无称号加持'
  }
  try {
    const parsed = JSON.parse(title.attrJson || '{}') as Record<string, number>
    const labels: Record<string, string> = {
      hp: '气血',
      mp: '灵力',
      attack: '攻击',
      defense: '防御'
    }
    const parts = Object.entries(parsed)
      .filter(([, value]) => Number(value) > 0)
      .map(([key, value]) => `${labels[key] || key} +${value}`)
    return parts.length ? parts.join(' / ') : '纪念称号'
  } catch {
    return '称号属性待鉴定'
  }
}

const rewardText = (rewardJson: string) => formatRewardJson(rewardJson)

const formatTime = (value: string | null) => {
  if (!value) {
    return '未完成'
  }
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(new Date(value))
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

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>成就称号</strong>
    <span>{{ error || '成就会随探索、战斗、服丹、突破和宗门行为推进，称号装配后会计入角色属性。' }}</span>
  </section>

  <section class="achievement-page">
    <article class="profile-panel achievement-overview">
      <div class="panel-title">
        <h2>收集进度</h2>
        <span>{{ loading ? '刷新中' : `${completedAchievementCount} / ${achievements.length}` }}</span>
      </div>
      <div class="summary-grid">
        <span>已完成<strong>{{ completedAchievementCount }}</strong></span>
        <span>称号获得<strong>{{ acquiredTitleCount }}</strong></span>
        <span>当前称号<strong>{{ equippedTitle?.name || '未装配' }}</strong></span>
      </div>
      <div v-if="equippedTitle" class="current-title">
        <span class="rarity-tag">{{ rarityLabel(equippedTitle.rarity) }}</span>
        <strong>{{ equippedTitle.name }}</strong>
        <small>{{ titleAttrText(equippedTitle) }}</small>
      </div>
    </article>

    <article class="activity-panel achievement-library">
      <div class="panel-title">
        <h2>成就详情</h2>
        <span>{{ filteredAchievements.length }} 项</span>
      </div>
      <div class="tab-row">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          :class="{ active: activeType === tab.key }"
          :disabled="loading"
          @click="activeType = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="achievement-list detail-list">
        <article
          v-for="achievement in filteredAchievements"
          :id="`achievement-${achievement.code}`"
          :key="achievement.code"
          class="achievement-card"
          :class="{ completed: achievement.completed, highlighted: highlightedCode === achievement.code }"
        >
          <div>
            <div class="item-tags">
              <span class="realm-tag">{{ achievementTypeLabel(achievement.achievementType) }}</span>
              <span v-if="achievement.completed" class="status-tag">已完成</span>
              <span v-else class="status-tag warning">进行中</span>
            </div>
            <h3>{{ achievement.name }}</h3>
            <p>{{ rewardText(achievement.rewardJson) }}</p>
            <small v-if="achievement.title">称号：{{ achievement.title.name }} · {{ rarityLabel(achievement.title.rarity) }} · {{ titleAttrText(achievement.title) }}</small>
            <small>完成时间：{{ formatTime(achievement.completedAt) }}</small>
          </div>
          <div class="achievement-progress">
            <span>{{ achievement.progress }} / {{ achievement.targetCount }}</span>
            <div>
              <i :style="{ width: `${progressPercent(achievement)}%` }" />
            </div>
          </div>
        </article>
        <p v-if="filteredAchievements.length === 0" class="empty-hint">{{ loading ? '正在读取成就。' : '当前分类暂无成就。' }}</p>
      </div>
    </article>

    <article class="activity-panel title-library">
      <div class="panel-title">
        <h2>称号库</h2>
        <span>{{ acquiredTitleCount }} / {{ titles.length }}</span>
      </div>
      <section class="title-list">
        <article v-for="title in titles" :key="title.code" class="title-card" :class="{ acquired: title.acquired, equipped: title.equipped }">
          <div>
            <div class="item-tags">
              <span class="rarity-tag">{{ rarityLabel(title.rarity) }}</span>
              <span v-if="title.equipped" class="status-tag">已装配</span>
              <span v-else-if="title.acquired" class="realm-tag">已获得</span>
              <span v-else class="realm-tag">未获得</span>
            </div>
            <h3>{{ title.name }}</h3>
            <p>{{ title.sourceText }}</p>
            <small>{{ titleAttrText(title) }}</small>
          </div>
          <button
            type="button"
            class="small-button"
            :disabled="!title.acquired || title.equipped || actingTitleCode === title.code"
            :title="!title.acquired ? '尚未获得该称号' : title.equipped ? '当前已装配' : ''"
            @click="equipTitle(title.code)"
          >
            {{ title.equipped ? '当前称号' : actingTitleCode === title.code ? '装配中' : '装配' }}
          </button>
        </article>
      </section>
    </article>
  </section>
</template>
