export interface ApiResponse<T> {
  success: boolean
  data: T
  message: string
  code?: string
}

export interface Skill {
  id: number
  code: string
  name: string
  type: string
  pathType: string
  element: string
  realmRequired: string
  damage: number
  mpCost: number
  cooldown: number
  description: string
  passiveEffectJson: string
  upgradeCostJson: string
  passiveSummary: string
  nextLevelSummary: string
  level: number
  equipped: boolean
  learned: boolean
  upgradeExpCost: number
  upgradeSpiritStoneCost: number
}

export interface PlayerProfile {
  id: number
  username: string
  role: 'PLAYER' | 'ADMIN' | string
  nickname: string
  spiritRoot: string
  realm: string
  realmLevel: number
  exp: number
  nextBreakthroughExp: number
  hp: number
  maxHp: number
  mp: number
  maxMp: number
  attack: number
  defense: number
  powerScore: number
  spiritStone: number
  currentRegionId: number
  cultivationStatus: string
  cultivationStartedAt: string | null
  skills: Skill[]
  statusEffects: StatusEffect[]
  equipment: Equipment[]
}

export interface Equipment {
  id: string
  slot: string
  itemTemplateId: number
  code: string
  name: string
  rarity: string
  realmRequired: string
  level: number
  durability: number
  maxDurability: number
  hpBonus: number
  mpBonus: number
  attackBonus: number
  defenseBonus: number
  upgradeSpiritStoneCost: number
  description: string
  affixJson: string
  effectJson: string
}

export interface StatusEffect {
  code: string
  name: string
  type: string
  stackCount: number
  effectValue: number
  expiresAt: string | null
}

export interface Title {
  code: string
  name: string
  rarity: string
  attrJson: string
  sourceText: string
  acquired: boolean
  equipped: boolean
  acquiredAt: string | null
}

export interface Achievement {
  code: string
  name: string
  achievementType: string
  progress: number
  targetCount: number
  completed: boolean
  rewardJson: string
  title: Title | null
  completedAt: string | null
}

export interface AuthResponse {
  token: string
  player: PlayerProfile
}

export interface CultivationStatus {
  player: PlayerProfile
  offlineSeconds: number
  gainedExp: number
  ratePerHour: number
  baseRatePerHour: number
  toxicityPenaltyPercent: number
  breakthroughMaterials: BreakthroughMaterial[]
  eventType: string
  narrative: string[]
  settled: boolean
  inCultivation: boolean
  cultivationStartedAt: string | null
}

export interface BreakthroughMaterial {
  code: string
  name: string
  itemType: string
  rarity: string
  requiredQuantity: number
  ownedQuantity: number
  sufficient: boolean
  sourceText: string
}

export interface MapRegion {
  id: number
  code: string
  name: string
  regionType: string
  minRealm: string
  cultivationRate: number
  riskLevel: number
  description: string
}

export interface NpcTemplate {
  id: number
  code: string
  name: string
  npcType: string
  realm: string
  realmLevel: number
  maxHp: number
  maxMp: number
  attack: number
  defense: number
  powerScore: number
  playerPowerScore: number
  regionId: number | null
  regionName: string
  regionMinRealm: string
  regionRiskLevel: number | null
  recommendationLevel: string
  recommendation: string
  profileText: string
  openingLine: string
  defeatLine: string
  victoryLine: string
}

export interface BattleFighter {
  id: string
  name: string
  type: string
  refId: number
  realm: string
  realmLevel: number
  hp: number
  maxHp: number
  mp: number
  maxMp: number
  attack: number
  defense: number
  buffs: string[]
}

export interface BattleRoom {
  roomId: string
  version: number
  playerId: number
  npcTemplateId: number
  status: 'ACTIVE' | 'FINISHED'
  roundNumber: number
  turnDeadline: string
  player: BattleFighter
  npc: BattleFighter
  playerCooldowns: Record<string, number>
  npcCooldowns: Record<string, number>
  winnerId: number | null
  summary: BattleSummary | null
  battleLog: string[]
}

export interface BattleSummary {
  totalDamageDealt: number
  totalDamageTaken: number
  totalHealing: number
  totalMpCost: number
  keyRound: number
  narrative: string[]
}

export interface TrainingSimulation {
  npcTemplateId: number
  npcName: string
  playerPowerScore: number
  npcPowerScore: number
  estimatedWinRate: number
  estimatedRounds: number
  recommendationLevel: string
  recommendation: string
  narrative: string[]
}

