<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { BookOpen, ChevronRight, PackageCheck, Search, ShieldCheck, Sparkles } from '@lucide/vue'
import { RouterLink } from 'vue-router'
import SplitLayout from '../components/SplitLayout.vue'
import SkeletonBlock from '../components/SkeletonBlock.vue'
import { api, type ItemCatalogItem } from '../services/api'
import { formatItemType, formatRarity, formatRealm } from '../utils/format'

type EffectChip = {
  label: string
  tone: 'plain' | 'good' | 'warning' | 'power'
}

type FilterOption = {
  key: string
  label: string
}

const loading = ref(true)
const error = ref('')
const items = ref<ItemCatalogItem[]>([])
const searchText = ref('')
const activeType = ref('ALL')
const activeRarity = ref('ALL')
const activeRealm = ref('ALL')

const typeOptions: FilterOption[] = [
  { key: 'ALL', label: '全部' },
  { key: 'PILL', label: '丹药' },
  { key: 'MATERIAL', label: '材料' },
  { key: 'SKILL_MANUAL', label: '功法书' },
  { key: 'EQUIPMENT', label: '装备' },
  { key: 'TALISMAN', label: '符箓' },
  { key: 'OTHER', label: '其他' }
]

const rarityOptions: FilterOption[] = [
  { key: 'ALL', label: '全部品阶' },
  { key: 'COMMON', label: '凡品' },
  { key: 'UNCOMMON', label: '良品' },
  { key: 'RARE', label: '上品' },
  { key: 'EPIC', label: '极品' },
  { key: 'LEGENDARY', label: '传说' }
]

const realmOptions: FilterOption[] = [
  { key: 'ALL', label: '全部境界' },
  { key: 'QI_REFINING', label: '练气' },
  { key: 'FOUNDATION', label: '筑基' },
  { key: 'GOLDEN_CORE', label: '金丹' },
  { key: 'NASCHANT_SOUL', label: '元婴' }
]

const knownTypes = new Set(['PILL', 'MATERIAL', 'SKILL_MANUAL', 'EQUIPMENT', 'TALISMAN'])

const totalCount = computed(() => items.value.length)
const pillCount = computed(() => items.value.filter(item => item.itemType === 'PILL').length)
const materialCount = computed(() => items.value.filter(item => item.itemType === 'MATERIAL').length)
const equipmentCount = computed(() => items.value.filter(item => item.itemType === 'EQUIPMENT').length)
const rareCount = computed(() => items.value.filter(item => ['RARE', 'EPIC', 'LEGENDARY'].includes(item.rarity)).length)

const filteredItems = computed(() => {
  const query = searchText.value.trim().toLowerCase()
  return items.value.filter((item) => {
    const typeMatched = activeType.value === 'ALL'
      || item.itemType === activeType.value
      || (activeType.value === 'OTHER' && !knownTypes.has(item.itemType))
    const rarityMatched = activeRarity.value === 'ALL' || item.rarity === activeRarity.value
    const realmMatched = activeRealm.value === 'ALL' || item.realmRequired === activeRealm.value
    const textMatched = !query || [
      item.name,
      item.code,
      item.description,
      ...sourceSearchText(item),
      formatItemType(item.itemType),
      formatRarity(item.rarity),
      formatRealm(item.realmRequired)
    ].some(value => value.toLowerCase().includes(query))
    return typeMatched && rarityMatched && realmMatched && textMatched
  })
})

const activeTypeLabel = computed(() => typeOptions.find(option => option.key === activeType.value)?.label || '全部')
const activeRarityLabel = computed(() => rarityOptions.find(option => option.key === activeRarity.value)?.label || '全部品阶')
const activeRealmLabel = computed(() => realmOptions.find(option => option.key === activeRealm.value)?.label || '全部境界')

const sourceSearchText = (item: ItemCatalogItem) => (item.sources || [])
  .flatMap(source => [source.sourceType, source.label, source.detail, source.routeTarget])
  .filter(Boolean)

const loadCatalog = async () => {
  loading.value = true
  error.value = ''
  try {
    items.value = await api.itemCatalog()
  } catch (exception) {
    error.value = exception instanceof Error ? exception.message : '物品图鉴加载失败'
  } finally {
    loading.value = false
  }
}

const parseEffectJson = (effectJson: string) => {
  try {
    return JSON.parse(effectJson || '{}') as Record<string, unknown>
  } catch {
    return null
  }
}

const numberValue = (value: unknown) => typeof value === 'number' && Number.isFinite(value) ? value : null
const stringValue = (value: unknown) => typeof value === 'string' ? value : ''

const slotLabels: Record<string, string> = {
  WEAPON: '武器',
  ARMOR: '法袍',
  TALISMAN: '护符',
  BOOTS: '步履'
}

