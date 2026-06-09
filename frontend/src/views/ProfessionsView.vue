<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RefreshCcw } from '@lucide/vue'
import { useRouter, type RouteLocationRaw } from 'vue-router'
import { api, type InventoryItem, type ProfessionOverview, type Recipe } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatRarity, formatSources } from '../utils/format'
import { buildMaterialIntentQuery } from '../utils/materialIntent'
import SplitLayout from '../components/SplitLayout.vue'
import InfoRow from '../components/InfoRow.vue'
import CompactLog from '../components/CompactLog.vue'
import PrimaryActionPanel from '../components/PrimaryActionPanel.vue'

const playerStore = usePlayerStore()
const router = useRouter()
const player = playerStore.player
const overview = ref<ProfessionOverview | null>(null)
const inventory = ref<InventoryItem[]>([])
const selectedProfessionCode = ref('ALCHEMY')
const selectedRecipeCode = ref<string | null>(null)
const messages = ref<string[]>([])
const error = ref('')
const loading = ref(true)
const craftingCode = ref<string | null>(null)
const selectingProfessionCode = ref<string | null>(null)

const professions = computed(() => overview.value?.professions ?? [])
const chosenProfession = computed(() => professions.value.find((item) => item.selected) || null)
const selectedProfession = computed(() => professions.value.find((item) => item.code === selectedProfessionCode.value) || professions.value[0] || null)
const activeProfessionCode = computed(() => chosenProfession.value?.code || selectedProfessionCode.value)
const recipes = computed(() => (overview.value?.recipes ?? []).filter((recipe) => recipe.professionCode === activeProfessionCode.value))
const selectedRecipe = computed(() => recipes.value.find((recipe) => recipe.code === selectedRecipeCode.value) || recipes.value[0] || null)
const craftableCount = computed(() => (overview.value?.recipes ?? []).filter((recipe) => recipe.canCraft).length)
const craftableRecipes = computed(() => (overview.value?.recipes ?? []).filter((recipe) => recipe.canCraft))
const nextCraftableRecipe = computed(() => craftableRecipes.value[0] || selectedRecipe.value)
const materialSnapshot = computed(() => inventory.value.filter((item) => item.itemType === 'MATERIAL'))
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')
const missingMaterials = computed(() => selectedRecipe.value?.requirements.filter((material) => !material.sufficient) || [])
const primaryMissingMaterial = computed(() => missingMaterials.value[0] || null)
const materialIntentQuery = computed(() => {
  const material = primaryMissingMaterial.value
  if (!material) return {}
  return buildMaterialIntentQuery({
    type: 'profession-material',
    material: material.code,
    materialName: material.name,
    recipe: selectedRecipe.value?.code || '',
    recipeName: selectedRecipe.value?.name || '',
    source: formatSources(material.sources, '')
  })
})
const materialRecoveryRoute = computed(() => primaryMissingMaterial.value
  ? { path: '/market', query: materialIntentQuery.value } as RouteLocationRaw
  : { path: '/inventory' } as RouteLocationRaw)

const routePath = (route: RouteLocationRaw) => typeof route === 'string' ? route : route.path || '/'
const professionFlowChips = computed(() => [
  primaryProfessionAction.value.label,
  `${craftableCount.value} 个可炼制`,
  `材料 ${materialSnapshot.value.length} 类`,
  `缺口 ${missingMaterials.value.length}`
])

