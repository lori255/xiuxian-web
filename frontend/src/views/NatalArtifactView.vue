<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Flame, Hammer, RotateCcw, Sparkles } from '@lucide/vue'
import { api, type NatalArtifactOption, type NatalArtifactStatus, type NatalForgeResult } from '../services/api'
import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'

const status = ref<NatalArtifactStatus | null>(null)
const loading = ref(false)
const acting = ref('')
const error = ref('')
const lastForge = ref<NatalForgeResult | null>(null)
const selectedAwakenArtifactCode = ref('')
const selectedReforgeArtifactCode = ref('')

const awakened = computed(() => Boolean(status.value?.awakened))
const dormant = computed(() => Boolean(status.value?.dormant))
const cost = computed(() => status.value?.nextStageCost || null)
const atMaxStage = computed(() => Boolean(status.value && status.value.stage >= 10))
const artifactOptions = computed(() => status.value?.availableArtifacts || [])

const canForge = computed(() => {
  const c = cost.value
  if (!c || !awakened.value || dormant.value) return false
  return c.stageCapAllows
    && c.ownedMain >= c.mainMaterialCount
    && c.ownedAux >= c.auxMaterialCount
    && c.ownedSpiritStone >= c.spiritStoneCost
})

const canAwakenSelection = computed(() => Boolean(status.value?.canAwaken && selectedAwakenArtifactCode.value))

const canReforgeSelection = computed(() => {
  if (!awakened.value || !selectedReforgeArtifactCode.value) return false
  if (dormant.value) return true
  return selectedReforgeArtifactCode.value !== status.value?.artifactCode
})

const forgeBlockReason = computed(() => {
  const c = cost.value
  if (!c) return ''
  if (!c.stageCapAllows) return `境界不足，当前境界最多淬至 ${status.value?.stageCap ?? 0} 阶`
  if (c.ownedMain < c.mainMaterialCount) return `主材不足（${c.ownedMain}/${c.mainMaterialCount}）`
  if (c.ownedAux < c.auxMaterialCount) return `偏好灵纹不足（${c.ownedAux}/${c.auxMaterialCount}）`
  if (c.ownedSpiritStone < c.spiritStoneCost) return `灵石不足（${c.ownedSpiritStone}/${c.spiritStoneCost}）`
  return ''
})

const ensureSelections = () => {
  const options = artifactOptions.value
  if (!options.length) {
    selectedAwakenArtifactCode.value = ''
    selectedReforgeArtifactCode.value = ''
    return
  }
  if (!awakened.value && !options.some(option => option.artifactCode === selectedAwakenArtifactCode.value)) {
    selectedAwakenArtifactCode.value = options[0].artifactCode
  }
  const current = status.value?.artifactCode
  const preferredReforge = dormant.value
    ? options.find(option => option.artifactCode === current) || options[0]
    : options.find(option => option.artifactCode !== current) || options[0]
  if (!options.some(option => option.artifactCode === selectedReforgeArtifactCode.value)) {
    selectedReforgeArtifactCode.value = preferredReforge.artifactCode
  }
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    status.value = await api.natalArtifact()
    ensureSelections()
  } catch (err) {
    error.value = err instanceof Error ? err.message : '本命法宝加载失败'
  } finally {
    loading.value = false
  }
}

const runAction = async (key: string, action: () => Promise<unknown>) => {
  if (acting.value) return
  acting.value = key
  error.value = ''
  try {
    const result = await action()
    if (key === 'forge' && result && typeof result === 'object' && 'success' in result) {
      lastForge.value = result as NatalForgeResult
      status.value = (result as NatalForgeResult).status
    } else {
      status.value = result as NatalArtifactStatus
    }
    ensureSelections()
    emitXiuxianEvent(xiuxianEvents.inventoryUpdated)
    emitXiuxianEvent(xiuxianEvents.playerUpdated)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '操作失败'
  } finally {
    acting.value = ''
  }
}

