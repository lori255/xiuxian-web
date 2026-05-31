<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, type Ranking } from '../services/api'
import { formatRealm } from '../utils/format'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'

const rankingTypes = [
  { key: 'power', label: '战力榜' },
  { key: 'realm', label: '境界榜' },
  { key: 'wealth', label: '财富榜' },
  { key: 'exp', label: '修为榜' },
  { key: 'battle', label: '战斗榜' },
  { key: 'explore', label: '秘境榜' },
  { key: 'sect', label: '宗门榜' }
]

const activeType = ref('power')
const ranking = ref<Ranking | null>(null)
const error = ref('')
const loading = ref(false)
const router = useRouter()

const entries = computed(() => ranking.value?.entries || [])
const topEntry = computed(() => entries.value[0] || null)
const activeRankingLabel = computed(() => rankingTypes.find((type) => type.key === activeType.value)?.label || '榜单')
const rankingSummary = computed(() => {
  const summaries: Record<string, string> = {
    power: '综合战力不是单独堆数值，先检查境界、功法、装备，再用斗法验证。',
    realm: '境界榜回到洞府闭关和破境材料，外出只为补缺口。',
    wealth: '财富榜看资源回流效率，探索所得先经副业或坊市变现。',
    exp: '修为榜以闭关沉淀为主，游历和事件链负责补修为来源。',
    battle: '战斗榜要从地标敌踪、补给和技能配置一起追。',
    explore: '秘境榜不是孤立入口，要靠世界线索、探索事件和秘境结算串起来。',
    sect: '宗门榜看资源点、贡献和宗门供给，不只是点一次宗门页面。'
  }
  return summaries[activeType.value] || summaries.power
})
const chaseConfig = computed(() => {
  const configs: Record<string, { route: string; action: string; focus: string; description: string; supportRoute: string; supportAction: string; supportTitle: string; supportDescription: string }> = {
    power: { route: '/character', action: '调构筑', focus: '战力来自装备、功法和境界', description: '先看修士成长台，补齐功法和装备后再去实战验证。', supportRoute: '/inventory', supportAction: '整理补给', supportTitle: '装备与丹药', supportDescription: '背包会把掉落、丹药和材料转成战力准备。' },
    realm: { route: '/', action: '回洞府', focus: '境界来自闭关与破境', description: '回洞府结算闭关、检查破境材料，再决定是否外出补缺。', supportRoute: '/market', supportAction: '补材料', supportTitle: '破境缺口', supportDescription: '坊市可补齐突破所需材料和消耗。' },
    wealth: { route: '/market', action: '看坊市', focus: '财富来自交易和资源回流', description: '把探索、斗法和秘境收获带回坊市变现。', supportRoute: '/professions', supportAction: '炼制增值', supportTitle: '副业变现', supportDescription: '材料可先通过副业加工，再进入交易循环。' },
    exp: { route: '/', action: '闭关修炼', focus: '修为来自闭关和持续推进', description: '洞府负责沉淀修为，天象好时优先安排闭关。', supportRoute: '/world', supportAction: '找资源', supportTitle: '游历补修为', supportDescription: '世界探索、斗法和事件链也会产出修为与材料。' },
    battle: { route: '/battle', action: '去斗法', focus: '战斗榜来自目标选择和补给', description: '先看斗法准备，再根据地标风险追踪敌踪。', supportRoute: '/inventory', supportAction: '备补给', supportTitle: '战前整备', supportDescription: '丹药、装备耐久和功法配置会影响胜率。' },
    explore: { route: '/secret-realm', action: '进秘境', focus: '秘境榜来自入口、推进和结算', description: '秘境回路会把入口线索、深入层数和奖励回流串起来。', supportRoute: '/explore', supportAction: '追线索', supportTitle: '探索入口', supportDescription: '事件链和地块探索能发现秘境入口。' },
    sect: { route: '/sect', action: '回宗门', focus: '宗门榜来自资源、贡献和补给', description: '宗门事务台会把世界资源点、每日贡献和珍宝阁串起来。', supportRoute: '/world', supportAction: '找资源点', supportTitle: '资源备案', supportDescription: '世界地标资源会回流到宗门资源点。' }
  }
  return configs[activeType.value] || configs.power
})
const primaryRankingAction = computed(() => ({
  label: activeRankingLabel.value,
  title: chaseConfig.value.focus,
  description: rankingSummary.value,
  route: chaseConfig.value.route,
  action: chaseConfig.value.action
}))
const verificationFlow = computed(() => {
  if (activeType.value === 'battle' || activeType.value === 'power') {
    return {
      label: '实战验证',
      title: '提升后回斗法验证',
      description: '调整构筑、补给或资源后，用斗法结果校验强度。',
      route: '/battle',
      action: '去斗法'
    }
  }
  return {
    label: '回到主线',
    title: '回世界继续产生结果',
    description: '追榜判断完成后回世界，继续发现资源、敌踪、秘境入口或宗门线索。',
    route: '/world',
    action: '回世界'
  }
})
const rankingFlows = computed(() => [
  {
    key: 'target',
    label: '榜首参照',
    title: topEntry.value ? `#1 ${topEntry.value.nickname}` : '暂无榜首',
    description: topEntry.value ? `${topEntry.value.metricLabel || '战力'} ${topEntry.value.metricValue ?? topEntry.value.powerScore} · ${realmLabel(topEntry.value.realm)} ${topEntry.value.realmLevel}层` : '榜单刷新后会显示当前目标参照。',
    route: chaseConfig.value.route,
    action: chaseConfig.value.action
  },
  {
    key: 'main',
    label: '追赶主线',
    title: chaseConfig.value.focus,
    description: chaseConfig.value.description,
    route: chaseConfig.value.route,
    action: chaseConfig.value.action
  },
  {
    key: 'support',
    label: '辅助回流',
    title: chaseConfig.value.supportTitle,
    description: chaseConfig.value.supportDescription,
    route: chaseConfig.value.supportRoute,
    action: chaseConfig.value.supportAction
  },
  {
    key: 'verify',
    label: verificationFlow.value.label,
    title: verificationFlow.value.title,
    description: verificationFlow.value.description,
    route: verificationFlow.value.route,
    action: verificationFlow.value.action
  }
])
const rankingFlowChips = computed(() => [
  primaryRankingAction.value.label,
  `${entries.value.length} 名修士`,
  loading.value ? '刷新中' : `更新于 ${formatTime(ranking.value?.updatedAt || null)}`,
  topEntry.value ? `榜首 ${topEntry.value.nickname}` : '暂无榜首'
])
const rankingFlowStates = computed(() => [
  {
    label: '榜首参照',
    title: topEntry.value ? `#1 ${topEntry.value.nickname}` : '暂无榜首',
    description: topEntry.value ? `${topEntry.value.metricLabel || '战力'} ${topEntry.value.metricValue ?? topEntry.value.powerScore}` : '榜单刷新后显示追赶参照。'
  },
  {
    label: '回流出口',
    title: `${chaseConfig.value.supportTitle} / 斗法验证`,
    description: chaseConfig.value.supportDescription
  }
])

