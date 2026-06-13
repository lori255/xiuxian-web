<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Flame, Hammer, ListChecks, MapPinned, RotateCcw, Sparkles } from '@lucide/vue'
import { api, type NatalArtifactOption, type NatalArtifactStatus, type NatalForgeResult } from '../services/api'
import { emitXiuxianEvent, xiuxianEvents } from '../utils/events'

const EMBRYO_REQUIRED = 1
const MAX_STAGE = 10
const MAIN_MATERIAL_NAME = '玄铁法骨'
const AUX_LABELS: Record<string, string> = {
  GOLD_PATTERN_STONE: '金纹石',
  WOOD_PATTERN_SAND: '木纹砂',
  WATER_PATTERN_PEARL: '水纹珠',
  FIRE_PATTERN_CRYSTAL: '火纹晶',
  EARTH_PATTERN_JADE: '土纹璞'
}
const stageRuleSummary = [
  '1-3 阶必成，适合先把基础属性做出来。',
  '4 阶起有失败概率；失败不掉阶，保底进度会累积。',
  '7 阶解锁本命技能，10 阶本命圆满。'
]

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
const selectedAwakenArtifact = computed(() => artifactOptions.value.find(option => option.artifactCode === selectedAwakenArtifactCode.value) || null)
const selectedReforgeArtifact = computed(() => artifactOptions.value.find(option => option.artifactCode === selectedReforgeArtifactCode.value) || null)
const embryoOwned = computed(() => status.value?.embryoCount ?? 0)
const embryoMissing = computed(() => Math.max(0, EMBRYO_REQUIRED - embryoOwned.value))
const preferredAuxNames = computed(() => {
  const codes = status.value?.preferredAuxCodes || []
  return codes.map(code => AUX_LABELS[code] || code)
})
const stagePercent = computed(() => {
  if (!status.value) return 0
  return Math.min(100, Math.max(0, Math.round((status.value.stage / MAX_STAGE) * 100)))
})
const stageCapPercent = computed(() => {
  if (!status.value) return 0
  return Math.min(100, Math.max(0, Math.round((status.value.stageCap / MAX_STAGE) * 100)))
})

const missingMaterials = computed(() => {
  const c = cost.value
  if (!c) return []
  return [
    {
      key: 'main',
      name: MAIN_MATERIAL_NAME,
      owned: c.ownedMain,
      need: c.mainMaterialCount,
      missing: Math.max(0, c.mainMaterialCount - c.ownedMain),
      source: '来源：组队周本固定产出，完美通关会追加。'
    },
    {
      key: 'aux',
      name: preferredAuxNames.value.length ? preferredAuxNames.value.join(' / ') : '偏好灵纹',
      owned: c.ownedAux,
      need: c.auxMaterialCount,
      missing: Math.max(0, c.auxMaterialCount - c.ownedAux),
      source: '来源：试炼塔周结算、探幽里程碑；也可在坊市求购。'
    },
    {
      key: 'spiritStone',
      name: '灵石',
      owned: c.ownedSpiritStone,
      need: c.spiritStoneCost,
      missing: Math.max(0, c.spiritStoneCost - c.ownedSpiritStone),
      source: '来源：日常、探索、宗门任务、出售物品。'
    }
  ].filter(item => item.missing > 0)
})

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