const battleSupplyLabels: Record<string, string> = {
  RETREAT_GUARD: '斗法撤退护符'
}

const sourceTypeLabels: Record<string, string> = {
  WORLD_NODE: '地图',
  DELVE_EVENT: '探幽',
  EXPLORATION_EVENT: '事件',
  SECRET_REALM: '秘境',
  SECRET_REALM_FIRST_CLEAR: '首通',
  NPC_DROP: '掉落',
  RECIPE: '副业',
  DAILY_TASK: '每日',
  SECT_TASK: '宗门',
  SECT_SHOP: '宗门',
  LONG_TASK: '派遣',
  MERCHANT: '商人'
}

const visibleSources = (item: ItemCatalogItem) => (item.sources || []).slice(0, 4)
const extraSourceCount = (item: ItemCatalogItem) => Math.max(0, (item.sources?.length || 0) - visibleSources(item).length)
const sourceTypeLabel = (sourceType: string) => sourceTypeLabels[sourceType?.toUpperCase?.() || ''] || '来源'

const effectChips = (item: ItemCatalogItem): EffectChip[] => {
  const parsed = parseEffectJson(item.effectJson)
  if (!parsed) return [{ label: '效果待辨', tone: 'warning' }]

  const chips: EffectChip[] = []
  const effects = Array.isArray(parsed.effects) ? parsed.effects : []
  for (const rawEffect of effects) {
    if (!rawEffect || typeof rawEffect !== 'object') continue
    const effect = rawEffect as Record<string, unknown>
    const type = stringValue(effect.type)
    const value = numberValue(effect.value)
    if (type === 'HEAL_HP' && value != null) chips.push({ label: `气血 +${value}%`, tone: 'good' })
    if (type === 'RESTORE_MP' && value != null) chips.push({ label: `灵力 +${value}%`, tone: 'good' })
    if (type === 'ADD_EXP' && value != null) chips.push({ label: `修为 +${value}`, tone: 'power' })
    if (type === 'CLEAR_PILL_TOXIN') chips.push({ label: '清丹毒', tone: 'warning' })
    if (type === 'REDUCE_PILL_TOXIN' && value != null) chips.push({ label: `化丹毒 ${value} 层`, tone: 'warning' })
    if (type === 'UNLOCK_SKILL') chips.push({ label: '领悟功法', tone: 'power' })
  }

  const slot = stringValue(parsed.slot)
  if (slot) chips.push({ label: slotLabels[slot] || slot, tone: 'plain' })
  const statFields: Array<[string, string]> = [
    ['hp', '气血'],
    ['mp', '灵力'],
    ['attack', '攻击'],
    ['defense', '防御']
  ]
  for (const [field, label] of statFields) {
    const value = numberValue(parsed[field])
    if (value != null && value > 0) chips.push({ label: `${label} +${value}`, tone: field === 'attack' ? 'power' : 'good' })
  }

  const battleSupply = stringValue(parsed.battleSupply)
  if (battleSupply) chips.push({ label: battleSupplyLabels[battleSupply] || battleSupply, tone: 'warning' })

  // 丹药副作用：按品阶累积的丹毒（由后端 pillToxinPerUse 提供，单一数据源）
  if (item.itemType === 'PILL') {
    const toxin = item.pillToxinPerUse ?? 0
    if (toxin > 0) chips.push({ label: `丹毒 +${toxin}`, tone: 'warning' })
  }

  if (chips.length === 0) {
    return [{ label: item.itemType === 'MATERIAL' ? '无直接效果' : '效果未明', tone: 'plain' }]
  }
  return chips
}

const itemToneClass = (item: ItemCatalogItem) => {
  if (item.itemType === 'PILL') return 'codex-item--pill'
  if (item.itemType === 'MATERIAL') return 'codex-item--material'
  if (item.itemType === 'SKILL_MANUAL') return 'codex-item--manual'
  if (item.itemType === 'EQUIPMENT') return 'codex-item--equipment'
  if (item.itemType === 'TALISMAN') return 'codex-item--talisman'
  return 'codex-item--other'
}

onMounted(() => {
  void loadCatalog()
})
</script>