export interface DailyTask {
  code: string
  name: string
  taskType: string
  progress: number
  targetCount: number
  completed: boolean
  claimed: boolean
  rewardJson: string
}

export interface Recommendation {
  type: string
  title: string
  description: string
  route: string
}

export interface TodayGoals {
  tasks: DailyTask[]
  recommendation: Recommendation
  worldSummary: string
}

export interface RewardSummary {
  exp: number
  spiritStone: number
  items: string[]
  messages: string[]
}

export interface InventoryItem {
  itemId: number
  templateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  realmRequired: string
  sourceText: string
  description: string
  effectJson: string
  quantity: number
}

export interface MarketListing {
  id: string
  sellerPlayerId: number
  sellerName: string
  buyerPlayerId: number | null
  itemTemplateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  quantity: number
  unitPrice: number
  totalPrice: number
  estimateUnitPrice: number
  maxUnitPrice: number
  taxRatePercent: number
  taxAmount: number
  status: string
  listedAt: string
  soldAt: string | null
  canceledAt: string | null
}

export interface MarketAction {
  listing: MarketListing
  player: PlayerProfile
  inventory: InventoryItem[]
  messages: string[]
}

export interface ExploreChoice {
  code: string
  label: string
  risk: number
  costSpiritStone: number | null
  rewardJson: string
}

export interface ExploreEvent {
  sessionId: number
  eventId: number
  code: string
  regionId: number
  name: string
  eventType: string
  description: string
  choices: ExploreChoice[]
}

export interface ExploreStatus {
  dailyLimit: number
  usedCount: number
  remainingCount: number
  nextAvailableAt: string | null
  cooldownSeconds: number
  hasActiveSession: boolean
  intelRegionId: number | null
  intelRiskReduction: number
  intelRewardHint: string
  intelExpiresAt: string | null
}

export interface ExploreResolve {
  eventName: string
  choiceLabel: string
  success: boolean
  narrative: string[]
  messages: string[]
  reward: RewardSummary
  player: PlayerProfile
}

export interface ExploreIntel {
  regionId: number
  regionName: string
  costSpiritStone: number
  riskReduction: number
  rewardHint: string
  expiresAt: string
  status: ExploreStatus
}

export interface Sect {
  id: string
  name: string
  level: number
  fund: number
  notice: string
  ownerPlayerId: string
  memberCount: number
  joined: boolean
}

export interface SectMember {
  playerId: number
  nickname: string
  role: string
  contribution: number
  joinedAt: string
}

export interface SectOverview {
  sect: Sect | null
  me: SectMember | null
  members: SectMember[]
}

export interface SectTask {
  code: string
  name: string
  taskType: string
  costJson: string
  rewardJson: string
  contribution: number
  completedToday: boolean
}

export interface SectTaskComplete {
  task: SectTask
  reward: RewardSummary
  member: SectMember
  sect: Sect
}

export interface SectShopItem {
  id: number
  itemTemplateId: number
  code: string
  name: string
  rarity: string
  realmRequired: string
  costContribution: number
  weeklyLimit: number
  purchasedThisWeek: number
  remainingThisWeek: number | null
  available: boolean
}

export interface SectShopBuy {
  item: SectShopItem
  member: SectMember
  sect: Sect
  messages: string[]
}

export interface TimelineRecord {
  id: string
  type: string
  title: string
  summary: string
  detailJson: string | null
  createdAt: string
}

export interface BattleHistory {
  id: number
  battleType: string
  defenderNpcTemplateId: number
  winnerId: number | null
  result: string
  battleLogJson: string
  createdAt: string
}

export interface ExplorationHistory {
  id: number
  regionId: number
  eventTemplateId: number
  status: string
  selectedChoice: string | null
  resultJson: string | null
  createdAt: string
  resolvedAt: string | null
}

export interface RewardRecord {
  id: number
  sourceType: string
  sourceTypeName: string
  sourceId: string
  sourceName: string
  rewardJson: string
  createdAt: string
}

export interface CodeLabels {
  labels: Record<string, string>
}

export interface RankingEntry {
  rank: number
  playerId: number
  nickname: string
  realm: string
  realmLevel: number
  exp: number
  spiritStone: number
  powerScore: number
  metricValue: number | null
  metricLabel: string
  updatedAt: string | null
}

