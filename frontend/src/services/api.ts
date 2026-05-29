export interface ApiResponse<T> {
  success: boolean
  data: T
  message: string
}

export interface Skill {
  id: number
  code: string
  name: string
  type: string
  element: string
  damage: number
  mpCost: number
  cooldown: number
  description: string
  level: number
  equipped: boolean
}

export interface PlayerProfile {
  id: number
  username: string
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
  spiritStone: number
  currentRegionId: number
  cultivationStatus: string
  cultivationStartedAt: string | null
  skills: Skill[]
  statusEffects: StatusEffect[]
}

export interface StatusEffect {
  code: string
  name: string
  type: string
  stackCount: number
  effectValue: number
  expiresAt: string | null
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
  eventType: string
  narrative: string[]
  settled: boolean
  inCultivation: boolean
  cultivationStartedAt: string | null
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
  recommendationLevel: string
  recommendation: string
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

export interface TimelineRecord {
  id: string
  type: string
  title: string
  summary: string
  detailJson: string | null
  createdAt: string
}

const tokenKey = 'xiuxian-token'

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

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers)
  headers.set('Content-Type', 'application/json')
  if (authStore.token) {
    headers.set('Authorization', `Bearer ${authStore.token}`)
  }
  const response = await fetch(path, { ...options, headers })
  const payload = (await response.json()) as ApiResponse<T>
  if (!response.ok || !payload.success) {
    throw new Error(payload.message || '请求失败')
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
  me: () => request<PlayerProfile>('/api/player/me'),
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
  recentRewards: () => request<Array<{ id: number; sourceType: string; sourceId: string; rewardJson: string; createdAt: string }>>('/api/rewards/recent'),
  timelineRecords: () => request<TimelineRecord[]>('/api/records/timeline'),
  exploreStatus: () => request<ExploreStatus>('/api/explore/status'),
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
