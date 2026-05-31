<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RefreshCcw, Sparkles } from '@lucide/vue'
import { useRouter, type RouteLocationRaw } from 'vue-router'
import { api, type InventoryItem, type ProfessionOverview, type Recipe } from '../services/api'
import { usePlayerStore } from '../stores/player'
import { formatItemType, formatRarity } from '../utils/format'
import { buildMaterialIntentQuery } from '../utils/materialIntent'
import SplitLayout from '../components/SplitLayout.vue'
import ListItem from '../components/ListItem.vue'
import InfoRow from '../components/InfoRow.vue'
import CompactLog from '../components/CompactLog.vue'
import ModuleFlowPanel from '../components/ModuleFlowPanel.vue'
import MainlineQuickLinks from '../components/MainlineQuickLinks.vue'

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

type ProfessionFlow = {
  key: 'materials' | 'craft' | 'output' | 'mainline'
  label: string
  title: string
  description: string
  route: RouteLocationRaw
  action: string
  command: 'route' | 'craft'
  active?: boolean
}

const professions = computed(() => overview.value?.professions ?? [])
const selectedProfession = computed(() => professions.value.find((item) => item.code === selectedProfessionCode.value) || professions.value[0] || null)
const recipes = computed(() => (overview.value?.recipes ?? []).filter((recipe) => recipe.professionCode === selectedProfessionCode.value))
const selectedRecipe = computed(() => recipes.value.find((recipe) => recipe.code === selectedRecipeCode.value) || recipes.value[0] || null)
const craftableCount = computed(() => (overview.value?.recipes ?? []).filter((recipe) => recipe.canCraft).length)
const craftableRecipes = computed(() => (overview.value?.recipes ?? []).filter((recipe) => recipe.canCraft))
const nextCraftableRecipe = computed(() => craftableRecipes.value[0] || selectedRecipe.value)
const materialSnapshot = computed(() => inventory.value.filter((item) => item.itemType === 'MATERIAL').slice(0, 6))
const outputSummary = computed(() => selectedRecipe.value?.outputs.map((item) => item.name).slice(0, 2).join(' / ') || '等待产出')
const selectedOutputTypes = computed(() => new Set(selectedRecipe.value?.outputs.map((item) => item.itemType) || []))
const outputDestination = computed(() => {
  if (selectedOutputTypes.value.has('PILL')) {
    return {
      title: '丹药回背包整备',
      description: '成品先进入背包，再按状态恢复、斗法补给或坊市变现分流。',
      action: '整理丹药',
      route: { path: '/inventory' } as RouteLocationRaw
    }
  }
  if (selectedOutputTypes.value.has('MATERIAL')) {
    return {
      title: '材料继续流转',
      description: '成品材料可继续炼制，也可以回背包判断是否进入坊市。',
      action: '看背包',
      route: { path: '/inventory' } as RouteLocationRaw
    }
  }
  return {
    title: '成品等待处理',
    description: '炼制完成后回背包，决定使用、变现或回到世界。',
    action: '整理成品',
    route: { path: '/inventory' } as RouteLocationRaw
  }
})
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
    source: material.sourceText || ''
  })
})
const materialRecoveryRoute = computed(() => primaryMissingMaterial.value
  ? { path: '/market', query: materialIntentQuery.value } as RouteLocationRaw
  : { path: '/inventory' } as RouteLocationRaw)

const routePath = (route: RouteLocationRaw) => typeof route === 'string' ? route : route.path || '/'