const selectAwakenArtifact = (option: NatalArtifactOption) => {
  selectedAwakenArtifactCode.value = option.artifactCode
}

const selectReforgeArtifact = (option: NatalArtifactOption) => {
  selectedReforgeArtifactCode.value = option.artifactCode
}

const awaken = () => {
  if (!selectedAwakenArtifactCode.value) return
  return runAction('awaken', () => api.natalAwaken(selectedAwakenArtifactCode.value))
}
const forge = () => runAction('forge', () => api.natalForge())
const reforge = () => {
  if (!selectedReforgeArtifactCode.value) return
  return runAction('reforge', () => api.natalReforge(selectedReforgeArtifactCode.value))
}

onMounted(load)
</script>

<template>
  <div class="natal-view">
    <header class="natal-header">
      <div class="title">
        <Sparkles :size="20" />
        <h1>本命法宝</h1>
      </div>
      <p class="subtitle">长期绑定的本命之器，认主时选择方向，后续通过淬炼与重铸推进。</p>
    </header>

    <p v-if="error" class="banner error">{{ error }}</p>
    <p v-if="loading && !status" class="banner">加载中……</p>

    <!-- 未认主 -->
    <section v-if="status && !awakened" class="card">
      <h2>尚未认主</h2>
      <p class="muted">持有法宝胚后，可直接选择一件本命法宝认主。认主后长期绑定，后续改换需要重铸本源。</p>
      <div v-if="artifactOptions.length" class="option-grid">
        <button
          v-for="option in artifactOptions"
          :key="option.artifactCode"
          type="button"
          class="artifact-option"
          :class="{ selected: selectedAwakenArtifactCode === option.artifactCode }"
          @click="selectAwakenArtifact(option)"
        >
          <span>{{ option.name }}</span>
          <small>{{ option.description }}</small>
        </button>
      </div>
      <ul class="cond">
        <li>持有法宝胚：{{ status.embryoCount }}</li>
        <li>可选本命法宝：{{ artifactOptions.length }}</li>
      </ul>
      <button class="primary" :disabled="!canAwakenSelection || acting === 'awaken'" @click="awaken">
        {{ acting === 'awaken' ? '认主中…' : '认主本命法宝' }}
      </button>
      <p v-if="!status.canAwaken" class="muted small">认主条件：持有法宝胚，并且存在已开放的本命法宝。法宝胚可在世界 Boss 主力档首次达成时获得。</p>
    </section>

    <!-- 已认主 -->
    <template v-if="status && awakened">
      <section class="card artifact">
        <div class="artifact-head">
          <Flame :size="22" />
          <div>
            <h2>{{ status.name }}<span v-if="dormant" class="dormant">（休眠）</span></h2>
            <p class="muted">{{ status.description }}</p>
          </div>
          <div class="stage-badge">{{ status.stage }} / {{ status.stageCap }} 阶</div>
        </div>
        <div class="stars">
          <span v-for="n in 10" :key="n" class="star" :class="{ on: n <= status.stage, cap: n <= status.stageCap }">★</span>
        </div>
        <div class="bonus-grid">
          <div><span>气血</span><b>+{{ status.hpBonus }}</b></div>
          <div><span>灵力</span><b>+{{ status.mpBonus }}</b></div>
          <div><span>攻击</span><b>+{{ status.attackBonus }}</b></div>
          <div><span>防御</span><b>+{{ status.defenseBonus }}</b></div>
          <div><span>里程碑</span><b>全属性 +{{ status.milestonePercent }}%</b></div>
        </div>
        <p v-if="dormant" class="banner warn">法宝处于休眠状态，加成与本命技能暂不生效。可通过重铸本源唤醒，或改换为新的本命法宝。</p>
      </section>

      <!-- 锻造 -->
      <section v-if="!atMaxStage && cost" class="card forge">
        <h2><Hammer :size="18" /> 淬炼至 {{ cost.targetStage }} 阶</h2>
        <div class="rate-row">
          <div class="rate">
            <span class="label">成功率</span>
            <b class="big" :class="{ pity: cost.pityReady }">{{ cost.effectiveSuccessPercent }}%</b>
            <span v-if="cost.pityReady" class="pity-tag">保底必成</span>
            <span v-else-if="cost.baseSuccessPercent < 100" class="muted small">基础 {{ cost.baseSuccessPercent }}%</span>
          </div>
          <div class="pity-track" v-if="status.pityThreshold > 0 && cost.baseSuccessPercent < 100">
            连续失败 {{ status.failStreak }} / {{ status.pityThreshold }}
            <span v-if="status.failStreak >= status.pityThreshold">，下次必成</span>
          </div>
        </div>
        <ul class="cost">
          <li :class="{ lack: cost.ownedMain < cost.mainMaterialCount }">
            玄铁法骨（主材）<b>{{ cost.ownedMain }} / {{ cost.mainMaterialCount }}</b>
          </li>
          <li :class="{ lack: cost.ownedAux < cost.auxMaterialCount }">
            偏好灵纹（辅料）<b>{{ cost.ownedAux }} / {{ cost.auxMaterialCount }}</b>
          </li>
          <li :class="{ lack: cost.ownedSpiritStone < cost.spiritStoneCost }">
            灵石<b>{{ cost.ownedSpiritStone }} / {{ cost.spiritStoneCost }}</b>
          </li>
        </ul>
        <p v-if="cost.failRefundHalf" class="muted small">高阶失败将返还半数主材与半数灵石（辅料不返还）。失败不掉阶。</p>
        <button class="primary" :disabled="!canForge || acting === 'forge'" @click="forge">
          {{ acting === 'forge' ? '淬炼中…' : '淬炼' }}
        </button>
        <p v-if="!canForge && forgeBlockReason" class="muted small">{{ forgeBlockReason }}</p>
      </section>

      <section v-if="atMaxStage" class="card">
        <h2>本命圆满</h2>
        <p class="muted">{{ status.name }} 已淬至圆满（10 阶），加成全开，本命技能已至大成。</p>
      </section>

      <!-- 最近一次锻造结果 -->
      <section v-if="lastForge" class="card result" :class="lastForge.success ? 'ok' : 'fail'">
        <p>{{ lastForge.message }}</p>
        <p v-if="!lastForge.success && (lastForge.refundedMain > 0 || lastForge.refundedSpiritStone > 0)" class="muted small">
          返还：主材 {{ lastForge.refundedMain }}、灵石 {{ lastForge.refundedSpiritStone }}
        </p>
      </section>

      <!-- 重铸 -->
      <section v-if="artifactOptions.length" class="card">
        <h2><RotateCcw :size="18" /> 重铸本源</h2>
        <p class="muted">消耗灵石与主材，将当前法宝转为所选本命法宝，阶数按七成保留并清空失败保底。休眠法宝可借重铸唤醒。</p>
        <div class="option-grid">
          <button
            v-for="option in artifactOptions"
            :key="option.artifactCode"
            type="button"
            class="artifact-option"
            :class="{ selected: selectedReforgeArtifactCode === option.artifactCode, current: option.current }"
            @click="selectReforgeArtifact(option)"
          >
            <span>{{ option.name }}<em v-if="option.current">当前</em></span>
            <small>{{ option.description }}</small>
          </button>
        </div>
        <button class="ghost" :disabled="!canReforgeSelection || acting === 'reforge'" @click="reforge">
          {{ acting === 'reforge' ? '重铸中…' : '重铸本源' }}
        </button>
        <p v-if="!canReforgeSelection" class="muted small">请选择不同的本命法宝；休眠状态下可选择当前法宝进行唤醒重铸。</p>
      </section>
    </template>
  </div>