<template>
  <SplitLayout :error="error" narrow-title="图鉴索引">
    <template #aside>
      <section class="codex-summary">
        <div class="codex-summary__icon"><BookOpen :size="22" /></div>
        <span class="text-label">物品资料</span>
        <strong>{{ totalCount }} 件已开放物品</strong>
        <small>图鉴收录当前版本全部启用模板，来源由奖励、掉落、配方、商店、派遣、秘境和地图配置解析生成。</small>
      </section>

      <div class="codex-stat-grid">
        <div class="codex-stat">
          <Sparkles :size="15" />
          <span>丹药</span>
          <strong>{{ pillCount }}</strong>
        </div>
        <div class="codex-stat">
          <PackageCheck :size="15" />
          <span>材料</span>
          <strong>{{ materialCount }}</strong>
        </div>
        <div class="codex-stat">
          <ShieldCheck :size="15" />
          <span>装备</span>
          <strong>{{ equipmentCount }}</strong>
        </div>
        <div class="codex-stat">
          <BookOpen :size="15" />
          <span>珍稀</span>
          <strong>{{ rareCount }}</strong>
        </div>
      </div>

      <section class="codex-filters" aria-label="图鉴筛选">
        <label>
          <span class="text-label">类型</span>
          <select v-model="activeType">
            <option v-for="option in typeOptions" :key="option.key" :value="option.key">{{ option.label }}</option>
          </select>
        </label>
        <label>
          <span class="text-label">品阶</span>
          <select v-model="activeRarity">
            <option v-for="option in rarityOptions" :key="option.key" :value="option.key">{{ option.label }}</option>
          </select>
        </label>
        <label>
          <span class="text-label">境界</span>
          <select v-model="activeRealm">
            <option v-for="option in realmOptions" :key="option.key" :value="option.key">{{ option.label }}</option>
          </select>
        </label>
      </section>
    </template>

    <template #default>
      <section class="codex-toolbar">
        <div>
          <span class="text-label">物品图鉴</span>
          <h1>物品图鉴</h1>
          <p>{{ activeTypeLabel }} · {{ activeRarityLabel }} · {{ activeRealmLabel }} · {{ filteredItems.length }} 件</p>
        </div>
        <label class="codex-search">
          <Search :size="16" />
          <input v-model="searchText" type="search" placeholder="搜索名称、来源、code 或描述" aria-label="搜索图鉴物品">
        </label>
      </section>

      <div v-if="loading" class="loading-skeleton" aria-busy="true" aria-label="物品图鉴加载中">
        <SkeletonBlock height="36px" width="36%" />
        <div class="loading-skeleton__grid" style="--skeleton-columns: 3">
          <SkeletonBlock height="176px" />
          <SkeletonBlock height="176px" />
          <SkeletonBlock height="176px" />
        </div>
      </div>

      <template v-else>
        <div v-if="filteredItems.length" class="codex-grid">
          <article v-for="item in filteredItems" :key="item.templateId" class="codex-item" :class="itemToneClass(item)">
            <header class="codex-item__head">
              <div>
                <strong>{{ item.name }}</strong>
                <small>{{ formatItemType(item.itemType) }} · {{ formatRarity(item.rarity) }} · {{ formatRealm(item.realmRequired) }}</small>
              </div>
              <span class="codex-item__mark">{{ formatItemType(item.itemType).slice(0, 1) }}</span>
            </header>

            <p class="codex-item__description">{{ item.description || '暂无描述' }}</p>

            <div class="codex-item__effects" aria-label="物品效果">
              <span v-for="chip in effectChips(item)" :key="chip.label" class="codex-effect" :class="`codex-effect--${chip.tone}`">
                {{ chip.label }}
              </span>
            </div>

            <footer class="codex-item__source">
              <span class="text-label">来源</span>
              <div v-if="visibleSources(item).length" class="codex-source-list">
                <RouterLink
                  v-for="source in visibleSources(item)"
                  :key="`${source.sourceType}-${source.label}-${source.detail}`"
                  :to="source.routeTarget || '/codex'"
                  class="codex-source"
                >
                  <span class="codex-source__type">{{ sourceTypeLabel(source.sourceType) }}</span>
                  <span class="codex-source__body">
                    <strong>{{ source.label }}</strong>
                    <small>{{ source.detail }}</small>
                  </span>
                  <ChevronRight :size="13" />
                </RouterLink>
                <span v-if="extraSourceCount(item) > 0" class="codex-source-more">另有 {{ extraSourceCount(item) }} 条来源</span>
              </div>
              <span v-else>来源未明</span>
            </footer>
          </article>
        </div>

        <div v-else class="state-panel">
          <strong>未找到匹配物品</strong>
          <span>调整搜索词、类型、品阶或境界筛选后再查看。</span>
        </div>
      </template>
    </template>
  </SplitLayout>
</template>

<style scoped>
.codex-summary {
  display: grid;
  gap: 7px;
  padding: 14px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 8%, transparent), transparent 62%),
    var(--color-surface);
}

