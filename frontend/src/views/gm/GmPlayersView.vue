<template>
  <div class="gm-players">
    <div class="search-bar">
      <input v-model="searchKeyword" placeholder="搜索玩家（用户名或昵称）" @keyup.enter="loadPlayers" />
      <button @click="loadPlayers">搜索</button>
    </div>

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="error" class="error">{{ error }}</div>
    <div v-else>
      <table class="players-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>昵称</th>
            <th>境界</th>
            <th>修为</th>
            <th>灵石</th>
            <th>封禁状态</th>
            <th>最后在线</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="player in players" :key="player.id">
            <td>{{ player.id }}</td>
            <td>{{ player.username }}</td>
            <td>{{ player.nickname }}</td>
            <td>{{ player.realm }} {{ player.realmLevel }}</td>
            <td>{{ player.exp }}</td>
            <td>{{ player.spiritStone }}</td>
            <td>{{ player.banStatus }}</td>
            <td>{{ formatDate(player.lastOnlineAt) }}</td>
            <td>
              <button @click="viewDetail(player.id)">详情</button>
              <button @click="showGrantReward(player)">发奖</button>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="pagination">
        <button @click="prevPage" :disabled="currentPage <= 1">上一页</button>
        <span>第 {{ currentPage }} 页</span>
        <button @click="nextPage" :disabled="!hasMore">下一页</button>
      </div>
    </div>

    <div v-if="selectedPlayer" class="modal">
      <div class="modal-content">
        <h2>GM 发奖 - {{ selectedPlayer.nickname }}</h2>
        <div class="form-group">
          <label>原因</label>
          <input v-model="rewardForm.reason" placeholder="必填" />
        </div>
        <div class="form-group">
          <label>类型</label>
          <select v-model="rewardForm.targetType">
            <option value="ITEM">物品</option>
            <option value="CURRENCY">货币</option>
            <option value="STAT">属性</option>
          </select>
        </div>
        <div class="form-group">
          <label>代码</label>
          <input v-model="rewardForm.targetCode" placeholder="如 SPIRIT_STONE, EXP" />
        </div>
        <div class="form-group">
          <label>数量</label>
          <input v-model.number="rewardForm.quantity" type="number" />
        </div>
        <div class="modal-actions">
          <button @click="submitReward">提交</button>
          <button @click="selectedPlayer = null">取消</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { gmApi } from '../../services/gmApi'

const searchKeyword = ref('')
const currentPage = ref(1)
const pageSize = ref(20)
const players = ref<any[]>([])
const loading = ref(false)
const error = ref('')
const hasMore = ref(true)
const selectedPlayer = ref<any>(null)
const rewardForm = ref({
  reason: '',
  targetType: 'CURRENCY',
  targetCode: 'SPIRIT_STONE',
  quantity: 100,
  bindType: 'BOUND'
})

const loadPlayers = async () => {
  loading.value = true
  error.value = ''
  try {
    const res = await gmApi.listPlayers(currentPage.value, pageSize.value, searchKeyword.value) as any
    players.value = res.records
    hasMore.value = res.current < res.pages
  } catch (e: any) {
    error.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

const viewDetail = (playerId: number) => {
  window.open(`/gm/players/${playerId}`, '_blank')
}

const showGrantReward = (player: any) => {
  selectedPlayer.value = player
  rewardForm.value.reason = ''
}

const submitReward = async () => {
  if (!selectedPlayer.value || !rewardForm.value.reason) {
    alert('请填写原因')
    return
  }
  try {
    await gmApi.grantReward(selectedPlayer.value.id, {
      playerId: selectedPlayer.value.id,
      reason: rewardForm.value.reason,
      items: [{
        targetType: rewardForm.value.targetType,
        targetCode: rewardForm.value.targetCode,
        quantity: rewardForm.value.quantity,
        bindType: rewardForm.value.bindType
      }]
    })
    alert('发奖成功')
    selectedPlayer.value = null
    await loadPlayers()
  } catch (e: any) {
    alert('发奖失败: ' + (e.message || '未知错误'))
  }
}

const prevPage = () => {
  if (currentPage.value > 1) {
    currentPage.value--
    loadPlayers()
  }
}

const nextPage = () => {
  if (hasMore.value) {
    currentPage.value++
    loadPlayers()
  }
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

onMounted(() => {
  loadPlayers()
})
</script>

<style scoped>
.search-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.search-bar input {
  flex: 1;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

.search-bar button {
  padding: 8px 16px;
  background: #007bff;
  color: white;
  border: none;
  border-radius: 4px;
  cursor: pointer;
}

.players-table {
  width: 100%;
  border-collapse: collapse;
  margin-bottom: 16px;
}

.players-table th,
.players-table td {
  padding: 8px;
  border: 1px solid #ddd;
  text-align: left;
}

.players-table th {
  background: #f5f5f5;
  font-weight: 600;
}

.players-table button {
  margin-right: 4px;
  padding: 4px 8px;
  font-size: 12px;
  cursor: pointer;
}

.pagination {
  display: flex;
  justify-content: center;
  gap: 16px;
  align-items: center;
}

.modal {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  padding: 24px;
  border-radius: 8px;
  min-width: 400px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  margin-bottom: 4px;
  font-weight: 500;
}

.form-group input,
.form-group select {
  width: 100%;
  padding: 8px;
  border: 1px solid #ddd;
  border-radius: 4px;
}

.modal-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.loading,
.error {
  padding: 16px;
  text-align: center;
}

.error {
  color: red;
}
</style>
