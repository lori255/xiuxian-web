<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Shield, Swords, HeartPulse, Sparkles } from '@lucide/vue'
import { api, type Equipment, type PlayerInspect } from '../services/api'
import { addXiuxianEventListener, removeXiuxianEventListener, xiuxianEvents, type XiuxianCustomEvent } from '../utils/events'
import { formatRarity, formatRealmWithLevel, formatSpiritRoot } from '../utils/format'
import Modal from './Modal.vue'

const equipmentSlots = ['WEAPON', 'ARMOR', 'TALISMAN', 'BOOTS']

const show = ref(false)
const loading = ref(false)
const error = ref('')
const requestedTarget = ref<{ playerId: string; nickname: string } | null>(null)
const panel = ref<PlayerInspect | null>(null)

const title = computed(() => panel.value?.nickname || requestedTarget.value?.nickname || '修士面板')
const realmText = computed(() => panel.value ? formatRealmWithLevel(panel.value.realm, panel.value.realmLevel) : '境界未明')
const spiritRootText = computed(() => panel.value ? formatSpiritRoot(panel.value.spiritRoot) : '灵根未明')
const equipmentBySlot = computed(() => {
  const map = new Map<string, Equipment>()
  for (const item of panel.value?.equipment || []) {
    map.set(item.slot, item)
  }
  return map
})
const equipmentCount = computed(() => panel.value?.equipment.length || 0)

const slotLabel = (slot: string) => {
  const labels: Record<string, string> = { WEAPON: '法器', ARMOR: '护甲', TALISMAN: '护符', BOOTS: '步履' }
  return labels[slot] || slot
}

const signed = (value: number) => value > 0 ? `+${value}` : String(value)

const equipmentStats = (item: Equipment) => [
  item.attackBonus > 0 ? `攻 ${signed(item.attackBonus)}` : '',
  item.defenseBonus > 0 ? `防 ${signed(item.defenseBonus)}` : '',
  item.hpBonus > 0 ? `血 ${signed(item.hpBonus)}` : '',
  item.mpBonus > 0 ? `灵 ${signed(item.mpBonus)}` : ''
].filter(Boolean).join(' / ') || '无基础加成'

const affixText = (item: Equipment) => {
  try {
    const affixes = JSON.parse(item.affixJson || '{}') as Record<string, number>
    const labels: Record<string, string> = { hp: '气血', mp: '灵力', attack: '攻击', defense: '防御' }
    const parts = Object.entries(affixes)
      .filter(([, value]) => Number(value) > 0)
      .map(([key, value]) => `${labels[key] || key} +${value}`)
    return parts.length ? parts.join(' / ') : '无附加词缀'
  } catch {
    return '词缀待鉴定'
  }
}

const equipmentTooltip = (item: Equipment) => {
  return [
    `${item.name} · ${formatRarity(item.rarity)} · Lv.${item.level}`,
    `${slotLabel(item.slot)} · 需求 ${formatRealmWithLevel(item.realmRequired, 1)}`,
    `耐久 ${item.durability}/${item.maxDurability}`,
    `基础加成：${equipmentStats(item)}`,
    `附加词缀：${affixText(item)}`,
    item.description ? `说明：${item.description}` : ''
  ].filter(Boolean).join('\n')
}

const close = () => {
  show.value = false
}

const openPanel = async (event: XiuxianCustomEvent<typeof xiuxianEvents.playerInspectRequested>) => {
  const target = event.detail
  if (!target?.playerId) return
  requestedTarget.value = target
  show.value = true
  loading.value = true
  error.value = ''
  panel.value = null
  try {
    panel.value = await api.inspectPlayer(target.playerId)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '面板读取失败'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  addXiuxianEventListener(xiuxianEvents.playerInspectRequested, openPanel)
})

onBeforeUnmount(() => {
  removeXiuxianEventListener(xiuxianEvents.playerInspectRequested, openPanel)
})
</script>