const primaryProfessionAction = computed(() => {
  if (inCultivation.value) {
    return {
      label: '行动锁定',
      title: '闭关中不能炼制',
      description: '副业会改变库存和修士状态，先回洞府出关再处理材料。',
      action: '回洞府',
      command: 'route',
      route: { path: '/' } as RouteLocationRaw
    }
  }
  if (!chosenProfession.value) {
    const target = selectedProfession.value
    return {
      label: target?.selectable ? '可选择' : '尚未开放',
      title: target?.selectable ? `选择${target.name}为本命副业` : '筑基 1 层后开启副业选择',
      description: target?.selectable ? '副业一经选择就不能更改，之后只能完成已选择副业的配方。' : (target?.lockedReason || '继续突破至筑基 1 层后，可从副业中选择一项。'),
      action: selectingProfessionCode.value ? '选择中' : '确认选择',
      command: 'select',
      route: { path: '/professions' } as RouteLocationRaw
    }
  }
  if (primaryMissingMaterial.value) {
    return {
      label: '材料缺口',
      title: `补齐 ${primaryMissingMaterial.value.name}`,
      description: formatSources(primaryMissingMaterial.value.sources, '当前配方材料不足，先补齐材料再炼制。'),
      action: '去坊市求购',
      command: 'route',
      route: { path: '/market', query: materialIntentQuery.value } as RouteLocationRaw
    }
  }
  if (nextCraftableRecipe.value?.canCraft) {
    return {
      label: '可立即炼制',
      title: `炼制 ${nextCraftableRecipe.value.name}`,
      description: `${craftableRecipes.value.length} 个配方材料已备，优先把材料转成战斗、探索或破境补给。`,
      action: craftingCode.value ? '炼制中' : '开始炼制',
      command: 'craft',
      route: { path: '/professions' } as RouteLocationRaw
    }
  }
  if (materialSnapshot.value.length === 0) {
    return {
      label: '材料不足',
      title: '先回世界获取材料',
      description: '副业没有可消耗的材料，先从世界地标、探索、斗法或派遣获取。',
      action: '去世界',
      command: 'route',
      route: { path: '/world' } as RouteLocationRaw
    }
  }
  return {
    label: '整理成品',
    title: '查看背包整备结果',
    description: '当前没有明确可炼制配方，回背包判断材料、丹药和法器的下一步。',
    action: '回背包',
    command: 'route',
    route: { path: '/inventory' } as RouteLocationRaw
  }
})

const primaryProfessionRoutePath = computed(() => routePath(primaryProfessionAction.value.route))

const formatExp = (value: number) => value.toLocaleString('zh-CN')

const professionExpText = (profession: { level: number; maxLevel?: number; currentLevelExp?: number; nextLevelExp?: number }) => {
  if ((profession.maxLevel || 10) <= profession.level || !profession.nextLevelExp) return '已满级'
  return `${formatExp(profession.currentLevelExp || 0)} / ${formatExp(profession.nextLevelExp)}`
}

const professionProgress = (profession: { levelProgressPercent?: number; level: number; maxLevel?: number }) => {
  if ((profession.maxLevel || 10) <= profession.level) return 100
  return Math.max(0, Math.min(100, profession.levelProgressPercent ?? 0))
}

const recipeMaterialSummary = (recipe: Recipe) => {
  const total = recipe.requirements.length
  const ready = recipe.requirements.filter((material) => material.sufficient).length
  const missing = total - ready
  return missing > 0 ? `${ready}/${total} 已备 · 缺 ${missing} 项` : `${ready}/${total} 已备`
}

const selectProfession = (code: string) => {
  selectedProfessionCode.value = code
  const recipe = (overview.value?.recipes ?? []).find((item) => item.professionCode === code)
  selectedRecipeCode.value = recipe?.code || null
}

const selectRecipe = (recipe: Recipe) => {
  selectedRecipeCode.value = recipe.code
}

const craftDisabledReason = computed(() => {
  if (!selectedRecipe.value) return '请选择配方'
  if (craftingCode.value) return '炼制中'
  if (inCultivation.value) return '闭关中不能炼制'
  if (!selectedRecipe.value.canCraft) return selectedRecipe.value.disabledReason || '材料不足'
  return ''
})

const load = async () => {
  error.value = ''
  loading.value = true
  try {
    const [profile, bag, data] = await Promise.all([playerStore.refreshPlayer(), api.inventory(), api.professions()])
    playerStore.setPlayer(profile)
    inventory.value = bag
    overview.value = data
    const professionCode = data.professions.find((item) => item.selected)?.code
      || data.professions.find((item) => item.code === selectedProfessionCode.value)?.code
      || data.professions[0]?.code
      || 'ALCHEMY'
    selectedProfessionCode.value = professionCode
    selectedRecipeCode.value = data.recipes.find((recipe) => recipe.professionCode === professionCode)?.code || data.recipes[0]?.code || null
  } catch (err) {
    error.value = err instanceof Error ? err.message : '副业界面加载失败'
  } finally {
    loading.value = false
  }
}