export interface Ranking {
  type: string
  title: string
  entries: RankingEntry[]
  updatedAt: string
}

export interface AdminResourceType {
  type: string
  name: string
  count: number
  enabledCount: number
}

export interface AdminResource {
  type: string
  id: number
  code: string
  name: string
  enabled: boolean
  summary: Record<string, unknown>
}

export interface WorldChronicle {
  id: number
  eventType: string
  playerId: number | null
  title: string
  content: string
  payloadJson: string
  createdAt: string
}

export interface WorldState {
  stateDate: string
  code: string
  name: string
  summary: string
  cultivationRateMultiplier: number
  battleRewardMultiplier: number
  explorationRewardMultiplier: number
  explorationRiskMultiplier: number
  rareDropChanceMultiplier: number
  generatedAt: string
}

export interface LongTaskTemplate {
  code: string
  name: string
  taskType: string
  durationMinutes: number
  costJson: string
  rewardJson: string
  slotType: string
  available: boolean
  lockedReason: string
}

export interface PlayerLongTask {
  id: string
  templateCode: string
  name: string
  taskType: string
  status: 'RUNNING' | 'READY' | 'CLAIMED' | 'CANCELED' | string
  slotType: string
  costJson: string
  rewardJson: string
  startedAt: string
  finishAt: string
  claimedAt: string | null
  canceledAt: string | null
  remainingSeconds: number
}

export interface LongTaskList {
  templates: LongTaskTemplate[]
  tasks: PlayerLongTask[]
}

export interface LongTaskAction {
  task: PlayerLongTask
  reward: RewardSummary | null
  player: PlayerProfile
  messages: string[]
}

export interface Facility {
  code: string
  name: string
  facilityType: string
  level: number
  maxLevel: number
  slotCount: number
  unlocked: boolean
  upgradeCostJson: string
  effectJson: string
  description: string
  unlockedTaskCodes: string[]
  unlockedAt: string | null
}

export interface FacilityOverview {
  facilities: Facility[]
  cultivationBonusPercent: number
  player: PlayerProfile
}

export interface FacilityAction {
  facility: Facility
  player: PlayerProfile
  messages: string[]
}

const tokenKey = 'xiuxian-token'
const authExpiredMessages = new Set(['缺少登录令牌', '登录已失效'])
const authExpiredCodes = new Set(['AUTH_MISSING', 'AUTH_EXPIRED'])

export class ApiError extends Error {
  status: number
  code: string