const realmLabel = (realm: string) => formatRealm(realm)

const formatTime = (value: string | null) => {
  if (!value) return '暂无'
  return new Intl.DateTimeFormat('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).format(new Date(value))
}

const load = async (type = activeType.value) => {
  loading.value = true
  error.value = ''
  activeType.value = type
  try {
    ranking.value = await api.ranking(type)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '排行榜加载失败'
  } finally {
    loading.value = false
  }
}

const changeRanking = () => load(activeType.value)

const applyRankingFlow = async (route: string) => {
  await router.push(route)
}

onMounted(() => load())
</script>

<template>
  <div class="view-container">
    <div v-if="error" class="global-toast">{{ error }}</div>

    <div class="rankings-page">
      <ModuleFlowPanel
        eyebrow="追榜主行动"
        :title="primaryRankingAction.title"
        :description="primaryRankingAction.description"
        :chips="rankingFlowChips"
        :states="rankingFlowStates"
        :flows="rankingFlows"
        :primary-action="primaryRankingAction.action"
        :busy="loading"
        @primary="applyRankingFlow(primaryRankingAction.route)"
        @flow="(flow) => applyRankingFlow(flow.route)">
        <template #actions>
          <button class="btn btn-ghost" type="button" @click="applyRankingFlow(chaseConfig.supportRoute)">{{ chaseConfig.supportAction }}</button>
          <button class="btn btn-ghost" type="button" @click="applyRankingFlow(verificationFlow.route)">{{ verificationFlow.action }}</button>
        </template>
        <template #state>
          <label class="ranking-type-select">
            <span class="text-label">切换榜单</span>
            <select v-model="activeType" aria-label="切换排行榜" @change="changeRanking">
              <option v-for="type in rankingTypes" :key="type.key" :value="type.key">{{ type.label }}</option>
            </select>
          </label>
        </template>
      </ModuleFlowPanel>

      <section class="ranking-board-section">
        <div class="ranking-board-head">
          <div>
            <span class="text-label">榜单对手</span>
            <strong>{{ activeRankingLabel }}</strong>
          </div>
          <small>{{ entries.length ? '只保留追赶需要看的核心指标' : '等待榜单刷新' }}</small>
        </div>
        <div class="scroll-area text-flow ranking-board">
          <div
            v-for="entry in entries"
            :key="entry.playerId"
            class="ranking-entry-card"
            :class="{ 'ranking-entry-card--top': entry.rank <= 3 }">
            <strong class="ranking-entry-rank">#{{ entry.rank }}</strong>
            <div class="ranking-entry-main">
              <strong>{{ entry.nickname }}</strong>
              <small>{{ realmLabel(entry.realm) }} {{ entry.realmLevel }}层</small>
            </div>
            <div class="ranking-entry-metric">
              <span>{{ entry.metricLabel || '战力' }}</span>
              <strong>{{ entry.metricValue ?? entry.powerScore }}</strong>
            </div>
            <div class="ranking-entry-side">
              <span>战力 {{ entry.powerScore }}</span>
              <span>修为 {{ entry.exp }}</span>
              <span>灵石 {{ entry.spiritStone }}</span>
            </div>
          </div>

          <div v-if="entries.length === 0" class="ranking-empty text-label">
            {{ loading ? '正在整理榜单...' : '暂无可展示的排行数据。' }}
          </div>
        </div>
      </section>

    </div>
  </div>
</template>