const chooseProfession = async (code: string) => {
  if (selectingProfessionCode.value) return
  selectingProfessionCode.value = code
  try {
    overview.value = await api.selectProfession(code)
    const chosen = overview.value.professions.find((item) => item.selected)
    if (chosen) {
      selectedProfessionCode.value = chosen.code
      selectedRecipeCode.value = overview.value.recipes.find((recipe) => recipe.professionCode === chosen.code)?.code || null
    }
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '副业选择失败')
  } finally {
    selectingProfessionCode.value = null
  }
}

const craft = async () => {
  if (!selectedRecipe.value) return
  if (craftDisabledReason.value) return
  craftingCode.value = selectedRecipe.value.code
  try {
    const result = await api.craftRecipe(selectedRecipe.value.code)
    overview.value = result.overview
    inventory.value = result.inventory
    messages.value.unshift(...result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '炼制失败')
  } finally {
    craftingCode.value = null
  }
}

const craftRecipe = async (recipe: Recipe) => {
  selectedProfessionCode.value = recipe.professionCode
  selectedRecipeCode.value = recipe.code
  await craft()
}

const handlePrimaryProfessionAction = async () => {
  const command = primaryProfessionAction.value
  if (command.command === 'craft' && nextCraftableRecipe.value) {
    await craftRecipe(nextCraftableRecipe.value)
    return
  }
  if (command.command === 'select' && selectedProfession.value?.selectable) {
    await chooseProfession(selectedProfession.value.code)
    return
  }
  await router.push(command.route)
}

onMounted(load)
</script>