  constructor(message: string, status: number, code = 'ERROR') {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export const authStore = {
  get token() {
    return localStorage.getItem(tokenKey)
  },
  setToken(token: string) {
    localStorage.setItem(tokenKey, token)
  },
  clear() {
    localStorage.removeItem(tokenKey)
  }
}

type RequestOptions = RequestInit & { silent?: boolean }

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { silent, ...fetchOptions } = options
  const headers = new Headers(fetchOptions.headers)
  headers.set('Content-Type', 'application/json')
  if (authStore.token) {
    headers.set('Authorization', `Bearer ${authStore.token}`)
  }
  const response = await fetch(path, { ...fetchOptions, headers })
  const payload = (await response.json().catch(() => ({
    success: false,
    data: null,
    message: response.status >= 500 ? '服务器内部错误，请稍后再试' : '请求失败',
    code: response.status >= 500 ? 'INTERNAL_ERROR' : 'HTTP_ERROR'
  }))) as ApiResponse<T>
  if (!response.ok || !payload.success) {
    const message = payload.message || '请求失败'
    const code = payload.code || 'ERROR'
    if (silent) {
      throw new ApiError(message, response.status, code)
    }
    if (response.status === 401 || authExpiredCodes.has(code) || authExpiredMessages.has(message)) {
      authStore.clear()
      window.dispatchEvent(new CustomEvent('xiuxian:auth-expired', { detail: { message } }))
    } else {
      window.dispatchEvent(new CustomEvent('xiuxian:api-error', { detail: { message } }))
    }
    throw new ApiError(message, response.status, code)
  }
  return payload.data
}

export const api = {
  async register(username: string, password: string, nickname: string, spiritRoot: string) {
    const result = await request<AuthResponse>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ username, password, nickname, spiritRoot })
    })
    authStore.setToken(result.token)
    return result
  },
  async login(username: string, password: string) {
    const result = await request<AuthResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password })
    })
    authStore.setToken(result.token)
    return result
  },
  codeLabels: () => request<CodeLabels>('/api/meta/code-labels', { silent: true }),
  adminResourceTypes: () => request<AdminResourceType[]>('/api/admin/resources/types'),
  adminResources: (type: string) => request<AdminResource[]>(`/api/admin/resources/${type}`),
  reloadAdminResources: () => request<AdminResourceType[]>('/api/admin/resources/reload', { method: 'POST' }),
  me: () => request<PlayerProfile>('/api/player/me'),
  skillCatalog: () => request<Skill[]>('/api/skills'),
  learnSkill: (skillId: number) => request<PlayerProfile>('/api/skills/learn', {
    method: 'POST',
    body: JSON.stringify({ skillId })
  }),
  equipSkill: (skillId: number) => request<PlayerProfile>('/api/skills/equip', {
    method: 'POST',
    body: JSON.stringify({ skillId })
  }),
  unequipSkill: (skillId: number) => request<PlayerProfile>('/api/skills/unequip', {
    method: 'POST',
    body: JSON.stringify({ skillId })
  }),
  upgradeSkill: (skillId: number) => request<PlayerProfile>('/api/skills/upgrade', {
    method: 'POST',
    body: JSON.stringify({ skillId })
  }),
  cultivationStatus: () => request<CultivationStatus>('/api/cultivation/status'),
  startCultivation: () => request<CultivationStatus>('/api/cultivation/start', { method: 'POST' }),
  settleCultivation: () => request<CultivationStatus>('/api/cultivation/settle', { method: 'POST' }),
  breakthrough: () => request<{ success: boolean; event: string; narrative: string[]; player: PlayerProfile }>('/api/cultivation/breakthrough', { method: 'POST' }),
  todayGoals: () => request<TodayGoals>('/api/goals/today'),
  claimGoal: (taskCode: string) => request<{ task: DailyTask; reward: RewardSummary; player: PlayerProfile }>(`/api/goals/${taskCode}/claim`, { method: 'POST' }),
  inventory: () => request<InventoryItem[]>('/api/inventory'),
  useItem: (itemId: number, quantity = 1) => request<{ player: PlayerProfile; items: InventoryItem[]; messages: string[] }>('/api/inventory/use', {
    method: 'POST',
    body: JSON.stringify({ itemId, quantity })
  }),
  equipItem: (itemId: number) => request<PlayerProfile>('/api/inventory/equip', {
    method: 'POST',
    body: JSON.stringify({ itemId })
  }),
  unequipItem: (itemId: number) => request<PlayerProfile>('/api/inventory/unequip', {
    method: 'POST',
    body: JSON.stringify({ itemId })
  }),
  autoEquip: () => request<PlayerProfile>('/api/inventory/auto-equip', { method: 'POST' }),
  upgradeEquipment: (equipmentId: string) => request<PlayerProfile>('/api/equipment/upgrade', {
    method: 'POST',
    body: JSON.stringify({ equipmentId })
  }),
  repairEquipment: (equipmentId: string) => request<PlayerProfile>('/api/equipment/repair', {
    method: 'POST',
    body: JSON.stringify({ equipmentId })
  }),
  sellItem: (itemId: number, quantity = 1) => request<{ player: PlayerProfile; items: InventoryItem[]; gainedSpiritStone: number; messages: string[] }>('/api/inventory/sell', {
    method: 'POST',
    body: JSON.stringify({ itemId, quantity })
  }),
  marketListings: () => request<MarketListing[]>('/api/market/listings'),
  myMarketListings: () => request<MarketListing[]>('/api/market/mine'),
  createMarketListing: (itemTemplateId: number, quantity: number, unitPrice: number) => request<MarketAction>('/api/market/listings', {
    method: 'POST',
    body: JSON.stringify({ itemTemplateId, quantity, unitPrice })
  }),
  buyMarketListing: (listingId: string) => request<MarketAction>(`/api/market/${listingId}/buy`, { method: 'POST' }),
  cancelMarketListing: (listingId: string) => request<MarketAction>(`/api/market/${listingId}/cancel`, { method: 'POST' }),
  recentRewards: () => request<RewardRecord[]>('/api/rewards/recent'),
  achievements: () => request<Achievement[]>('/api/achievements'),
  titles: () => request<Title[]>('/api/titles'),
  equipTitle: (titleCode: string) => request<PlayerProfile>('/api/titles/equip', {
    method: 'POST',
    body: JSON.stringify({ titleCode })
  }),
  sects: () => request<Sect[]>('/api/sects'),
  mySect: () => request<SectOverview>('/api/sects/me'),
  createSect: (name: string, notice: string) => request<SectOverview>('/api/sects', {
    method: 'POST',
    body: JSON.stringify({ name, notice })
  }),
  joinSect: (sectId: string) => request<SectOverview>(`/api/sects/${sectId}/join`, { method: 'POST' }),
  leaveSect: () => request<SectOverview>('/api/sects/leave', { method: 'POST' }),
  sectTasks: () => request<SectTask[]>('/api/sects/tasks'),
  completeSectTask: (taskCode: string) => request<SectTaskComplete>(`/api/sects/tasks/${taskCode}/complete`, { method: 'POST' }),
  sectShop: () => request<SectShopItem[]>('/api/sects/shop'),
  buySectShopItem: (shopItemId: number) => request<SectShopBuy>('/api/sects/shop/buy', {
    method: 'POST',
    body: JSON.stringify({ shopItemId })
  }),
  timelineRecords: () => request<TimelineRecord[]>('/api/records/timeline'),
  battleHistory: () => request<BattleHistory[]>('/api/battle/history'),
  explorationHistory: () => request<ExplorationHistory[]>('/api/exploration/history'),
  rewardHistory: () => request<RewardRecord[]>('/api/rewards/history'),
  ranking: (type: string) => request<Ranking>(`/api/rankings/${type}`),
  worldToday: () => request<WorldState>('/api/world/today'),
  refreshWorldToday: () => request<WorldState>('/api/world/refresh-today', { method: 'POST' }),
  worldChronicle: (limit = 30) => request<WorldChronicle[]>(`/api/world/chronicle?limit=${limit}`),
  longTasks: () => request<LongTaskList>('/api/long-tasks'),
  startLongTask: (templateCode: string) => request<LongTaskAction>('/api/long-tasks/start', {
    method: 'POST',
    body: JSON.stringify({ templateCode })
  }),
  claimLongTask: (taskId: string) => request<LongTaskAction>(`/api/long-tasks/${taskId}/claim`, { method: 'POST' }),
  cancelLongTask: (taskId: string) => request<LongTaskAction>(`/api/long-tasks/${taskId}/cancel`, { method: 'POST' }),
  facilities: () => request<FacilityOverview>('/api/facilities'),
  unlockFacility: (facilityCode: string) => request<FacilityAction>('/api/facilities/unlock', {
    method: 'POST',
    body: JSON.stringify({ facilityCode })
  }),
  upgradeFacility: (facilityCode: string) => request<FacilityAction>('/api/facilities/upgrade', {
    method: 'POST',
    body: JSON.stringify({ facilityCode })
  }),
  exploreStatus: () => request<ExploreStatus>('/api/explore/status'),
  buyExploreIntel: (regionId: number) => request<ExploreIntel>('/api/explore/intel', {
    method: 'POST',
    body: JSON.stringify({ regionId })
  }),
  startExplore: (regionId: number) => request<ExploreEvent>('/api/explore/start', {
    method: 'POST',
    body: JSON.stringify({ regionId })
  }),
  resolveExplore: (sessionId: number, choiceCode: string) => request<ExploreResolve>('/api/explore/resolve', {
    method: 'POST',
    body: JSON.stringify({ sessionId, choiceCode })
  }),
  regions: () => request<MapRegion[]>('/api/world/regions'),
  npcs: () => request<NpcTemplate[]>('/api/npc/challenges'),
  refreshNpc: () => request<unknown[]>('/api/npc/refresh', { method: 'POST' }),
  startNpcBattle: (npcTemplateId: number) => request<BattleRoom>('/api/battle/npc/start', {
    method: 'POST',
    body: JSON.stringify({ npcTemplateId })
  }),
  simulateTraining: (npcTemplateId: number) => request<TrainingSimulation>('/api/battle/training/simulate', {
    method: 'POST',
    body: JSON.stringify({ npcTemplateId })
  }),
  battleRoom: (roomId: string) => request<BattleRoom>(`/api/battle/${roomId}`),
  useSkill: (roomId: string, skillId: number, stance = 'BALANCED') => request<BattleRoom>(`/api/battle/${roomId}/action`, {
    method: 'POST',
    body: JSON.stringify({ skillId, stance })
  })
}