const professionFlows = computed<ProfessionFlow[]>(() => [
  {
    key: 'materials',
    label: '补材料',
    title: primaryMissingMaterial.value ? `缺 ${primaryMissingMaterial.value.name}` : materialSnapshot.value.length ? `${materialSnapshot.value.length} 类材料可用` : '材料不足',
    description: primaryMissingMaterial.value ? primaryMissingMaterial.value.sourceText || '优先去坊市求购，也可以从世界和派遣补齐。' : '背包、坊市、探索和派遣的材料都在这里转成成品。',
    route: materialRecoveryRoute.value,
    action: primaryMissingMaterial.value ? '去坊市求购' : '看背包',
    command: 'route',
    active: Boolean(primaryMissingMaterial.value)
  },
  {
    key: 'craft',
    label: '立即炼制',
    title: nextCraftableRecipe.value ? nextCraftableRecipe.value.name : '暂无可炼制',
    description: craftableRecipes.value.length ? `${craftableRecipes.value.length} 个配方材料已备。` : selectedRecipe.value?.disabledReason || '选择配方后检查材料和等级。',
    route: { path: '/professions' } as RouteLocationRaw,
    action: craftableRecipes.value.length ? '开始炼制' : '看配方',
    command: craftableRecipes.value.length ? 'craft' : 'route',
    active: !primaryMissingMaterial.value && craftableRecipes.value.length > 0
  },
  {
    key: 'output',
    label: '整理成品',
    title: outputDestination.value.title,
    description: outputDestination.value.description,
    route: outputDestination.value.route,
    action: outputDestination.value.action,
    command: 'route',
    active: !primaryMissingMaterial.value && craftableRecipes.value.length === 0 && materialSnapshot.value.length > 0
  },
  {
    key: 'mainline',
    label: '回到主线',
    title: '回世界继续选择地标',
    description: '炼制和整备完成后，回世界继续探索、斗法、秘境或宗门资源线。',
    route: { path: '/world' } as RouteLocationRaw,
    action: '回世界',
    command: 'route',
    active: !primaryMissingMaterial.value && materialSnapshot.value.length === 0
  }
])
const professionFlowChips = computed(() => [
  primaryProfessionAction.value.label,
  `${craftableCount.value} 个可炼制`,
  `材料 ${materialSnapshot.value.length} 类`,
  `缺口 ${missingMaterials.value.length}`
])
const professionFlowStates = computed(() => [
  {
    label: '当前副业',
    title: selectedProfession.value ? `${selectedProfession.value.name} Lv.${selectedProfession.value.level}` : '未选择',
    description: selectedProfession.value?.description || '切换副业后查看配方。'
  },
  {
    label: '当前配方',
    title: selectedRecipe.value?.name || '未选择配方',
    description: outputSummary.value
  },
  {
    label: '回流出口',
    title: '补材料 / 炼制 / 整理 / 回世界',
    description: '材料进入副业后会回到背包、坊市或主线。'
  }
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
  if (primaryMissingMaterial.value) {
    return {
      label: '材料缺口',
      title: `补齐 ${primaryMissingMaterial.value.name}`,
      description: primaryMissingMaterial.value.sourceText || '当前配方材料不足，先补齐材料再炼制。',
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

const materialRecoveryActions = computed(() => primaryMissingMaterial.value ? [
  { key: 'world', label: '去世界采集', route: { path: '/world', query: materialIntentQuery.value }, description: primaryMissingMaterial.value.sourceText || '从地标探索和资源点补齐材料。' },
  { key: 'market', label: '去坊市求购', route: { path: '/market', query: materialIntentQuery.value }, description: '用灵石补齐当前配方缺口。' },
  { key: 'dispatch', label: '安排派遣', route: { path: '/long-tasks', query: materialIntentQuery.value }, description: '用离线派遣稳定补材料。' }
] : [])

const formatExp = (value: number) => value.toLocaleString('zh-CN')

const selectProfession = (code: string) => {
  selectedProfessionCode.value = code
  const recipe = recipes.value[0]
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
    const professionCode = data.professions.find((item) => item.code === selectedProfessionCode.value)?.code || data.professions[0]?.code || 'ALCHEMY'
    selectedProfessionCode.value = professionCode
    selectedRecipeCode.value = data.recipes.find((recipe) => recipe.professionCode === professionCode)?.code || data.recipes[0]?.code || null
  } catch (err) {
    error.value = err instanceof Error ? err.message : '副业界面加载失败'
  } finally {
    loading.value = false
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

const applyProfessionFlow = async (flow: ProfessionFlow) => {
  if (flow.command === 'craft' && craftableRecipes.value[0]) {
    if (inCultivation.value) return
    await craftRecipe(craftableRecipes.value[0])
    return
  }
  await router.push(flow.route)
}

const handlePrimaryProfessionAction = async () => {
  const command = primaryProfessionAction.value
  if (command.command === 'craft' && nextCraftableRecipe.value) {
    await craftRecipe(nextCraftableRecipe.value)
    return
  }
  await router.push(command.route)
}

const recoverMaterial = async (route: RouteLocationRaw) => {
  await router.push(route)
}

onMounted(load)
</script>

<template>
  <SplitLayout :error="error" narrow-title="副业档案">
    <template #aside>
      <div class="flex-col gap-2">
        <InfoRow label="已开放副业" :value="`${professions.length} 项`" />
        <InfoRow label="可立即炼制" :value="`${craftableCount} 个配方`" value-color="var(--color-success)" />
        <InfoRow v-if="selectedProfession" label="当前副业" :value="`${selectedProfession.name} Lv.${selectedProfession.level}`" />
      </div>

      <h3 class="text-label" style="margin-top: 16px;">材料快照</h3>
      <div class="scroll-area text-flow">
        <div v-for="item in materialSnapshot" :key="item.itemId" class="text-row" style="font-size: 13px;">
          <span class="text-label">{{ item.quantity }}x</span>
          <span class="text-value">{{ item.name }}</span>
          <span class="tag" style="margin-left: 8px;">{{ formatRarity(item.rarity) }}</span>
        </div>
        <div v-if="materialSnapshot.length === 0" class="text-label" style="font-size: 12px;">暂无可用材料。</div>
      </div>

      <CompactLog title="炼制记录" :messages="messages" empty-text="暂无炼制记录。" />
    </template>

    <template #default>
      <ModuleFlowPanel
        eyebrow="副业分流"
        :title="primaryProfessionAction.title"
        :description="primaryProfessionAction.description"
        :chips="professionFlowChips"
        :states="professionFlowStates"
        :flows="professionFlows"
        :primary-action="primaryProfessionAction.action"
        :busy="Boolean(craftingCode)"
        :disabled="loading"
        @primary="handlePrimaryProfessionAction"
        @flow="applyProfessionFlow">
        <template #actions>
          <MainlineQuickLinks
            small
            :primary-route="primaryProfessionRoutePath"
            :routes="[primaryProfessionRoutePath, '/market', '/inventory', '/world', '/']"
            :labels="{ '/market': '去坊市', '/inventory': '回背包', '/world': '回世界', '/': '回洞府' }" />
          <button class="btn btn-ghost" type="button" :disabled="loading || Boolean(craftingCode)" @click="router.push(materialRecoveryRoute)">
            补材料
          </button>
          <button class="btn btn-ghost" type="button" :disabled="loading" @click="router.push('/inventory')">
            整理成品
          </button>
          <button class="btn btn-ghost" type="button" :disabled="loading" @click="load">
            <RefreshCcw :size="14" style="margin-right: 4px;" />
            刷新
          </button>
        </template>
        <template #after>
        <div v-if="primaryMissingMaterial" class="profession-material-recovery">
          <div>
            <span class="text-label">当前缺口</span>
            <strong>{{ primaryMissingMaterial.name }} {{ primaryMissingMaterial.ownedQuantity }}/{{ primaryMissingMaterial.requiredQuantity }}</strong>
            <small>{{ primaryMissingMaterial.sourceText || '选择一个来源补齐材料。' }}</small>
          </div>
          <button
            v-for="action in materialRecoveryActions"
            :key="action.key"
            class="profession-recovery-action"
            type="button"
            :title="action.description"
            @click="recoverMaterial(action.route)">
            {{ action.label }}
          </button>
        </div>
        </template>
      </ModuleFlowPanel>
      <hr style="margin-top: 0;" />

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
            :class="{ active: profession.code === selectedProfessionCode }"
            type="button"
            @click="selectProfession(profession.code)">
            <span>{{ profession.name }}</span>
            <strong>Lv.{{ profession.level }}</strong>
            <small>{{ profession.description }}</small>
          </button>
        </section>

        <div class="profession-craft-grid">
          <section class="workbench-column">
            <div class="flex-row items-center justify-between">
              <h3 class="text-label">配方清单</h3>
              <span class="text-label">{{ selectedProfession?.name || '未选择副业' }}</span>
            </div>

            <div v-if="recipes.length === 0" class="state-panel" style="min-height: 120px;">
              <strong>当前副业没有配方</strong>
              <span>切换到其他副业查看可用炼制项目。</span>
            </div>

            <template v-else>
              <ListItem
                v-for="recipe in recipes"
                :key="recipe.code"
                clickable
                :selected="recipe.code === selectedRecipeCode"
                @click="selectRecipe(recipe)"
              >
                <div class="flex-col gap-2" style="width: 100%;">
                  <div class="flex-row items-center justify-between gap-2">
                    <div class="flex-row items-center gap-2">
                      <span class="text-value">{{ recipe.name }}</span>
                      <span class="tag" :class="recipe.canCraft ? 'tag-success' : 'tag-danger'">{{ recipe.canCraft ? '可炼制' : '未满足' }}</span>
                    </div>
                    <span class="text-label">需 Lv.{{ recipe.minLevel }} · 成功率 {{ recipe.successRatePercent }}%</span>
                  </div>

                  <div class="flex-row gap-2 flex-wrap">
                    <span v-for="tag in recipe.usageTags" :key="tag" class="tag">{{ tag }}</span>
                  </div>

                  <div class="flex-col gap-1">
                    <div v-for="material in recipe.requirements" :key="material.code" class="text-row" style="font-size: 13px;">
                      <span class="text-label">{{ material.requiredQuantity }}x</span>
                      <span class="text-value">{{ material.name }}</span>
                      <span class="tag" :class="material.sufficient ? 'tag-success' : 'tag-danger'" style="margin-left: 8px;">
                        {{ material.ownedQuantity }}/{{ material.requiredQuantity }}
                      </span>
                      <span class="text-label" style="margin-left: 8px;">{{ formatItemType(material.itemType) }}</span>
                    </div>
                  </div>
                </div>
              </ListItem>
            </template>
          </section>

          <section class="workbench-column">
            <h3 class="text-label">炼制台</h3>
            <div v-if="selectedRecipe" class="state-panel" style="align-items: stretch;">
              <strong>{{ selectedRecipe.name }}</strong>
              <span>产出：{{ selectedRecipe.outputs.map((item) => `${item.name} x${item.quantity}`).join('，') }}</span>

              <div class="flex-col gap-2" style="margin-top: 12px;">
                <div class="text-row" v-for="material in selectedRecipe.requirements" :key="material.code" style="font-size: 13px;">
                  <span class="text-label">材料</span>
                  <span class="text-value">{{ material.name }}</span>
                  <span class="text-label">{{ material.ownedQuantity }}/{{ material.requiredQuantity }}</span>
                </div>
              </div>

              <div class="flex-col gap-2" style="margin-top: 12px;">
                <div class="text-row" v-for="output in selectedRecipe.outputs" :key="output.code" style="font-size: 13px;">
                  <span class="text-label">产物</span>
                  <span class="text-value">{{ output.name }}</span>
                  <span class="text-label">{{ output.quantity }} 个</span>
                </div>
              </div>

              <div class="flex-row items-center gap-2" style="margin-top: 12px;">
                <button class="btn btn-primary" :disabled="Boolean(craftDisabledReason)" :title="craftDisabledReason" @click="craft">
                  <Sparkles :size="14" style="margin-right: 4px;" />
                  {{ craftingCode === selectedRecipe.code ? '炼制中' : '开始炼制' }}
                </button>
                <span class="text-label">配方：{{ selectedRecipe.code }}</span>
              </div>
            </div>
            <div v-else class="state-panel" style="min-height: 160px;">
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

.profession-material-recovery {
  display: grid;
  grid-template-columns: minmax(0, 1fr) repeat(3, auto);
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface-muted);
}

.profession-material-recovery > div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.profession-material-recovery strong,
.profession-material-recovery small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profession-material-recovery strong {
  color: var(--color-text);
  font-size: 14px;
  font-weight: 650;
}

.profession-material-recovery small {
  color: var(--color-muted);
  font-size: 12px;
}

.profession-recovery-action {
  min-height: 30px;
  padding: 0 10px;
  border: 1px solid var(--color-primary-soft);
  border-radius: 6px;
  background: color-mix(in srgb, var(--color-primary) 7%, transparent);
  color: var(--color-primary);
  font-size: 12px;
  font-weight: 650;
}

.profession-recovery-action:hover {
  background: var(--color-primary-soft);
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
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-bg-accent);
  color: var(--color-text);
  text-align: left;
}

.profession-switch:hover,
.profession-switch.active {
  border-color: var(--color-primary);
  background: color-mix(in srgb, var(--color-primary) 9%, var(--color-bg-accent));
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

.profession-switch small {
  color: var(--color-muted);
  font-size: 12px;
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

@media (max-width: 760px) {
  .profession-material-recovery {
    grid-template-columns: 1fr;
  }

  .profession-material-recovery strong,
  .profession-material-recovery small {
    white-space: normal;
  }
}
</style>