<template>
  <SplitLayout :error="error" narrow-title="副业档案">
    <template #aside>
      <div class="flex-col gap-2">
        <InfoRow label="已开放副业" :value="`${professions.length} 项`" />
        <InfoRow label="可立即炼制" :value="`${craftableCount} 个配方`" value-color="var(--color-success)" />
        <InfoRow v-if="chosenProfession" label="已选副业" :value="`${chosenProfession.name} Lv.${chosenProfession.level}`" />
        <InfoRow v-if="chosenProfession" label="副业经验" :value="professionExpText(chosenProfession)" />
        <InfoRow v-else-if="selectedProfession" label="候选副业" :value="selectedProfession.selectable ? '可确认选择' : selectedProfession.lockedReason" />
      </div>

      <div class="profession-material-snapshot-head">
        <h3 class="text-label">材料快照</h3>
        <span class="tag">{{ materialSnapshot.length }} 类</span>
      </div>
      <div class="profession-material-snapshot">
        <div v-for="item in materialSnapshot" :key="item.itemId" class="profession-material-mini" :title="`${item.name} · ${formatRarity(item.rarity)} · ${item.quantity} 个`">
          <span class="profession-material-mini__qty">{{ item.quantity }}x</span>
          <span class="profession-material-mini__name">{{ item.name }}</span>
          <span class="profession-material-mini__rarity">{{ formatRarity(item.rarity) }}</span>
        </div>
        <div v-if="materialSnapshot.length === 0" class="text-label">暂无可用材料。</div>
      </div>

      <CompactLog title="炼制记录" :messages="messages" empty-text="暂无炼制记录。" />
    </template>

    <template #default>
      <PrimaryActionPanel
        eyebrow="副业主行动"
        :title="primaryProfessionAction.title"
        :description="primaryProfessionAction.description"
        :chips="professionFlowChips"
        :primary-action="primaryProfessionAction.action"
        :busy="Boolean(craftingCode)"
        :disabled="loading || (primaryProfessionAction.command === 'select' && !selectedProfession?.selectable)"
        @primary="handlePrimaryProfessionAction">
        <template #actions>
          <button class="btn btn-ghost" type="button" :disabled="loading || Boolean(craftingCode)" @click="router.push(materialRecoveryRoute)">
            补材料
          </button>
          <button class="btn btn-ghost" type="button" :disabled="loading" @click="router.push('/inventory')">
            整理成品
          </button>
          <button class="btn btn-ghost" type="button" :disabled="loading" @click="load">
            <RefreshCcw :size="14" class="inline-icon" />
            刷新
          </button>
        </template>
      </PrimaryActionPanel>
      <hr />

      <div v-if="loading" class="state-panel">
        <strong>正在整理副业档案</strong>
        <span>读取可用副业、配方和材料库存。</span>
      </div>

      <div v-else class="professions-workbench">
        <section class="profession-switcher">
          <button
            v-for="profession in professions"
            :key="profession.code"
            class="profession-switch"
            :class="{ active: profession.code === activeProfessionCode, chosen: profession.selected, locked: chosenProfession && !profession.selected }"
            type="button"
            :disabled="Boolean(chosenProfession && !profession.selected)"
            @click="selectProfession(profession.code)">
            <span>{{ profession.name }}</span>
            <strong>{{ profession.selected ? `Lv.${profession.level} · ${professionExpText(profession)}` : profession.selectable ? '可选择' : profession.lockedReason || `Lv.${profession.level}` }}</strong>
            <div class="profession-switch__meter" aria-hidden="true">
              <span :style="{ width: `${professionProgress(profession)}%` }"></span>
            </div>
            <small>{{ profession.description }}</small>
          </button>
        </section>

        <div class="profession-craft-grid">
          <section class="workbench-column">
            <div class="flex-row items-center justify-between">
              <h3 class="text-label">配方清单</h3>
              <span class="text-label">{{ selectedProfession?.name || '未选择副业' }}</span>
            </div>

            <div v-if="recipes.length === 0" class="state-panel state-panel--short">
              <strong>当前副业没有配方</strong>
              <span>切换到其他副业查看可用炼制项目。</span>
            </div>

            <div v-else class="profession-recipe-cards">
              <button
                v-for="recipe in recipes"
                :key="recipe.code"
                class="profession-recipe-card"
                :class="{ active: recipe.code === selectedRecipeCode, craftable: recipe.canCraft }"
                type="button"
                :title="`查看 ${recipe.name} 材料明细`"
                @click="selectRecipe(recipe)">
                <div class="profession-recipe-card__header">
                  <div class="profession-recipe-card__title">
                    <strong>{{ recipe.name }}</strong>
                    <span class="tag" :class="recipe.canCraft ? 'tag-success' : 'tag-danger'">{{ recipe.canCraft ? '可炼制' : '未满足' }}</span>
                  </div>
                  <div class="profession-recipe-card__meta">
                    <span>需 Lv.{{ recipe.minLevel }} · 成功率 {{ recipe.successRatePercent }}%</span>
                  </div>
                </div>

                <div v-if="recipe.usageTags.length" class="profession-recipe-card__tags">
                  <span v-for="tag in recipe.usageTags" :key="tag" class="tag">{{ tag }}</span>
                </div>

                <div class="profession-recipe-summary">
                  <span class="text-label">材料</span>
                  <span class="profession-recipe-summary__status" :class="{ missing: !recipe.canCraft }">
                    {{ recipeMaterialSummary(recipe) }}
                  </span>
                </div>

              </button>
            </div>
          </section>

          <section class="workbench-column">
            <h3 class="text-label">炼制台</h3>
            <div v-if="selectedRecipe" class="state-panel state-panel--stretch">
              <strong>{{ selectedRecipe.name }}</strong>
              <span>产出：{{ selectedRecipe.outputs.map((item) => `${item.name} x${item.quantity}`).join('，') }}</span>

              <div class="flex-col gap-2 mt-3">
                <div class="text-row" v-for="material in selectedRecipe.requirements" :key="material.code">
                  <span class="text-label">材料</span>
                  <span class="text-value">{{ material.name }}</span>
                  <span class="text-label">{{ material.ownedQuantity }}/{{ material.requiredQuantity }}</span>
                </div>
              </div>

              <div class="flex-col gap-2 mt-3">
                <div class="text-row" v-for="output in selectedRecipe.outputs" :key="output.code">
                  <span class="text-label">产物</span>
                  <span class="text-value">{{ output.name }}</span>
                  <span class="text-label">{{ output.quantity }} 个</span>
                </div>
              </div>

              <div class="flex-row items-center gap-2 mt-3">
                <span class="text-label">配方：{{ selectedRecipe.name }}</span>
                <span class="tag" :class="selectedRecipe.canCraft ? 'tag-success' : 'tag-warning'">
                  {{ selectedRecipe.canCraft ? '可炼制' : '材料不足' }}
                </span>
              </div>
            </div>
            <div v-else class="state-panel state-panel--tall">
              <strong>请选择一个配方</strong>
              <span>上方切换副业，或选中配方后在此处开始炼制。</span>
            </div>
          </section>
        </div>
      </div>
    </template>
  </SplitLayout>