</template>

<style scoped>
.natal-view { padding: 16px; max-width: 720px; margin: 0 auto; display: flex; flex-direction: column; gap: 14px; }
.natal-header .title { display: flex; align-items: center; gap: 8px; }
.natal-header h1 { margin: 0; font-size: 20px; }
.subtitle { color: var(--text-muted, #8a8f98); margin: 4px 0 0; font-size: 13px; }
.banner { padding: 10px 12px; border-radius: 8px; background: rgba(120,120,140,0.12); font-size: 13px; }
.banner.error { background: rgba(220,80,80,0.15); color: #d65; }
.banner.warn { background: rgba(220,160,60,0.15); color: #c90; }
.card { border: 1px solid rgba(140,140,160,0.18); border-radius: 8px; padding: 16px; background: var(--surface, rgba(255,255,255,0.02)); display: flex; flex-direction: column; gap: 10px; }
.card h2 { margin: 0; font-size: 16px; display: flex; align-items: center; gap: 6px; }
.muted { color: var(--text-muted, #8a8f98); font-size: 13px; }
.small { font-size: 12px; }
.cond { margin: 0; padding-left: 18px; font-size: 13px; display: flex; flex-direction: column; gap: 4px; }
.option-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 8px; }
.artifact-option { min-height: 88px; padding: 10px; border: 1px solid rgba(140,140,160,0.18); border-radius: 8px; background: rgba(120,120,140,0.08); color: inherit; display: flex; flex-direction: column; align-items: flex-start; gap: 6px; text-align: left; }
.artifact-option.selected { border-color: rgba(224,180,80,0.75); background: rgba(224,180,80,0.16); }
.artifact-option.current { border-style: dashed; }
.artifact-option span { display: flex; align-items: center; gap: 6px; font-weight: 700; line-height: 1.25; }
.artifact-option small { color: var(--text-muted, #8a8f98); line-height: 1.45; }
.artifact-option em { padding: 2px 6px; border-radius: 999px; background: rgba(120,120,140,0.16); font-size: 11px; font-style: normal; font-weight: 600; color: #d4a843; }
.artifact-head { display: flex; align-items: flex-start; gap: 10px; }
.artifact-head h2 { font-size: 17px; }
.artifact-head > div { flex: 1; }
.dormant { color: #c90; font-size: 13px; }
.stage-badge { padding: 4px 10px; border-radius: 999px; background: rgba(180,140,60,0.2); color: #d4a843; font-weight: 600; white-space: nowrap; }
.stars { letter-spacing: 2px; font-size: 18px; }
.star { color: rgba(140,140,160,0.25); }
.star.cap { color: rgba(180,160,90,0.45); }
.star.on { color: #f0c14b; }
.bonus-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 8px; }
.bonus-grid > div { display: flex; flex-direction: column; padding: 8px; border-radius: 8px; background: rgba(120,120,140,0.08); }
.bonus-grid span { font-size: 12px; color: var(--text-muted, #8a8f98); }
.bonus-grid b { font-size: 15px; }
.rate-row { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; }
.rate { display: flex; align-items: baseline; gap: 8px; }
.rate .label { font-size: 13px; color: var(--text-muted, #8a8f98); }
.rate .big { font-size: 24px; }
.rate .big.pity { color: #f0c14b; }
.pity-tag { color: #f0c14b; font-size: 12px; font-weight: 600; }
.pity-track { font-size: 12px; color: var(--text-muted, #8a8f98); }
.cost { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 6px; }
.cost li { display: flex; justify-content: space-between; font-size: 13px; padding: 6px 10px; border-radius: 8px; background: rgba(120,120,140,0.08); }
.cost li.lack { background: rgba(220,80,80,0.12); color: #d65; }
button { padding: 10px 16px; border-radius: 8px; border: none; cursor: pointer; font-size: 14px; }
button:disabled { opacity: 0.5; cursor: not-allowed; }
.primary { background: linear-gradient(135deg, #c9952f, #e0b450); color: #1a1208; font-weight: 600; }
.ghost { background: rgba(120,120,140,0.15); color: inherit; }
.result.ok { border-color: rgba(80,200,120,0.4); }
.result.fail { border-color: rgba(220,140,60,0.4); }
</style>
