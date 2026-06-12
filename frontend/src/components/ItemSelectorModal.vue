<template>
  <div class="modal" @click.self="$emit('close')">
    <div class="modal-content item-selector">
      <h2>选择物品</h2>
      <div class="search-bar">
        <input v-model="searchText" placeholder="搜索物品名称" />
        <select v-model="filterType">
          <option value="">全部类型</option>
          <option value="CONSUMABLE">消耗品</option>
          <option value="EQUIPMENT">装备</option>
          <option value="MATERIAL">材料</option>
          <option value="MANUAL">功法玉简</option>
        </select>
        <select v-model="filterRarity">
          <option value="">全部品质</option>
          <option value="COMMON">普通</option>
          <option value="UNCOMMON">良品</option>
          <option value="RARE">稀有</option>
          <option value="EPIC">史诗</option>
          <option value="LEGENDARY">传说</option>
        </select>
      </div>
      <div class="items-grid">
        <div v-for="item in filteredItems" :key="item.code"
             class="item-card" @click="selectItem(item)">
          <div class="item-name" :class="'rarity-' + item.rarity.toLowerCase()">
            {{ item.name }}
          </div>
          <div class="item-info">{{ item.itemType }} | {{ item.rarity }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { api } from '../services/api'

const emit = defineEmits(['close', 'select'])

const items = ref<any[]>([])
const searchText = ref('')
const filterType = ref('')
const filterRarity = ref('')

const filteredItems = computed(() => {
  return items.value.filter(item => {
    if (searchText.value && !item.name.includes(searchText.value)) return false
    if (filterType.value && item.itemType !== filterType.value) return false
    if (filterRarity.value && item.rarity !== filterRarity.value) return false
    return true
  })
})

const selectItem = (item: any) => {
  emit('select', item)
  emit('close')
}

onMounted(async () => {
  try {
    const res = await api.codexItems() as any
    items.value = res
  } catch (e) {
    console.error('加载物品失败', e)
  }
})
</script>

<style scoped>
.item-selector {
  max-width: 800px;
  max-height: 80vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.search-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.search-bar input,
.search-bar select {
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

.search-bar input {
  flex: 1;
}

.items-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
  overflow-y: auto;
  max-height: 60vh;
}

.item-card {
  padding: 12px;
  border: 1px solid #ddd;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.2s;
}

.item-card:hover {
  border-color: #007bff;
  box-shadow: 0 2px 8px rgba(0,123,255,0.2);
}

.item-name {
  font-weight: bold;
  margin-bottom: 4px;
}

.item-info {
  font-size: 12px;
  color: #666;
}

.rarity-common { color: #888; }
.rarity-uncommon { color: #1eff00; }
.rarity-rare { color: #0070dd; }
.rarity-epic { color: #a335ee; }
.rarity-legendary { color: #ff8000; }
</style>
