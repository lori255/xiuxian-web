<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api, type InventoryItem, type PlayerProfile } from '../services/api'

const items = ref<InventoryItem[]>([])
const player = ref<PlayerProfile | null>(null)
const activeType = ref('ALL')
const messages = ref<string[]>([])
const error = ref('')

const tabs = [
  { key: 'ALL', label: '全部' },
  { key: 'PILL', label: '丹药' },
  { key: 'MATERIAL', label: '材料' },
  { key: 'EQUIPMENT', label: '装备' }
]

interface ParsedItemEffect {
  type: string
  label: string
}

const filteredItems = computed(() => {
  if (activeType.value === 'ALL') {
    return items.value
  }
  return items.value.filter((item) => item.itemType === activeType.value)
})
const inCultivation = computed(() => player.value?.cultivationStatus === 'CULTIVATING')

const realmLabel = (realm: string) => {
  const labels: Record<string, string> = {
    QI_REFINING: '练气',
    FOUNDATION: '筑基',
    GOLDEN_CORE: '金丹',
    NASCHANT_SOUL: '元婴'
  }
  return labels[realm] || realm
}

const itemEffects = (item: InventoryItem): ParsedItemEffect[] => {
  const effects: ParsedItemEffect[] = []
  try {
    const parsed = JSON.parse(item.effectJson) as { effects?: Array<{ type?: string; value?: number }> }
    for (const effect of parsed.effects || []) {
      const value = effect.value || 0
      switch (effect.type) {
        case 'HEAL_HP':
          effects.push({ type: 'HEAL_HP', label: `气血 +${value}` })
          break
        case 'RESTORE_MP':
          effects.push({ type: 'RESTORE_MP', label: `灵力 +${value}` })
          break
        case 'ADD_EXP':
          effects.push({ type: 'ADD_EXP', label: `修为 +${value}` })
          break
        case 'CLEAR_PILL_TOXIN':
          effects.push({ type: 'CLEAR_PILL_TOXIN', label: '清除丹毒' })
          break
        case 'REDUCE_PILL_TOXIN':
          effects.push({ type: 'REDUCE_PILL_TOXIN', label: `化解丹毒 ${value} 层` })
          break
        default:
          if (effect.type) {
            effects.push({ type: effect.type, label: effect.type })
          }
      }
    }
  } catch {
    effects.push({ type: 'INVALID', label: '效果配置异常' })
  }
  if (item.itemType === 'PILL' && !effects.some((effect) => effect.type.includes('PILL_TOXIN'))) {
    effects.push({ type: 'SIDE_EFFECT', label: '副作用：丹毒 +1' })
  }
  return effects.length > 0 ? effects : [{ type: 'NONE', label: '暂无直接效果' }]
}

const effectClass = (type: string) => ({
  heal: type === 'HEAL_HP',
  mana: type === 'RESTORE_MP',
  exp: type === 'ADD_EXP',
  cleanse: type.includes('PILL_TOXIN'),
  warning: type === 'SIDE_EFFECT',
  muted: type === 'NONE'
})

const formatEffectExpire = (expiresAt: string | null) => {
  if (!expiresAt) {
    return '常驻'
  }
  const remain = Math.max(0, new Date(expiresAt).getTime() - Date.now())
  const hours = Math.floor(remain / 3_600_000)
  const minutes = Math.ceil((remain % 3_600_000) / 60_000)
  if (hours <= 0) {
    return `${minutes} 分钟后消散`
  }
  return `${hours} 小时 ${minutes} 分钟后消散`
}

const load = async () => {
  error.value = ''
  try {
    const [profile, inventory] = await Promise.all([api.me(), api.inventory()])
    player.value = profile
    items.value = inventory
  } catch (err) {
    error.value = err instanceof Error ? err.message : '背包加载失败'
  }
}

const useItem = async (item: InventoryItem) => {
  try {
    const result = await api.useItem(item.templateId, 1)
    player.value = result.player
    items.value = result.items
    messages.value.unshift(...result.messages)
  } catch (err) {
    messages.value.unshift(err instanceof Error ? err.message : '使用失败')
  }
}

onMounted(load)
</script>

<template>
  <section class="notice-bar">
    <strong>背包</strong>
    <span>{{ error || '丹药可直接使用，材料会在后续炼丹、打造系统中继续扩展。' }}</span>
  </section>

  <section class="work-grid inventory-layout">
    <article class="board-panel">
      <div class="panel-title">
        <h2>物品列表</h2>
        <span>{{ filteredItems.length }} 件</span>
      </div>

      <div class="tab-row">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          type="button"
          :class="{ active: activeType === tab.key }"
          @click="activeType = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="item-grid">
        <article v-for="item in filteredItems" :key="item.itemId" class="item-card">
          <div>
            <div class="item-tags">
              <span class="rarity-tag">{{ item.rarity }}</span>
              <span class="realm-tag">{{ realmLabel(item.realmRequired) }}</span>
            </div>
            <h3>{{ item.name }}</h3>
            <p>{{ item.description }}</p>
          </div>
          <div class="effect-chip-list">
            <span v-for="effect in itemEffects(item)" :key="effect.type + effect.label" :class="effectClass(effect.type)">
              {{ effect.label }}
            </span>
          </div>
          <dl>
            <div>
              <dt>数量</dt>
              <dd>{{ item.quantity }}</dd>
            </div>
            <div>
              <dt>类型</dt>
              <dd>{{ item.itemType }}</dd>
            </div>
            <div>
              <dt>来源</dt>
              <dd>{{ item.sourceText }}</dd>
            </div>
          </dl>
          <button type="button" :disabled="item.itemType !== 'PILL' || inCultivation" :title="inCultivation ? '闭关中不能使用物品' : ''" @click="useItem(item)">
            使用
          </button>
        </article>
      </div>
    </article>

    <aside class="activity-panel">
      <div class="panel-title">
        <h2>角色状态</h2>
        <span>{{ player?.realm }} {{ player?.realmLevel }}</span>
      </div>
      <div v-if="player" class="resource-list">
        <div><span>气血</span><strong>{{ player.hp }} / {{ player.maxHp }}</strong></div>
        <div><span>灵力</span><strong>{{ player.mp }} / {{ player.maxMp }}</strong></div>
        <div><span>修为</span><strong>{{ player.exp }}</strong></div>
        <div><span>灵石</span><strong>{{ player.spiritStone }}</strong></div>
      </div>
      <ol v-if="player?.statusEffects.length" class="message-list compact status-effect-list">
        <li v-for="effect in player.statusEffects" :key="effect.code">
          <strong>{{ effect.name }} x{{ effect.stackCount }}</strong>
          <span>{{ effect.type }} · {{ formatEffectExpire(effect.expiresAt) }}</span>
        </li>
      </ol>
      <ol class="message-list">
        <li v-for="message in messages" :key="message">{{ message }}</li>
      </ol>
    </aside>
  </section>
</template>