</template>

<style scoped>
.professions-workbench {
  display: grid;
  gap: 14px;
}

.profession-material-snapshot-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.profession-material-snapshot {
  display: grid;
  gap: 5px;
  max-height: 150px;
  overflow-y: auto;
  padding-right: 2px;
}

.profession-material-mini {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr) auto;
  align-items: center;
  gap: 6px;
  min-width: 0;
  padding: 5px 6px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  background: var(--color-surface-muted);
}

.profession-material-mini__qty,
.profession-material-mini__name,
.profession-material-mini__rarity {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profession-material-mini__qty {
  color: var(--color-primary);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
  font-weight: 650;
}

.profession-material-mini__name {
  color: var(--color-text);
  font-size: 12px;
}

.profession-material-mini__rarity {
  color: var(--color-muted);
  font-size: 11px;
}

.profession-switcher {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: 8px;
}

.profession-switch {
  display: grid;
  min-width: 0;
  gap: 3px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 4%, transparent), transparent 56%),
    var(--color-surface);
  color: var(--color-text);
  text-align: left;
}

.profession-switch:hover,
.profession-switch.active,
.profession-switch.chosen {
  border-color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 9%, var(--color-bg-accent));
}

.profession-switch.locked {
  cursor: not-allowed;
  opacity: 0.62;
}

.profession-switch span,
.profession-switch strong,
.profession-switch small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profession-switch span {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.profession-switch strong {
  color: var(--color-primary);
  font-size: 12px;
}

.profession-switch__meter {
  overflow: hidden;
  height: 5px;
  border-radius: 999px;
  background: color-mix(in srgb, var(--color-border) 70%, transparent);
}

.profession-switch__meter span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--color-primary);
}

.profession-switch small {
  color: var(--color-muted);
  font-size: 12px;
}

.profession-recipe-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 8px;
  align-items: start;
}

.profession-recipe-card {
  display: grid;
  align-content: start;
  gap: 6px;
  min-width: 0;
  width: 100%;
  min-height: 88px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 4%, transparent), transparent 56%),
    var(--color-surface);
  color: var(--color-text);
  text-align: left;
}

.profession-recipe-card:hover,
.profession-recipe-card.active {
  border-color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 7%, var(--color-surface));
}

.profession-recipe-card.craftable {
  border-color: color-mix(in srgb, var(--color-success) 36%, var(--color-border));
}

.profession-recipe-card.active {
  box-shadow: inset 2px 0 0 var(--color-primary);
}

.profession-recipe-card__header {
  display: grid;
  gap: 2px;
}

.profession-recipe-card__title,
.profession-recipe-card__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-width: 0;
  gap: 6px;
}

.profession-recipe-card__header strong,
.profession-recipe-card__header span,
.profession-recipe-summary,
.profession-recipe-summary__status {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profession-recipe-card__header strong {
  color: var(--color-text);
  font-size: 13px;
  font-weight: 700;
}

.profession-recipe-card__meta span {
  color: var(--color-muted);
  font-size: 11px;
}

.profession-recipe-card__tags {
  display: flex;
  flex-wrap: nowrap;
  gap: 3px;
  min-width: 0;
  overflow: hidden;
}

.profession-recipe-card__tags .tag {
  flex: 0 0 auto;
}

.profession-recipe-summary {
  display: grid;
  grid-template-columns: 28px minmax(0, 1fr);
  align-items: center;
  gap: 6px;
  min-width: 0;
  font-size: 11px;
}

.profession-recipe-summary__status {
  min-width: 0;
  color: var(--color-muted);
}

.profession-recipe-summary__status.missing {
  color: var(--color-danger);
}

.profession-craft-grid {
  display: grid;
  grid-template-columns: minmax(320px, 1.25fr) minmax(280px, 0.9fr);
  gap: 16px;
}

.workbench-column {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
}

@media (max-width: 1200px) {
  .profession-craft-grid {
    grid-template-columns: 1fr;
  }
}

</style>