<template>
  <Modal :show="show" :title="title" tag="公开面板" @update:show="close">
    <div class="inspect-panel">
      <div v-if="loading" class="inspect-state">
        <strong>正在观照对方气机...</strong>
        <span class="text-label">读取公开战斗属性与装备。</span>
      </div>

      <div v-else-if="error" class="inspect-state inspect-state--error">
        <strong>{{ error }}</strong>
        <span class="text-label">对方角色可能已不存在，或当前无法读取公开面板。</span>
      </div>

      <template v-else-if="panel">
        <section class="inspect-hero">
          <div class="inspect-avatar">{{ panel.nickname.slice(0, 1) }}</div>
          <div class="inspect-title">
            <span class="text-label">{{ spiritRootText }}</span>
            <strong>{{ realmText }}</strong>
            <small>{{ equipmentCount }}/4 件装备 · 公开战斗面板</small>
          </div>
          <div class="inspect-power">
            <span class="text-label">战力</span>
            <strong>{{ panel.powerScore.toLocaleString('zh-CN') }}</strong>
          </div>
        </section>

        <section class="inspect-stats">
          <div class="inspect-stat inspect-stat--power">
            <Sparkles :size="18" />
            <span>战力</span>
            <strong>{{ panel.powerScore.toLocaleString('zh-CN') }}</strong>
          </div>
          <div class="inspect-stat">
            <Swords :size="18" />
            <span>攻击</span>
            <strong>{{ panel.attack }}</strong>
          </div>
          <div class="inspect-stat">
            <Shield :size="18" />
            <span>防御</span>
            <strong>{{ panel.defense }}</strong>
          </div>
          <div class="inspect-stat inspect-stat--vitals">
            <HeartPulse :size="18" />
            <span>气血 / 灵力</span>
            <strong>{{ panel.hp }}/{{ panel.maxHp }} · {{ panel.mp }}/{{ panel.maxMp }}</strong>
          </div>
        </section>

        <section class="inspect-equipment">
          <article
            v-for="slot in equipmentSlots"
            :key="slot"
            class="inspect-equipment-slot"
            :class="{ empty: !equipmentBySlot.get(slot), 'inspect-equipment-slot--interactive': equipmentBySlot.get(slot) }"
            v-tooltip="equipmentBySlot.get(slot) ? equipmentTooltip(equipmentBySlot.get(slot)!) : ''"
          >
            <span class="inspect-equipment-slot__label">{{ slotLabel(slot) }}</span>
            <template v-if="equipmentBySlot.get(slot)">
              <strong>{{ equipmentBySlot.get(slot)!.name }}</strong>
              <span class="text-label">{{ formatRarity(equipmentBySlot.get(slot)!.rarity) }} · Lv.{{ equipmentBySlot.get(slot)!.level }}</span>
              <small>{{ equipmentStats(equipmentBySlot.get(slot)!) }}</small>
              <small>{{ affixText(equipmentBySlot.get(slot)!) }}</small>
              <span class="inspect-durability">耐久 {{ equipmentBySlot.get(slot)!.durability }}/{{ equipmentBySlot.get(slot)!.maxDurability }}</span>
            </template>
            <template v-else>
              <strong>未佩戴</strong>
              <span class="text-label">该部位暂无装备</span>
            </template>
          </article>
        </section>
      </template>
    </div>
  </Modal>
</template>

<style scoped>
.inspect-panel {
  display: grid;
  width: min(720px, calc(100vw - 48px));
  max-width: 100%;
  gap: 14px;
}

.inspect-state {
  display: grid;
  min-height: 180px;
  place-content: center;
  gap: 6px;
  text-align: center;
}

.inspect-state--error strong {
  color: var(--color-danger);
}

.inspect-hero {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 14px;
  align-items: center;
  padding: 14px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 10%, transparent), transparent 58%),
    var(--color-surface-muted);
}

.inspect-avatar {
  display: grid;
  width: 54px;
  aspect-ratio: 1;
  place-items: center;
  border: 1px solid color-mix(in srgb, var(--color-primary) 35%, var(--color-border));
  border-radius: 8px;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-size: 24px;
  font-weight: 700;
}

.inspect-title {
  display: grid;
  gap: 3px;
  min-width: 0;
}

.inspect-title strong {
  overflow: hidden;
  color: var(--color-text);
  font-size: 20px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.inspect-title small,
.inspect-power span {
  color: var(--color-muted);
  font-size: 12px;
}

.inspect-power {
  display: grid;
  justify-items: end;
  gap: 2px;
}

.inspect-power strong {
  color: var(--color-warning);
  font-size: 24px;
  line-height: 1;
}

.inspect-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}

.inspect-stat {
  display: grid;
  min-width: 0;
  gap: 5px;
  padding: 11px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.inspect-stat svg {
  color: var(--color-primary);
}

.inspect-stat span {
  color: var(--color-muted);
  font-size: 12px;
}

.inspect-stat strong {
  color: var(--color-text);
  font-size: 16px;
  line-height: 1.25;
  overflow-wrap: anywhere;
}

.inspect-stat--power strong {
  color: var(--color-warning);
}

.inspect-stat--vitals {
  grid-column: span 2;
}

.inspect-equipment {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.inspect-equipment-slot {
  display: grid;
  min-width: 0;
  gap: 5px;
  padding: 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-warning) 6%, transparent), transparent 48%),
    var(--color-surface);
}

.inspect-equipment-slot--interactive {
  cursor: help;
  transition: border-color var(--motion-fast), transform var(--motion-fast), background var(--motion-fast);
}

.inspect-equipment-slot--interactive:hover {
  border-color: color-mix(in srgb, var(--color-warning) 45%, var(--color-border));
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-warning) 11%, transparent), transparent 50%),
    var(--color-surface);
  transform: translateY(-1px);
}

.inspect-equipment-slot.empty {
  background: var(--color-surface-muted);
  opacity: 0.82;
}

.inspect-equipment-slot__label,
.inspect-durability {
  color: var(--color-muted);
  font-size: 12px;
}

.inspect-equipment-slot strong {
  overflow: hidden;
  color: var(--color-text);
  font-size: 15px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.inspect-equipment-slot small {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.35;
  overflow-wrap: anywhere;
}

@media (max-width: 700px) {
  .inspect-panel {
    width: min(100%, calc(100vw - 28px));
  }

  .inspect-hero {
    grid-template-columns: auto minmax(0, 1fr);
  }

  .inspect-power {
    grid-column: 1 / -1;
    justify-items: start;
  }

  .inspect-stats,
  .inspect-equipment {
    grid-template-columns: 1fr;
  }
}
</style>