.codex-summary__icon {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 8px;
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.codex-summary strong {
  font-size: 17px;
  line-height: 1.25;
}

.codex-summary small,
.codex-toolbar p,
.codex-item small,
.codex-item__source > span:last-child {
  color: var(--color-muted);
  line-height: 1.45;
}

.codex-stat-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.codex-stat {
  display: grid;
  min-width: 0;
  gap: 4px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.codex-stat svg {
  color: var(--color-primary);
}

.codex-stat span {
  color: var(--color-muted);
  font-size: 11px;
}

.codex-stat strong {
  font-size: 18px;
}

.codex-filters {
  display: grid;
  gap: 10px;
}

.codex-filters label {
  display: grid;
  gap: 5px;
}

.codex-filters select,
.codex-search input {
  width: 100%;
  min-width: 0;
}

.codex-toolbar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(240px, 360px);
  gap: 14px;
  align-items: end;
}

.codex-toolbar h1 {
  margin: 2px 0 4px;
  font-size: 28px;
  line-height: 1.15;
}

.codex-search {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  padding: 0 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.codex-search svg {
  flex: 0 0 auto;
  color: var(--color-muted);
}

.codex-search input {
  min-height: 40px;
  border: 0;
  background: transparent;
  outline: none;
}

.codex-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
  gap: 10px;
}

.codex-item {
  display: grid;
  grid-template-rows: auto minmax(42px, auto) 1fr auto;
  gap: 10px;
  min-width: 0;
  min-height: 176px;
  padding: 13px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(150deg, color-mix(in srgb, var(--codex-tone) 10%, transparent), transparent 58%),
    var(--color-surface);
}

.codex-item--pill {
  --codex-tone: var(--color-success);
}

.codex-item--material {
  --codex-tone: var(--color-warning);
}

.codex-item--equipment {
  --codex-tone: var(--color-primary);
}

.codex-item--manual {
  --codex-tone: var(--color-danger, var(--color-warning));
}

.codex-item--talisman,
.codex-item--other {
  --codex-tone: var(--color-info, var(--color-primary));
}

.codex-item__head {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 34px;
  gap: 8px;
  align-items: start;
}

.codex-item__head div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.codex-item__head strong {
  overflow-wrap: anywhere;
  font-size: 15px;
  line-height: 1.25;
}

.codex-item__mark {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border: 1px solid color-mix(in srgb, var(--codex-tone) 34%, var(--color-border));
  border-radius: 8px;
  background: color-mix(in srgb, var(--codex-tone) 12%, transparent);
  color: color-mix(in srgb, var(--codex-tone) 80%, var(--color-text));
  font-size: 13px;
  font-weight: 700;
}

.codex-item__description {
  margin: 0;
  color: var(--color-text);
  font-size: 13px;
  line-height: 1.5;
}

.codex-item__effects {
  display: flex;
  align-content: start;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 6px;
}

.codex-effect {
  max-width: 100%;
  padding: 4px 7px;
  border: 1px solid var(--color-border);
  border-radius: 999px;
  background: var(--color-bg-accent);
  color: var(--color-muted);
  font-size: 11px;
  line-height: 1.25;
  overflow-wrap: anywhere;
}

.codex-effect--good {
  border-color: color-mix(in srgb, var(--color-success) 32%, var(--color-border));
  background: color-mix(in srgb, var(--color-success) 10%, transparent);
  color: var(--color-success);
}

.codex-effect--warning {
  border-color: color-mix(in srgb, var(--color-warning) 35%, var(--color-border));
  background: color-mix(in srgb, var(--color-warning) 11%, transparent);
  color: var(--color-warning);
}

.codex-effect--power {
  border-color: color-mix(in srgb, var(--color-primary) 36%, var(--color-border));
  background: var(--color-primary-soft);
  color: var(--color-primary);
}

.codex-item__source {
  display: grid;
  gap: 3px;
  padding-top: 8px;
  border-top: 1px solid var(--color-border);
}

.codex-source-list {
  display: grid;
  gap: 6px;
}

.codex-source {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 7px;
  min-width: 0;
  padding: 6px 7px;
  border: 1px solid color-mix(in srgb, var(--codex-tone) 24%, var(--color-border));
  border-radius: 8px;
  background: color-mix(in srgb, var(--codex-tone) 7%, transparent);
  color: var(--color-text);
  text-decoration: none;
}

.codex-source:hover {
  border-color: color-mix(in srgb, var(--codex-tone) 48%, var(--color-border));
}

.codex-source__type {
  padding: 2px 5px;
  border-radius: 5px;
  background: var(--color-surface);
  color: var(--color-primary);
  font-size: 10px;
  font-weight: 700;
  white-space: nowrap;
}

.codex-source__body {
  display: grid;
  min-width: 0;
  gap: 1px;
}

.codex-source__body strong,
.codex-source__body small {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.codex-source__body strong {
  font-size: 12px;
}

.codex-source-more {
  color: var(--color-muted);
  font-size: 11px;
}

@media (max-width: 820px) {
  .codex-toolbar {
    grid-template-columns: 1fr;
  }
}
</style>