const nextStep = computed(() => {
  const current = status.value
  if (!current) return '正在读取本命法宝状态。'
  if (!awakened.value) {
    if (embryoMissing.value > 0) return `先获取本命法宝胚：需要 ${EMBRYO_REQUIRED} 枚，当前 ${embryoOwned.value}/${EMBRYO_REQUIRED}。`
    return selectedAwakenArtifact.value
      ? `法宝胚已备齐，可认主 ${selectedAwakenArtifact.value.name}。`
      : '法宝胚已备齐，请先选择一件本命法宝。'
  }
  if (dormant.value) return '当前法宝休眠，先重铸本源唤醒或改换方向。'
  if (atMaxStage.value) return '本命法宝已圆满，当前无需继续淬炼。'
  const c = cost.value
  if (!c) return '下一阶规则暂未开放。'
  if (!c.stageCapAllows) return `当前最多淬至 ${current.stageCap} 阶，提升境界后可继续。`
  if (missingMaterials.value.length > 0) {
    const firstMissing = missingMaterials.value[0]
    return `先补 ${firstMissing.name}：还差 ${firstMissing.missing}。`
  }
  return `材料齐备，可尝试淬炼至 ${c.targetStage} 阶。`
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

    <section v-if="status" class="next-step-card">
      <div class="next-step-icon"><ListChecks :size="18" /></div>
      <div>
        <span class="eyebrow">当前建议</span>
        <p>{{ nextStep }}</p>
      </div>
    </section>

    <!-- 未认主 -->
    <section v-if="status && !awakened" class="card">
      <h2>尚未认主</h2>
      <p class="muted">持有 1 枚本命法宝胚后，可直接选择一件本命法宝认主。认主后长期绑定，后续改换需要重铸本源。</p>
      <div class="requirement-panel" :class="{ ready: embryoMissing === 0 }">
        <div>
          <span class="label">本命法宝胚</span>
          <strong>{{ embryoOwned }} / {{ EMBRYO_REQUIRED }}</strong>
        </div>
        <p>
          认主需要 1 枚，当前
          <b v-if="embryoMissing > 0">还差 {{ embryoMissing }} 枚</b>
          <b v-else>已经备齐</b>
          。法宝胚只在认主时消耗。
        </p>
        <small>来源：组队周本首通保底；未开放周本时，可通过世界 Boss 主力档首次达成获取。</small>
      </div>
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
      <div v-if="selectedAwakenArtifact" class="selection-summary">
        <span>已选择</span>
        <strong>{{ selectedAwakenArtifact.name }}</strong>
        <small>{{ selectedAwakenArtifact.description }}</small>
      </div>
      <button class="primary" :disabled="!canAwakenSelection || acting === 'awaken'" @click="awaken">
        {{ acting === 'awaken' ? '认主中…' : '认主本命法宝' }}
      </button>
      <p v-if="!status.canAwaken" class="muted small">认主条件：持有 1 枚法宝胚，并且存在已开放的本命法宝。</p>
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
        <div class="stage-meter" aria-label="本命法宝阶数进度">
          <span class="stage-cap-fill" :style="{ width: `${stageCapPercent}%` }"></span>
          <span class="stage-fill" :style="{ width: `${stagePercent}%` }"></span>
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

      <section class="card rule-card">
        <h2><MapPinned :size="18" /> 养成规则</h2>
        <div class="rule-grid">
          <div>
            <span>认主</span>
            <strong>法宝胚 1 枚</strong>
            <small>只消耗一次，已认主后不再需要法宝胚。</small>
          </div>
          <div>
            <span>当前偏好灵纹</span>
            <strong>{{ preferredAuxNames.length ? preferredAuxNames.join(' / ') : '暂无配置' }}</strong>
            <small>下一阶辅料可由这些灵纹合计凑够。</small>
          </div>
          <div>
            <span>主要来源</span>
            <strong>组队周本</strong>
            <small>主材固定产出；法宝胚首通保底。</small>
          </div>
        </div>
        <ul class="plain-list">
          <li v-for="item in stageRuleSummary" :key="item">{{ item }}</li>
        </ul>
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
        <div class="shortage-panel">
          <h3>材料缺口</h3>
          <template v-if="missingMaterials.length">
            <div v-for="item in missingMaterials" :key="item.key" class="shortage-row">
              <div>
                <strong>{{ item.name }}</strong>
                <small>{{ item.source }}</small>
              </div>
              <b>差 {{ item.missing }}</b>
            </div>
          </template>
          <p v-else class="muted small">下一阶材料已备齐，只需确认成功率与保底进度。</p>
        </div>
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
        <div v-if="selectedReforgeArtifact" class="selection-summary">
          <span>重铸目标</span>
          <strong>{{ selectedReforgeArtifact.name }}</strong>
          <small>重铸后阶数按七成保留，连续失败保底清零。</small>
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
.next-step-card { display: grid; grid-template-columns: auto 1fr; gap: 10px; align-items: start; padding: 12px; border: 1px solid rgba(224,180,80,0.36); border-radius: 8px; background: linear-gradient(135deg, rgba(224,180,80,0.16), rgba(120,120,140,0.08)); }
.next-step-icon { width: 32px; height: 32px; border-radius: 8px; display: inline-flex; align-items: center; justify-content: center; background: rgba(224,180,80,0.18); color: #e0b450; }
.next-step-card p { margin: 3px 0 0; font-weight: 700; line-height: 1.45; }
.eyebrow, .label { color: var(--text-muted, #8a8f98); font-size: 12px; }
.banner { padding: 10px 12px; border-radius: 8px; background: rgba(120,120,140,0.12); font-size: 13px; }
.banner.error { background: rgba(220,80,80,0.15); color: #d65; }
.banner.warn { background: rgba(220,160,60,0.15); color: #c90; }
.card { border: 1px solid rgba(140,140,160,0.18); border-radius: 8px; padding: 16px; background: var(--surface, rgba(255,255,255,0.02)); display: flex; flex-direction: column; gap: 10px; }
.card h2 { margin: 0; font-size: 16px; display: flex; align-items: center; gap: 6px; }
.card h3 { margin: 0; font-size: 14px; }
.muted { color: var(--text-muted, #8a8f98); font-size: 13px; }
.small { font-size: 12px; }
.plain-list { margin: 0; padding-left: 18px; font-size: 13px; display: flex; flex-direction: column; gap: 4px; color: var(--text-muted, #8a8f98); }
.requirement-panel { display: grid; gap: 7px; padding: 12px; border-radius: 8px; border: 1px solid rgba(220,80,80,0.22); background: rgba(220,80,80,0.08); }
.requirement-panel.ready { border-color: rgba(80,200,120,0.32); background: rgba(80,200,120,0.09); }
.requirement-panel > div { display: flex; justify-content: space-between; gap: 10px; align-items: baseline; }
.requirement-panel strong { font-size: 18px; }
.requirement-panel p { margin: 0; font-size: 13px; line-height: 1.5; }
.requirement-panel small { color: var(--text-muted, #8a8f98); line-height: 1.45; }
.option-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 8px; }
.artifact-option { min-height: 88px; padding: 10px; border: 1px solid rgba(140,140,160,0.18); border-radius: 8px; background: rgba(120,120,140,0.08); color: inherit; display: flex; flex-direction: column; align-items: flex-start; gap: 6px; text-align: left; }
.artifact-option.selected { border-color: rgba(224,180,80,0.75); background: rgba(224,180,80,0.16); }
.artifact-option.current { border-style: dashed; }
.artifact-option span { display: flex; align-items: center; gap: 6px; font-weight: 700; line-height: 1.25; }
.artifact-option small { color: var(--text-muted, #8a8f98); line-height: 1.45; }
.artifact-option em { padding: 2px 6px; border-radius: 999px; background: rgba(120,120,140,0.16); font-size: 11px; font-style: normal; font-weight: 600; color: #d4a843; }
.selection-summary { display: grid; gap: 3px; padding: 10px; border-radius: 8px; background: rgba(120,120,140,0.08); }
.selection-summary span { color: var(--text-muted, #8a8f98); font-size: 12px; }
.selection-summary small { color: var(--text-muted, #8a8f98); line-height: 1.45; }
.artifact-head { display: flex; align-items: flex-start; gap: 10px; }
.artifact-head h2 { font-size: 17px; }
.artifact-head > div { flex: 1; }
.dormant { color: #c90; font-size: 13px; }
.stage-badge { padding: 4px 10px; border-radius: 999px; background: rgba(180,140,60,0.2); color: #d4a843; font-weight: 600; white-space: nowrap; }
.stage-meter { position: relative; overflow: hidden; height: 8px; border-radius: 999px; background: rgba(120,120,140,0.13); }
.stage-meter span { position: absolute; inset: 0 auto 0 0; border-radius: inherit; transition: width 0.2s ease; }
.stage-cap-fill { background: rgba(180,160,90,0.22); }
.stage-fill { background: linear-gradient(90deg, #c9952f, #f0c14b); }
.stars { letter-spacing: 2px; font-size: 18px; }
.star { color: rgba(140,140,160,0.25); }
.star.cap { color: rgba(180,160,90,0.45); }
.star.on { color: #f0c14b; }
.bonus-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 8px; }
.bonus-grid > div { display: flex; flex-direction: column; padding: 8px; border-radius: 8px; background: rgba(120,120,140,0.08); }
.bonus-grid span { font-size: 12px; color: var(--text-muted, #8a8f98); }
.bonus-grid b { font-size: 15px; }
.rule-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 8px; }
.rule-grid > div { display: grid; gap: 4px; padding: 10px; border-radius: 8px; background: rgba(120,120,140,0.08); }
.rule-grid span { color: var(--text-muted, #8a8f98); font-size: 12px; }
.rule-grid strong { line-height: 1.3; }
.rule-grid small { color: var(--text-muted, #8a8f98); line-height: 1.45; }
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
.shortage-panel { display: grid; gap: 8px; padding: 10px; border-radius: 8px; background: rgba(120,120,140,0.07); }
.shortage-row { display: flex; justify-content: space-between; gap: 12px; align-items: center; padding: 8px 0; border-top: 1px solid rgba(140,140,160,0.12); }
.shortage-row:first-of-type { border-top: none; padding-top: 0; }
.shortage-row > div { display: grid; gap: 3px; }
.shortage-row small { color: var(--text-muted, #8a8f98); line-height: 1.45; }
.shortage-row > b { color: #d65; white-space: nowrap; }
button { padding: 10px 16px; border-radius: 8px; border: none; cursor: pointer; font-size: 14px; }
button:disabled { opacity: 0.5; cursor: not-allowed; }
.primary { background: linear-gradient(135deg, #c9952f, #e0b450); color: #1a1208; font-weight: 600; }
.ghost { background: rgba(120,120,140,0.15); color: inherit; }
.result.ok { border-color: rgba(80,200,120,0.4); }
.result.fail { border-color: rgba(220,140,60,0.4); }

@media (max-width: 520px) {
  .natal-view { padding: 12px; }
  .artifact-head { display: grid; grid-template-columns: auto 1fr; }
  .stage-badge { grid-column: 1 / -1; width: fit-content; }
  .shortage-row { align-items: flex-start; }
}
</style>
