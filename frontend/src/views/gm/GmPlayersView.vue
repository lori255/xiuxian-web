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
              <button v-if="player.banStatus === 'NORMAL'" @click="showBanPlayerDialog(player)">封禁</button>
              <button v-else @click="submitUnban(player.id)">解封</button>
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
          <div style="display: flex; gap: 8px;">
            <input v-model="rewardForm.targetCode" placeholder="如 SPIRIT_STONE, EXP" style="flex: 1;" />
            <button v-if="rewardForm.targetType === 'ITEM'" type="button" @click="showItemSelector = true">选择物品</button>
          </div>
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

    <!-- 详情 Modal -->
    <div v-if="detailPlayer" class="modal">
      <div class="modal-content detail-modal">
        <h2>玩家详情 - {{ detailPlayer.nickname }}</h2>
        <button class="close-btn" @click="closeDetail">×</button>

        <div class="detail-section">
          <h3>基本信息</h3>
          <div class="info-grid">
            <div><strong>ID:</strong> {{ detailPlayer.id }}</div>
            <div><strong>用户名:</strong> {{ detailPlayer.username }}</div>
            <div><strong>角色:</strong> {{ detailPlayer.role }}</div>
            <div><strong>封禁状态:</strong> {{ detailPlayer.banStatus }}</div>
            <div><strong>灵根:</strong> {{ detailPlayer.spiritRoot }}</div>
            <div><strong>境界:</strong> {{ detailPlayer.realm }} {{ detailPlayer.realmLevel }}</div>
            <div><strong>修为:</strong> {{ detailPlayer.exp }}</div>
            <div><strong>灵石:</strong> {{ detailPlayer.spiritStone }}</div>
            <div><strong>HP:</strong> {{ detailPlayer.hp }} / {{ detailPlayer.maxHp }}</div>
            <div><strong>MP:</strong> {{ detailPlayer.mp }} / {{ detailPlayer.maxMp }}</div>
            <div><strong>攻击:</strong> {{ detailPlayer.attack }}</div>
            <div><strong>防御:</strong> {{ detailPlayer.defense }}</div>
            <div><strong>闭关状态:</strong> {{ detailPlayer.cultivationStatus || '无' }}</div>
            <div><strong>最后在线:</strong> {{ formatDate(detailPlayer.lastOnlineAt) }}</div>
          </div>
        </div>

        <div class="detail-section">
          <h3>改主档</h3>
          <div class="form-grid">
            <div class="form-group">
              <label>昵称</label>
              <input v-model="profileForm.nickname" />
            </div>
            <div class="form-group">
              <label>境界</label>
              <input v-model="profileForm.realm" />
            </div>
            <div class="form-group">
              <label>境界等级</label>
              <input v-model.number="profileForm.realmLevel" type="number" />
            </div>
            <div class="form-group">
              <label>修为</label>
              <input v-model.number="profileForm.exp" type="number" />
            </div>
            <div class="form-group">
              <label>灵石</label>
              <input v-model.number="profileForm.spiritStone" type="number" />
            </div>
            <div class="form-group">
              <label>HP</label>
              <input v-model.number="profileForm.hp" type="number" />
            </div>
            <div class="form-group">
              <label>MP</label>
              <input v-model.number="profileForm.mp" type="number" />
            </div>
            <div class="form-group">
              <label>攻击</label>
              <input v-model.number="profileForm.attack" type="number" />
            </div>
            <div class="form-group">
              <label>防御</label>
              <input v-model.number="profileForm.defense" type="number" />
            </div>
            <div class="form-group full-width">
              <label>修改原因</label>
              <input v-model="profileForm.reason" placeholder="必填" />
            </div>
          </div>
          <button @click="submitProfileUpdate">保存主档</button>
        </div>

        <div class="detail-section">
          <h3>操作</h3>
          <div class="action-buttons">
            <button v-if="detailPlayer.banStatus === 'NORMAL'" @click="showBanPlayerDialog(detailPlayer)">封禁</button>
            <button v-else @click="submitUnban(detailPlayer.id)">解封</button>
            <button @click="showDeductForm">扣除资源</button>
            <button v-if="detailPlayer.cultivationStatus === 'CULTIVATING' || detailPlayer.cultivationStatus === 'RESTING'"
                    @click="submitClearCultivation">清除闭关/打坐</button>
          </div>
        </div>

        <div class="detail-section">
          <h3>背包 ({{ detailPlayer.items.length }})</h3>
          <table class="items-table">
            <thead>
              <tr>
                <th>名称</th>
                <th>code</th>
                <th>品质</th>
                <th>数量</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in detailPlayer.items" :key="item.id">
                <td>{{ item.name }}</td>
                <td>{{ item.code }}</td>
                <td>{{ item.rarity }}</td>
                <td>{{ item.quantity }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="detail-section">
          <h3>最近奖励 ({{ detailPlayer.recentRewards.length }})</h3>
          <table class="rewards-table">
            <thead>
              <tr>
                <th>来源</th>
                <th>内容</th>
                <th>时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in detailPlayer.recentRewards" :key="r.id">
                <td>{{ r.sourceType }}</td>
                <td>{{ r.summary }}</td>
                <td>{{ formatDate(r.createdAt) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="detail-section">
          <h3>封禁记录 ({{ detailPlayer.banRecords.length }})</h3>
          <table class="ban-table">
            <thead>
              <tr>
                <th>原因</th>
                <th>封禁时间</th>
                <th>解封时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="b in detailPlayer.banRecords" :key="b.id">
                <td>{{ b.reason }}</td>
                <td>{{ formatDate(b.bannedAt) }}</td>
                <td>{{ b.unbannedAt ? formatDate(b.unbannedAt) : '-' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- 封禁 Dialog -->
    <div v-if="showBanDialog" class="modal">
      <div class="modal-content">
        <h2>封禁玩家</h2>
        <div class="form-group">
          <label>封禁原因</label>
          <input v-model="banForm.reason" placeholder="必填" />
        </div>
        <div class="modal-actions">
          <button @click="submitBan">确认封禁</button>
          <button @click="showBanDialog = false">取消</button>
        </div>
      </div>
    </div>

    <!-- 扣除 Dialog -->
    <div v-if="showDeductDialog" class="modal">
      <div class="modal-content">
        <h2>扣除资源</h2>
        <div class="form-group">
          <label>类型</label>
          <select v-model="deductForm.targetType">
            <option value="CURRENCY">货币</option>
            <option value="ITEM">物品</option>
          </select>
        </div>
        <div class="form-group">
          <label>代码/ID</label>
          <input v-model="deductForm.targetCode" placeholder="如 SPIRIT_STONE 或物品ID" />
        </div>
        <div class="form-group">
          <label>数量</label>
          <input v-model.number="deductForm.quantity" type="number" />
        </div>
        <div class="form-group">
          <label>原因</label>
          <input v-model="deductForm.reason" placeholder="必填" />
        </div>
        <div class="modal-actions">
          <button @click="submitDeduct">确认扣除</button>
          <button @click="showDeductDialog = false">取消</button>
        </div>
      </div>
    </div>

    <ItemSelectorModal v-if="showItemSelector" @close="showItemSelector = false" @select="onItemSelected" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { gmApi } from '../../services/gmApi'
import ItemSelectorModal from '../../components/ItemSelectorModal.vue'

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

const detailPlayer = ref<any>(null)
const profileForm = ref({
  nickname: '',
  realm: '',
  realmLevel: 0,
  exp: 0,
  spiritStone: 0,
  hp: 0,
  mp: 0,
  attack: 0,
  defense: 0,
  reason: ''
})
const banForm = ref({ reason: '' })
const deductForm = ref({
  targetType: 'CURRENCY',
  targetCode: 'SPIRIT_STONE',
  quantity: 0,
  reason: ''
})
const showDeductDialog = ref(false)
const showBanDialog = ref(false)
const showItemSelector = ref(false)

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

const viewDetail = async (playerId: number) => {
  try {
    const res = await gmApi.getPlayerDetail(playerId) as any
    detailPlayer.value = res
    profileForm.value.nickname = res.nickname
    profileForm.value.realm = res.realm
    profileForm.value.realmLevel = res.realmLevel
    profileForm.value.exp = res.exp
    profileForm.value.spiritStone = res.spiritStone
    profileForm.value.hp = res.hp
    profileForm.value.mp = res.mp
    profileForm.value.attack = res.attack
    profileForm.value.defense = res.defense
    profileForm.value.reason = ''
  } catch (e: any) {
    alert('加载详情失败: ' + (e.message || ''))
  }
}

const closeDetail = () => {
  detailPlayer.value = null
}

const submitProfileUpdate = async () => {
  if (!detailPlayer.value || !profileForm.value.reason) {
    alert('请填写修改原因')
    return
  }
  try {
    await gmApi.updatePlayerProfile(detailPlayer.value.id, profileForm.value)
    alert('更新成功')
    await viewDetail(detailPlayer.value.id)
    await loadPlayers()
  } catch (e: any) {
    alert('更新失败: ' + (e.message || ''))
  }
}

const showBanPlayerDialog = (player: any) => {
  selectedPlayer.value = player
  banForm.value.reason = ''
  showBanDialog.value = true
}

const submitBan = async () => {
  if (!selectedPlayer.value || !banForm.value.reason) {
    alert('请填写封禁原因')
    return
  }
  try {
    await gmApi.banPlayer(selectedPlayer.value.id, banForm.value)
    alert('封禁成功')
    showBanDialog.value = false
    selectedPlayer.value = null
    await loadPlayers()
    if (detailPlayer.value?.id === selectedPlayer.value?.id) {
      await viewDetail(detailPlayer.value.id)
    }
  } catch (e: any) {
    alert('封禁失败: ' + (e.message || ''))
  }
}

const submitUnban = async (playerId: number) => {
  if (!confirm('确认解封此玩家？')) return
  try {
    await gmApi.unbanPlayer(playerId)
    alert('解封成功')
    await loadPlayers()
    if (detailPlayer.value?.id === playerId) {
      await viewDetail(playerId)
    }
  } catch (e: any) {
    alert('解封失败: ' + (e.message || ''))
  }
}

const showDeductForm = async () => {
  deductForm.value.targetType = 'CURRENCY'
  deductForm.value.targetCode = 'SPIRIT_STONE'
  deductForm.value.quantity = 0
  deductForm.value.reason = ''
  showDeductDialog.value = true
}

const submitDeduct = async () => {
  if (!detailPlayer.value || !deductForm.value.reason || deductForm.value.quantity <= 0) {
    alert('请填写原因和数量')
    return
  }
  try {
    await gmApi.deductResource(detailPlayer.value.id, deductForm.value)
    alert('扣除成功')
    showDeductDialog.value = false
    await viewDetail(detailPlayer.value.id)
    await loadPlayers()
  } catch (e: any) {
    alert('扣除失败: ' + (e.message || ''))
  }
}

const submitClearCultivation = async () => {
  if (!detailPlayer.value) return
  if (!confirm('确认清除闭关/打坐状态？此操作不会结算修为。')) return
  try {
    await gmApi.clearCultivation(detailPlayer.value.id)
    alert('清除成功')
    await viewDetail(detailPlayer.value.id)
    await loadPlayers()
  } catch (e: any) {
    alert('清除失败: ' + (e.message || ''))
  }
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

const onItemSelected = (item: any) => {
  rewardForm.value.targetCode = item.code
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

.detail-modal {
  max-width: 900px;
  max-height: 90vh;
  overflow-y: auto;
}

.close-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  background: none;
  border: none;
  font-size: 24px;
  cursor: pointer;
}

.detail-section {
  margin-bottom: 24px;
  padding-bottom: 16px;
  border-bottom: 1px solid #eee;
}

.detail-section h3 {
  margin-bottom: 12px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.form-grid .full-width {
  grid-column: 1 / -1;
}

.action-buttons {
  display: flex;
  gap: 8px;
}

.items-table,
.rewards-table,
.ban-table {
  width: 100%;
  border-collapse: collapse;
  margin-top: 8px;
}

.items-table th,
.items-table td,
.rewards-table th,
.rewards-table td,
.ban-table th,
.ban-table td {
  padding: 8px;
  text-align: left;
  border: 1px solid #ddd;
}
</style>
