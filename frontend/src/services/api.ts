import { authStore, request } from './http'
export { ApiError, authStore } from './http'
export type { ApiResponse } from './http'

export type ApiId = string

import type { EffectPreviewItem } from '../types/item'

export interface PlayerDetailResponse {
  id: number
  username: string
  nickname: string
  role: string
  banStatus: string
  spiritRoot: string
  realm: string
  realmLevel: number
  exp: number
  hp: number
  maxHp: number
  mp: number
  maxMp: number
  attack: number
  defense: number
  spiritStone: number
  cultivationStatus: string | null
  cultivationStartedAt: string | null
  lastOnlineAt: string
  createdAt: string
  updatedAt: string
  items: PlayerItemSummary[]
  recentRewards: RewardRecordSummary[]
  banRecords: BanRecordSummary[]
}

export interface PlayerItemSummary {
  id: number
  code: string
  name: string
  quantity: number
  rarity: string
}

export interface RewardRecordSummary {
  id: number
  sourceType: string
  sourceId: string
  createdAt: string
  summary: string
}

export interface BanRecordSummary {
  id: number
  reason: string
  bannedBy: number
  bannedAt: string
  unbannedBy: number | null
  unbannedAt: string | null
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
  upgradeCostJson: string
  passiveSummary: string
  nextLevelSummary: string
  level: number
  equipped: boolean
  learned: boolean
  upgradeExpCost: number
  upgradeSpiritStoneCost: number
  manualCode: string
  acquisitionSummary: string
  acquisitionSources: ItemCatalogSource[]
}

export interface ForgetSkillResult {
  skillId: number
  skillCode: string
  skillName: string
  refundedExp: number
  refundedSpiritStone: number
  profile: PlayerProfile
}

export interface PlayerProfile {
  id: number
  username: string
  role: 'PLAYER' | 'ADMIN' | string
  nickname: string
  spiritRoot: string
  spiritRootEffect: SpiritRootEffect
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
  currentRegionId: ApiId
  cultivationStatus: string
  cultivationStartedAt: string | null
  skills: Skill[]
  statusEffects: StatusEffect[]
  equipment: Equipment[]
}

export interface SpiritRootEffect {
  code: string
  name: string
  hpBonus: number
  mpBonus: number
  attackBonus: number
  defenseBonus: number
  cultivationRatePercent: number
  breakthroughRatePercent: number
  hpPercentBonus: number
  mpPercentBonus: number
  attackPercentBonus: number
  defensePercentBonus: number
  elementDamagePercent: number
  professionBonusPercent: number
  exploreBonusPercent: number
  affinityElements: string[]
  effectTexts: string[]
}

export interface SpiritRootRequirement {
  code: string
  name: string
  itemTemplateId: ApiId
  required: number
  owned: number
  sufficient: boolean
  sources: ItemCatalogSource[]
}

export interface SpiritRootOption {
  targetRoot: string
  targetName: string
  effect: SpiritRootEffect
  minRealm: string
  minRealmLevel: number
  spiritStoneCost: number
  cooldownHours: number
  cooldownReadyAt: string | null
  realmSufficient: boolean
  cooldownReady: boolean
  canChange: boolean
  disabledReason: string
  requirements: SpiritRootRequirement[]
}

export interface SpiritRootOptions {
  currentRoot: string
  currentRootName: string
  options: SpiritRootOption[]
}

export interface SpiritRootChangeResult {
  fromRoot: string
  fromRootName: string
  toRoot: string
  toRootName: string
  message: string
  consumed: string[]
  profile: PlayerProfile
}

export interface RulePreviewItem {
  targetType: string
  targetCode: string
  name: string
  quantity: number
  label: string
}

export interface SpiritRootHistory {
  id: ApiId
  fromRoot: string
  fromRootName: string
  toRoot: string
  toRootName: string
  costJson: string
  status: string
  createdAt: string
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
  effectPreview?: EffectPreviewItem[]
}

export interface PlayerInspect {
  playerId: number
  nickname: string
  spiritRoot: string
  realm: string
  realmLevel: number
  hp: number
  maxHp: number
  mp: number
  maxMp: number
  attack: number
  defense: number
  powerScore: number
  equipment: Equipment[]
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
  sources: ItemCatalogSource[]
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
  rewardPreview: RulePreviewItem[]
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
  resting: boolean
  cultivationStartedAt: string | null
  recoveredHp: number
  recoveredMp: number
}

export interface BreakthroughMaterial {
  code: string
  name: string
  itemType: string
  rarity: string
  requiredQuantity: number
  ownedQuantity: number
  sufficient: boolean
  sources: ItemCatalogSource[]
}

export interface MapRegion {
  id: ApiId
  code: string
  parentId: ApiId | null
  name: string
  hierarchyType: string
  regionType: string
  minRealm: string
  cultivationRate: number
  riskLevel: number
  description: string
  sortOrder: number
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
  regionId: ApiId | null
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
  refId: ApiId
  spiritRoot: string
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

export interface BattleUnit {
  unitId: string
  side: 'ALLY' | 'ENEMY' | string
  slotIndex: number
  controller: 'PLAYER' | 'PUPPET' | 'NPC' | string
  playerId: ApiId | null
  npcTemplateId: ApiId | null
  fighter: BattleFighter
}

export interface BattleRoom {
  roomId: string
  version: number
  playerId: ApiId
  npcTemplateId: ApiId | null
  defenderPlayerId: ApiId | null
  pvp: boolean
  defenderAuto: boolean
  pendingPlayerSkillId: ApiId | null
  pendingPlayerStance: string
  pendingDefenderSkillId: ApiId | null
  pendingDefenderStance: string
  sourceType: string
  sourceId: string | null
  sourceName: string
  status: 'ACTIVE' | 'FINISHED'
  roundNumber: number
  turnDeadline: string
  units: BattleUnit[]
  schemaVersion: number | null
  player?: BattleFighter
  npc?: BattleFighter
  supplies: BattleSupply[]
  playerCooldowns: Record<string, number>
  npcCooldowns: Record<string, number>
  winnerId: ApiId | null
  summary: BattleSummary | null
  battleLog: string[]
}

export interface PlayerChallengeResult {
  status: 'PENDING' | 'STARTED' | 'AUTO_STARTED' | 'DECLINED' | string
  challengeId: string
  challengerId: ApiId
  challengerName: string
  defenderId: ApiId
  defenderName: string
  room: BattleRoom | null
  message: string
}

export interface PlayerChallengeInvite {
  challengeId: string
  challengerId: ApiId
  challengerName: string
  defenderId: ApiId
  defenderName: string
  expiresAt: string
}

export interface BattleSupply {
  itemTemplateId: number
  code: string
  name: string
  supplyType: string
  quantity: number
  consumed: boolean
}

export interface BattleSummary {
  totalDamageDealt: number
  totalDamageTaken: number
  totalHealing: number
  totalMpCost: number
  keyRound: number
  narrative: string[]
  followUpActions: BattleFollowUpAction[]
}

export interface BattleFollowUpAction {
  actionType: string
  label: string
  description: string
  routeTarget: string
  sourceType: string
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

export interface BattlePrepare {
  npcTemplateId: number
  npcName: string
  realmText: string
  playerPowerScore: number
  npcPowerScore: number
  estimatedWinRate: number
  recommendationLevel: string
  recommendation: string
  sourceType: string
  sourceName: string
  preparationHints: string[]
  failureBranches: string[]
  retreatCosts: string[]
  linkedSystems: string[]
}

export interface PlayerIntel {
  id: number
  intelType: string
  intelTypeName: string
  sourceType: string
  sourceTypeName: string
  sourceId: string
  sourceName: string
  title: string
  summary: string
  routeTarget: string
  visibility: string
  expiresAt: string | null
  createdAt: string
}

export interface SocialCard {
  id: string
  channelType: string
  cardType: string
  cardTypeName: string
  title: string
  summary: string
  sourceType: string
  sourceId: string
  sourceName: string
  routeTarget: string
  tags: string[]
  actions: string[]
  createdAt: string
}

export interface GameResultCard {
  resultType: string
  resultTypeName: string
  title: string
  summary: string
  severity: 'INFO' | 'RISK' | 'IMPORTANT' | string
  sourceType: string
  sourceId: string
  sourceName: string
  routeTarget: string
  highlights: string[]
  linkedSystems: string[]
  nextRoutes: string[]
  effects: Record<string, unknown>
  nextActions: Array<{
    actionType: string
    label: string
    routeTarget: string
    confirmRequired: boolean
  }>
  idempotencyKey: string
}

export interface DailyTask {
  code: string
  name: string
  taskType: string
  progress: number
  targetCount: number
  completed: boolean
  claimed: boolean
  rewardPreview: RulePreviewItem[]
}

export interface Recommendation {
  type: string
  title: string
  description: string
  route: string
}

export interface GameObjective {
  objectiveType: string
  objectiveTypeName: string
  sourceType: string
  sourceId: string
  sourceName: string
  title: string
  description: string
  reason: string
  riskText: string
  routeTarget: string
  priority: number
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
  sources: ItemCatalogSource[]
  description: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse: number
  quantity: number
}


export interface ItemCatalogSource {
  sourceType: string
  label: string
  detail: string
  routeTarget: string
}

export interface ItemSource {
  sourceType: string
  sourceTypeName: string
  sourceId: number | null
  sourceCode: string | null
  label: string
  detail: string
  route: string
  actionText: string
  tags: string[]
  priority: number | null
  derivedFrom: string | null
}

export interface ItemUsage {
  usageType: string
  usageTypeName: string
  targetId: number | null
  targetCode: string | null
  label: string
  detail: string
  route: string
  actionText: string
  quantityText: string
  tags: string[]
  priority: number | null
  derivedFrom: string | null
}

export interface ItemDetailResponse {
  id: number
  code: string
  name: string
  type: string
  typeName: string
  rarity: string
  rarityName: string
  realmRequired: string
  realmName: string
  description: string
  effectText: string
  spiritRootRequired: string | null
  sources: ItemSource[]
  usages: ItemUsage[]
}

export interface CodexItemEntry {
  codexEntryId: number
  itemId: number
  code: string
  name: string
  type: string
  typeName: string
  rarity: string
  rarityName: string
  realmRequired: string
  realmName: string
  description: string
  effectText: string
  spiritRootRequired: string | null
  pillToxinPerUse: number | null
  unlocked: boolean
  sourcesPreview: ItemSource[]
  sortOrder: number
}

export interface ChatMessage {
  id: ApiId
  channelType: 'HALL' | 'PRIVATE' | string
  senderPlayerId: ApiId
  senderName: string
  receiverPlayerId: ApiId | null
  receiverName: string
  content: string
  giftItemTemplateId: ApiId | null
  giftItemName: string
  giftQuantity: number
  mine: boolean
  createdAt: string
}

export interface ChatContact {
  playerId: ApiId
  username: string
  nickname: string
  realm: string
  realmLevel: number
  online: boolean
  lastMessage: string
  lastMessageAt: string | null
  unread: boolean
}

export interface Profession {
  code: string
  name: string
  description: string
  level: number
  exp: number
  enabled: boolean
  selected: boolean
  selectable: boolean
  lockedReason: string
  maxLevel: number
  currentLevelExp: number
  nextLevelExp: number
  levelProgressPercent: number
}

export interface RecipeMaterial {
  code: string
  name: string
  itemType: string
  rarity: string
  requiredQuantity: number
  ownedQuantity: number
  sufficient: boolean
  sources: ItemCatalogSource[]
}

export interface RecipeOutput {
  code: string
  name: string
  itemType: string
  rarity: string
  quantity: number
  description: string
}

export interface Recipe {
  code: string
  professionCode: string
  professionName: string
  name: string
  minLevel: number
  unlocked: boolean
  canCraft: boolean
  disabledReason: string
  requirements: RecipeMaterial[]
  outputs: RecipeOutput[]
  usageTags: string[]
  successRatePercent: number
}

export interface ProfessionOverview {
  professions: Profession[]
  recipes: Recipe[]
}

export interface CraftResult {
  overview: ProfessionOverview
  inventory: InventoryItem[]
  messages: string[]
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
  realmRequired?: string
  sources?: ItemCatalogSource[]
  description?: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse?: number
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

export interface MarketBuyOrder {
  id: string
  buyerPlayerId: number
  buyerName: string
  sellerPlayerId: number | null
  sellerName: string
  itemTemplateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  realmRequired?: string
  sources?: ItemCatalogSource[]
  description?: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse?: number
  quantity: number
  unitPrice: number
  totalPrice: number
  estimateUnitPrice: number
  maxUnitPrice: number
  taxRatePercent: number
  taxAmount: number
  escrowAmount: number
  status: string
  intentType: string
  intentText: string
  createdAt: string
  filledAt: string | null
  canceledAt: string | null
}

export interface MarketBuyOrderAction {
  order: MarketBuyOrder
  player: PlayerProfile
  inventory: InventoryItem[]
  messages: string[]
}

export interface MerchantInfo {
  id: number
  code: string
  name: string
  description: string
  buyMarkupPercent: number
  sellDiscountPercent: number
  dailySpecialCount: number
}

export interface MerchantOffer {
  offerId: string
  merchantId: number
  merchantName: string
  itemTemplateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  realmRequired: string
  sources: ItemCatalogSource[]
  description: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse: number
  offerType: string
  estimateUnitPrice: number
  buyPrice: number
  sellPrice: number
  stockLimit: number
  remainingStock: number
  rarityWeight: number
  refreshDate: string
}

export interface MerchantSellableItem {
  playerItemId: number
  itemTemplateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  realmRequired: string
  sources: ItemCatalogSource[]
  description: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse: number
  quantity: number
  estimateUnitPrice: number
  sellPrice: number
}

export interface MerchantOverview {
  merchant: MerchantInfo
  normalOffers: MerchantOffer[]
  dailySpecialOffers: MerchantOffer[]
  sellableItems: MerchantSellableItem[]
}

export interface MerchantTradeAction {
  player: PlayerProfile
  inventory: InventoryItem[]
  offer: MerchantOffer | null
  soldItem: MerchantSellableItem | null
  messages: string[]
}

export interface MerchantTradeRecord {
  id: string
  merchantId: number
  merchantName: string
  itemTemplateId: number
  code: string
  name: string
  tradeType: string
  quantity: number
  unitPrice: number
  totalPrice: number
  estimateUnitPrice: number
  createdAt: string
}

export interface MarketCatalogItem {
  itemTemplateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  realmRequired: string
  sources: ItemCatalogSource[]
  description: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse: number
  estimateUnitPrice: number
  maxUnitPrice: number
}

export interface MarketPriceSignal {
  itemTemplateId: number
  code: string
  name: string
  itemType: string
  rarity: string
  estimateUnitPrice: number
  minListingUnitPrice: number | null
  maxBuyOrderUnitPrice: number | null
  latestTradeUnitPrice: number | null
  latestTradeTotalPrice: number | null
  latestTradeType: string | null
  latestTradeAt: string | null
  listedQuantity: number
  demandedQuantity: number
  signalText: string
}

export interface ExploreChoice {
  code: string
  label: string
  risk: number
  costSpiritStone: number | null
  rewardJson: string
}

export interface ExploreEvent {
  sessionId: ApiId
  eventId: ApiId
  code: string
  regionId: ApiId
  nodeId: ApiId | null
  nodeName: string
  nodeTypeName: string
  riskLevel: number | null
  spiritDensity: number | null
  specialLocationName: string
  name: string
  eventType: string
  description: string
  supplies: ExploreSupply[]
  choices: ExploreChoice[]
}

export interface ExploreSupply {
  itemTemplateId: number
  code: string
  name: string
  supplyType: string
  quantity: number
  riskReduction: number
  effectText: string
}

export interface ExploreStatus {
  dailyLimit: number
  usedCount: number
  remainingCount: number
  nextAvailableAt: string | null
  cooldownSeconds: number
  hasActiveSession: boolean
  currentNodeId: ApiId | null
  currentNodeName: string
  currentNodeType: string
  currentNodeTypeName: string
  currentContinentName: string
  currentZoneName: string
  currentNodeDescription: string
  currentRiskLevel: number | null
  currentSpiritDensity: number | null
  currentSpecialLocationName: string
  intelRegionId: ApiId | null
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
  resultCard: GameResultCard | null
}

export interface ExploreIntel {
  regionId: ApiId
  regionName: string
  costSpiritStone: number
  riskReduction: number
  rewardHint: string
  expiresAt: string
  status: ExploreStatus
}

export interface EventChainChoice {
  code: string
  label: string
  risk: number
  effect: string
  routeTarget: string
  rewardJson: string
}

export interface EventChain {
  id: ApiId
  chainCode: string
  chainName: string
  nodeId: ApiId | null
  nodeName: string
  currentStep: number
  maxSteps: number
  status: string
  title: string
  content: string
  linkedSystems: string[]
  discoveredClues: string[]
  choices: EventChainChoice[]
  expiresAt: string
  messages: string[]
  resultCard: GameResultCard | null
}

export interface SecretRealm {
  runId: ApiId
  realmCode: string
  realmName: string
  nodeId: ApiId | null
  nodeName: string
  entranceText: string
  currentStep: number
  stepCount: number
  status: string
  currentTitle: string
  currentType: string
  pendingStep: number | null
  battleRoomId: string | null
  rewardsJson: string
  firstClearAvailable: boolean
  canContinue: boolean
  canRetreat: boolean
  canClaim: boolean
  expiresAt: string
  messages: string[]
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
  maxLevel: number
  nextLevelCost: number
  canUpgrade: boolean
  upgradeUnavailableReason: string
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
  dailyTaskLimit: number
}

export interface SectResourcePoint {
  id: number
  nodeId: ApiId
  nodeName: string
  resourceType: string
  resourceName: string
  terrainType: string
  terrainName: string
  riskLevel: number
  discoveredByName: string
  discoveredAt: string
  lastReportedAt: string
  reportCount: number
  routeTarget: string
}

export interface SectTask {
  code: string
  name: string
  taskType: string
  costPreview: RulePreviewItem[]
  rewardPreview: RulePreviewItem[]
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
  itemType: string
  rarity: string
  realmRequired: string
  sources: ItemCatalogSource[]
  description: string
  effectPreview?: EffectPreviewItem[]
  pillToxinPerUse: number
  sectLevelRequired: number
  costContribution: number
  weeklyLimit: number
  purchasedThisWeek: number
  remainingThisWeek: number | null
  available: boolean
  unavailableReason: string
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
  resultCard: GameResultCard | null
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
  targets: RulePreviewItem[]
  createdAt: string
}

export interface CodeLabels {
  labels: Record<string, string>
}

export interface ClientConfig {
  naturalHpRecoveryRatioPerHour: number
  naturalMpRecoveryRatioPerHour: number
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
  writable: boolean
  hasCode: boolean
  hasEnabled: boolean
}

export interface AdminResource {
  type: string
  id: number
  code: string
  name: string
  enabled: boolean
  summary: Record<string, unknown>
}

export interface ConfigDraft {
  id: number
  configType: string
  configCode: string
  draftData: string
  status: string
  createdBy: number
  updatedBy: number
  createdAt: string
  updatedAt: string
}

export interface ConfigVersion {
  id: number
  configType: string
  configCode: string
  versionNumber: number
  versionData: string | null
  operationType: string
  publishedBy: number
  publishedAt: string
}

export interface ConfigDiff {
  draft: Record<string, unknown> | null
  current: Record<string, unknown> | null
}

export interface ConfigValidateResult {
  valid: boolean
  errors: string[]
}

export interface AdminAuditLog {
  id: number
  adminUserId: number
  operationType: string
  targetType: string
  targetId: string | null
  targetCode: string | null
  requestSummary: string | null
  beforeData: string | null
  afterData: string | null
  result: string
  errorMessage: string | null
  ipAddress: string | null
  userAgent: string | null
  createdAt: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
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

export interface SkyPhenomenonSummary {
  code: string
  name: string
  description: string
  effectSummaries: string[]
}

export interface SkyPhenomenonToday {
  activeDate: string
  phenomena: SkyPhenomenonSummary[]
}

export interface TowerProgress {
  weekKey: string
  highestFloor: number
  previousHighestFloor: number
  sweepUsed: boolean
  weeklyRewardClaimed: boolean
}

export interface TowerModifier {
  code: string
  name: string
  description: string
}

export interface TowerStatus {
  progress: TowerProgress
  nextFloor: number
  sweepTargetFloor: number
  weeklyAuxiliaryEstimate: number
  modifiers: TowerModifier[]
}

export interface NatalStageCost {
  targetStage: number
  effectiveSuccessPercent: number
  baseSuccessPercent: number
  mainMaterialCount: number
  auxMaterialCount: number
  spiritStoneCost: number
  failRefundHalf: boolean
  pityReady: boolean
  stageCapAllows: boolean
  ownedMain: number
  ownedAux: number
  ownedSpiritStone: number
}

export interface NatalArtifactOption {
  artifactCode: string
  name: string
  description: string
  current: boolean
}

export interface NatalArtifactStatus {
  awakened: boolean
  artifactCode: string | null
  name: string | null
  description: string | null
  stage: number
  stageCap: number
  failStreak: number
  pityThreshold: number
  dormant: boolean
  hpBonus: number
  mpBonus: number
  attackBonus: number
  defenseBonus: number
  milestonePercent: number
  preferredAuxCodes: string[]
  embryoCount: number
  canAwaken: boolean
  availableArtifacts: NatalArtifactOption[]
  nextStageCost: NatalStageCost | null
}

export interface NatalForgeResult {
  success: boolean
  pityTriggered: boolean
  targetStage: number
  refundedMain: number
  refundedSpiritStone: number
  message: string
  status: NatalArtifactStatus
}

export interface HuntResult {
  victory: boolean
  rounds: number
  partySize: number
  targetName: string
  exp: number
  spiritStone: number
  lendShare: number
  borrowedNickname: string | null
  dailyUsed: number
  dailyLimit: number
  rewardMessages: string[]
  battleLog: string[]
}

export interface PetView {
  id: string
  petCode: string
  name: string
  element: string
  rarity: string
  level: number
  levelCap: number
  exp: number
  expToNext: number
  active: boolean
  hp: number
  attack: number
  defense: number
  skills: string[]
}

export interface AuctionLot {
  lotId: string
  itemName: string
  rarity: string | null
  quantity: number
  startPrice: number
  currentBid: number | null
  currentBidderId: string | null
  currentBidderName: string | null
  viewerLeading: boolean
  minNextBid: number
  endsAt: string
  status: string
}

export interface CodexTypeProgress {
  codexType: string
  name: string
  unlocked: number
  total: number
  percent: number
}

export interface CodexOverview {
  overallPercent: number
  totalUnlocked: number
  totalAll: number
  types: CodexTypeProgress[]
}

export interface RaidTeam {
  id: string
  name: string
  leaderId: string
  createdAt: string
  disbandedAt: string | null
}

export interface RaidTeamMember {
  id: string
  teamId: string
  playerId: string
  role: string
  isPuppet: number
  joinedAt: string
}

export interface RaidRun {
  id: string
  teamId: string
  raidCode: string
  weekKey: string
  startedAt: string
  expiresAt: string
  scheduledWindowStart: string | null
  stageStateJson: string
  status: string
}

export interface RaidStageResult {
  stageCleared: boolean
  runCleared: boolean
  stageIndex: number
  stageName: string
  rounds: number
  ferocity: number
  bossHpRemaining: number
  rewardMessages: string[]
  battleLog: string[]
}

export interface RaidLootRoll {
  id: string
  runId: string
  itemTemplateId: string
  quantity: number
  deadline: string
  assignedPlayerId: string | null
  settled: number
}

export interface TowerChallenge {
  success: boolean
  progress: TowerProgress
  spiritStone: number
  messages: string[]
}

export interface TowerWeeklyReward {
  progress: TowerProgress
  auxiliaryGranted: number
  auxiliaryConverted: number
  spiritStone: number
  messages: string[]
}

export interface TowerRankingEntry {
  rank: number
  playerId: ApiId
  nickname: string
  highestFloor: number
  updatedAt: string
}

export interface WorldBossContribution {
  playerId: number
  nickname: string
  damage: number
  attackCount: number
  damagePercent: number
  lastAttackAt: string | null
}

export interface WorldBossRewardTier {
  code: string
  label: string
  minDamage: number
  minPercent: number
  rewardPreview: RulePreviewItem[]
  eligible: boolean
}

export interface WorldBossCurrent {
  spawnId: number
  bossCode: string
  name: string
  realm: string
  status: string
  maxHp: number
  remainingHp: number
  startedAt: string
  endsAt: string
  defeatedAt: string | null
  attackCooldownSeconds: number
  dailyAttackCount: number
  dailyAttackLimit: number
  myDamage: number
  myAttackCount: number
  myLastAttackAt: string | null
  nextAttackAvailableInSeconds: number
  rewardClaimed: boolean
  claimedTier: string
  bestEligibleTier: WorldBossRewardTier | null
  rewardTiers: WorldBossRewardTier[]
  topContributions: WorldBossContribution[]
}

export interface WorldBossBattleStart {
  battle: BattleRoom
  boss: WorldBossCurrent
  notice: string
}

export interface WorldBossClaim {
  tierCode: string
  tierLabel: string
  reward: RewardSummary
  boss: WorldBossCurrent
}

export interface NodeAction {
  code: string
  name: string
  description: string
  riskLabel: string
  riskLevel: number
  costText: string
  rewardHint: string
  routeHint: string
  routeTarget: string
  enabled: boolean
  disabledReason: string
  preparationHints: string[]
  linkedSystems: string[]
  failureRisks: string[]
  followUpRoutes: string[]
}

export interface MapNode {
  id: ApiId
  code: string
  regionId: ApiId
  name: string
  nodeType: string
  nodeTypeName: string
  archetype: string
  archetypeLabel: string
  continentName: string
  zoneName: string
  dangerLevel: number
  spiritDensity: number
  description: string
  resourceTags: string[]
  encounterTags: string[]
  discoveryLevel: string
  exploreDepth: number
  maxDepth: number
  fullyExplored: boolean
  conquered: boolean
  depthHint: string
  coreEntryLabel: string
  coreEntryRoute: string
  current: boolean
  reachable: boolean
  disabledReason: string
  travelSeconds: number
  spiritStoneCost: number
  hasTeleport: boolean
  teleportCost: number | null
  actions: NodeAction[]
}

export interface NodeDropItem {
  itemCode: string
  itemName: string
  chancePercent: number
}

export interface NodeDropChannel {
  channel: string
  channelLabel: string
  items: NodeDropItem[]
}

export interface DelveEventChoice {
  code: string
  label: string
  risk: number
  costSpiritStone: number | null
  rewardHint: string
}

export interface DelvePendingEvent {
  eventId: ApiId
  code: string
  title: string
  description: string
  choices: DelveEventChoice[]
}

export interface NodeDelve {
  nodeId: ApiId
  nodeName: string
  currentDepth: number
  maxDepth: number
  status: string
  riskPercent: number
  lastEventTitle: string
  lastEventDetail: string
  pendingHaul: string[]
  atCore: boolean
  coreLabel: string
  coreRoute: string
  awaitingChoice: boolean
  pendingEvent: DelvePendingEvent | null
}

export interface NodeWorldMap {
  currentNode: MapNode
  nodes: MapNode[]
  continents: string[]
  zones: string[]
  messages: string[]
  traveling: boolean
  destinationNodeId: ApiId | null
  destinationName: string
  travelArriveAt: string
  remainingTravelSeconds: number
  resultCard: GameResultCard | null
  delve: NodeDelve | null
}

export interface LongTaskTemplate {
  code: string
  name: string
  taskType: string
  durationMinutes: number
  costPreview: RulePreviewItem[]
  rewardPreview: RulePreviewItem[]
  slotType: string
  durationOptions: LongTaskDurationOption[]
  available: boolean
  lockedReason: string
}

export interface LongTaskDurationOption {
  tier: string
  label: string
  description: string
  durationMinutes: number
  costPreview: RulePreviewItem[]
  rewardPreview: RulePreviewItem[]
}

export interface PlayerLongTask {
  id: string
  templateCode: string
  name: string
  taskType: string
  status: 'RUNNING' | 'READY' | 'CLAIMED' | 'CANCELED' | string
  slotType: string
  durationTier: string
  costPreview: RulePreviewItem[]
  rewardPreview: RulePreviewItem[]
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

export const api = {
  async register(username: string, password: string, nickname: string) {
    const result = await request<AuthResponse>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ username, password, nickname })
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
  clientConfig: () => request<ClientConfig>('/api/meta/client-config', { silent: true }),
  adminResourceTypes: () => request<AdminResourceType[]>('/api/admin/resources/types'),
  adminResources: (type: string) => request<AdminResource[]>(`/api/admin/resources/${type}`),
  reloadAdminResources: () => request<AdminResourceType[]>('/api/admin/resources/reload', { method: 'POST' }),
  adminResourceGetDraft: (type: string, code: string) =>
    request<ConfigDraft>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/draft`, { silent: true }),
  adminResourceSaveDraft: (type: string, code: string, data: Record<string, unknown>) =>
    request<ConfigDraft>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/draft`, {
      method: 'POST',
      body: JSON.stringify({ data })
    }),
  adminResourceValidate: (type: string, code: string, data: Record<string, unknown>) =>
    request<ConfigValidateResult>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/validate`, {
      method: 'POST',
      body: JSON.stringify({ data })
    }),
  adminResourcePublish: (type: string, code: string, note: string) =>
    request<void>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/publish`, {
      method: 'POST',
      body: JSON.stringify({ note })
    }),
  adminResourceVersions: (type: string, code: string) =>
    request<ConfigVersion[]>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/versions`),
  adminResourceVersion: (type: string, code: string, versionNumber: number) =>
    request<ConfigVersion>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/versions/${versionNumber}`),
  adminResourceRollback: (type: string, code: string, versionNumber: number) =>
    request<void>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/versions/${versionNumber}/rollback`, {
      method: 'POST'
    }),
  adminResourceDiff: (type: string, code: string) =>
    request<ConfigDiff>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/diff`),
  adminResourceToggleEnabled: (type: string, code: string, enabled: boolean) =>
    request<void>(`/api/admin/resources/${type}/${encodeURIComponent(code)}/enabled`, {
      method: 'PUT',
      body: JSON.stringify({ enabled })
    }),
  adminAuditLogs: (params: { page?: number; size?: number; operationType?: string; targetType?: string }) => {
    const search = new URLSearchParams()
    if (params.page) search.set('page', String(params.page))
    if (params.size) search.set('size', String(params.size))
    if (params.operationType) search.set('operationType', params.operationType)
    if (params.targetType) search.set('targetType', params.targetType)
    return request<PageResult<AdminAuditLog>>(`/api/admin/audit?${search.toString()}`)
  },
  me: () => request<PlayerProfile>('/api/player/me'),
  inspectPlayer: (playerId: ApiId | number) => request<PlayerInspect>(`/api/player/${String(playerId)}/inspect`),
  skillCatalog: () => request<Skill[]>('/api/skills'),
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
  forgetSkill: (skillId: number) => request<ForgetSkillResult>('/api/skills/forget', {
    method: 'POST',
    body: JSON.stringify({ skillId })
  }),
  cultivationStatus: () => request<CultivationStatus>('/api/cultivation/status'),
  startCultivation: () => request<CultivationStatus>('/api/cultivation/start', { method: 'POST' }),
  settleCultivation: () => request<CultivationStatus>('/api/cultivation/settle', { method: 'POST' }),
  breakthrough: () => request<{ success: boolean; event: string; narrative: string[]; player: PlayerProfile }>('/api/cultivation/breakthrough', { method: 'POST' }),
  restStatus: () => request<CultivationStatus>('/api/cultivation/rest/status'),
  startRest: () => request<CultivationStatus>('/api/cultivation/rest/start', { method: 'POST' }),
  settleRest: () => request<CultivationStatus>('/api/cultivation/rest/settle', { method: 'POST' }),
  todayGoals: () => request<TodayGoals>('/api/goals/today'),
  gameObjectives: () => request<GameObjective[]>('/api/goals/objectives'),
  claimGoal: (taskCode: string) => request<{ task: DailyTask; reward: RewardSummary; player: PlayerProfile }>(`/api/goals/${taskCode}/claim`, { method: 'POST' }),
  inventory: () => request<InventoryItem[]>('/api/inventory'),
  itemDetail: (code: string) => request<ItemDetailResponse>(`/api/items/${encodeURIComponent(code)}/detail`),
  codexItems: () => request<CodexItemEntry[]>('/api/codex/items'),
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
  professions: () => request<ProfessionOverview>('/api/professions'),
  selectProfession: (professionCode: string) => request<ProfessionOverview>('/api/professions/select', {
    method: 'POST',
    body: JSON.stringify({ professionCode })
  }),
  craftRecipe: (recipeCode: string) => request<CraftResult>('/api/professions/craft', {
    method: 'POST',
    body: JSON.stringify({ recipeCode })
  }),
  marketListings: () => request<MarketListing[]>('/api/market/listings'),
  myMarketListings: () => request<MarketListing[]>('/api/market/mine'),
  marketCatalog: () => request<MarketCatalogItem[]>('/api/market/catalog'),
  marketPriceSignals: () => request<MarketPriceSignal[]>('/api/market/price-signals'),
  marketBuyOrders: () => request<MarketBuyOrder[]>('/api/market/buy-orders'),
  myMarketBuyOrders: () => request<MarketBuyOrder[]>('/api/market/buy-orders/mine'),
  createMarketListing: (itemTemplateId: number, quantity: number, unitPrice: number) => request<MarketAction>('/api/market/listings', {
    method: 'POST',
    body: JSON.stringify({ itemTemplateId, quantity, unitPrice })
  }),
  buyMarketListing: (listingId: string) => request<MarketAction>(`/api/market/${listingId}/buy`, { method: 'POST' }),
  cancelMarketListing: (listingId: string) => request<MarketAction>(`/api/market/${listingId}/cancel`, { method: 'POST' }),
  createMarketBuyOrder: (itemTemplateId: number, quantity: number, unitPrice: number, intentType: string, intentText: string) => request<MarketBuyOrderAction>('/api/market/buy-orders', {
    method: 'POST',
    body: JSON.stringify({ itemTemplateId, quantity, unitPrice, intentType, intentText })
  }),
  fulfillMarketBuyOrder: (orderId: string) => request<MarketBuyOrderAction>(`/api/market/buy-orders/${orderId}/fulfill`, { method: 'POST' }),
  cancelMarketBuyOrder: (orderId: string) => request<MarketBuyOrderAction>(`/api/market/buy-orders/${orderId}/cancel`, { method: 'POST' }),
  merchantOverview: () => request<MerchantOverview>('/api/merchant/offers'),
  buyMerchantOffer: (offerId: string, quantity = 1) => request<MerchantTradeAction>('/api/merchant/buy', {
    method: 'POST',
    body: JSON.stringify({ offerId, quantity })
  }),
  sellToMerchant: (itemTemplateId: number, quantity = 1) => request<MerchantTradeAction>('/api/merchant/sell', {
    method: 'POST',
    body: JSON.stringify({ itemTemplateId, quantity })
  }),
  merchantTrades: () => request<MerchantTradeRecord[]>('/api/merchant/trades'),
  recentRewards: () => request<RewardRecord[]>('/api/rewards/recent'),
  achievements: () => request<Achievement[]>('/api/achievements'),
  titles: () => request<Title[]>('/api/titles'),
  equipTitle: (titleCode: string) => request<PlayerProfile>('/api/titles/equip', {
    method: 'POST',
    body: JSON.stringify({ titleCode })
  }),
  spiritRootOptions: () => request<SpiritRootOptions>('/api/spirit-root/options'),
  spiritRootHistory: () => request<SpiritRootHistory[]>('/api/spirit-root/history'),
  changeSpiritRoot: (targetRoot: string) => request<SpiritRootChangeResult>('/api/spirit-root/change', {
    method: 'POST',
    body: JSON.stringify({ targetRoot })
  }),
  sects: () => request<Sect[]>('/api/sects'),
  mySect: () => request<SectOverview>('/api/sects/me'),
  createSect: (name: string, notice: string) => request<SectOverview>('/api/sects', {
    method: 'POST',
    body: JSON.stringify({ name, notice })
  }),
  joinSect: (sectId: string) => request<SectOverview>(`/api/sects/${sectId}/join`, { method: 'POST' }),
  leaveSect: () => request<SectOverview>('/api/sects/leave', { method: 'POST' }),
  upgradeSect: () => request<SectOverview>('/api/sects/upgrade', { method: 'POST' }),
  sectTasks: () => request<SectTask[]>('/api/sects/tasks'),
  sectResourcePoints: () => request<SectResourcePoint[]>('/api/sects/resource-points'),
  socialCards: () => request<SocialCard[]>('/api/social/cards'),
  chatHall: (limit = 50) => request<ChatMessage[]>(`/api/chat/hall?limit=${limit}`),
  sendHallChat: (content: string) => request<ChatMessage>('/api/chat/hall', {
    method: 'POST',
    body: JSON.stringify({ content })
  }),
  chatPrivate: (otherPlayerId: ApiId | number, limit = 50) => request<ChatMessage[]>(`/api/chat/private?otherPlayerId=${String(otherPlayerId)}&limit=${limit}`),
  sendPrivateChat: (receiverPlayerId: ApiId | number, content: string, giftItemTemplateId?: ApiId | number | null, giftQuantity?: number | null) => request<ChatMessage>('/api/chat/private', {
    method: 'POST',
    body: JSON.stringify({
      receiverPlayerId: String(receiverPlayerId),
      content,
      giftItemTemplateId: giftItemTemplateId == null ? null : String(giftItemTemplateId),
      giftQuantity: giftQuantity == null ? null : giftQuantity
    })
  }),
  chatContacts: (query = '') => request<ChatContact[]>(`/api/chat/contacts?query=${encodeURIComponent(query)}`),
  chatHallUsers: () => request<ChatContact[]>('/api/chat/hall/users'),
  chatConversations: (query = '') => request<ChatContact[]>(`/api/chat/conversations?query=${encodeURIComponent(query)}`),
  completeSectTask: (taskCode: string) => request<SectTaskComplete>(`/api/sects/tasks/${taskCode}/complete`, { method: 'POST' }),
  sectShop: () => request<SectShopItem[]>('/api/sects/shop'),
  sectShopItem: (shopItemId: number) => request<SectShopItem>(`/api/sects/shop/${shopItemId}`),
  buySectShopItem: (shopItemId: number) => request<SectShopBuy>(`/api/sects/shop/${shopItemId}/buy`, { method: 'POST' }),
  timelineRecords: () => request<TimelineRecord[]>('/api/records/timeline'),
  battleHistory: () => request<BattleHistory[]>('/api/battle/history'),
  rewardHistory: () => request<RewardRecord[]>('/api/rewards/history'),
  ranking: (type: string) => request<Ranking>(`/api/rankings/${type}`),
  worldToday: () => request<WorldState>('/api/world/today'),
  skyPhenomenonToday: () => request<SkyPhenomenonToday>('/api/world/sky-phenomenon/today'),
  worldChronicle: (limit = 30) => request<WorldChronicle[]>(`/api/world/chronicle?limit=${limit}`),
  currentWorldBoss: () => request<WorldBossCurrent>('/api/world-boss/current', { cache: 'no-store' }),
  startWorldBossBattle: (spawnId: ApiId | number) => request<WorldBossBattleStart>(`/api/world-boss/${String(spawnId)}/battle`, { method: 'POST' }),
  claimWorldBoss: (spawnId: ApiId | number) => request<WorldBossClaim>(`/api/world-boss/${String(spawnId)}/claim`, { method: 'POST' }),
  nodeWorldMap: () => request<NodeWorldMap>('/api/world/node-map', { cache: 'no-store' }),
  nodeDrops: (nodeId: ApiId | number) => request<NodeDropChannel[]>(`/api/world/node-drops?nodeId=${encodeURIComponent(String(nodeId))}`, { cache: 'no-store' }),
  travelWorldNode: (nodeId: ApiId | number) => request<NodeWorldMap>('/api/world/travel', {
    method: 'POST',
    body: JSON.stringify({ nodeId: String(nodeId) })
  }),
  teleportWorldNode: (nodeId: ApiId | number) => request<NodeWorldMap>('/api/world/teleport', {
    method: 'POST',
    body: JSON.stringify({ nodeId: String(nodeId) })
  }),
  actWorldAction: (actionCode: string) => request<NodeWorldMap>('/api/world/action', {
    method: 'POST',
    body: JSON.stringify({ actionCode })
  }),
  actWorldIntent: (intent: 'RESOURCE' | 'CLUE' | 'ENCOUNTER' | 'PREPARE' | string) => request<NodeWorldMap>('/api/world/intent-action', {
    method: 'POST',
    body: JSON.stringify({ intent })
  }),
  startDelve: () => request<NodeWorldMap>('/api/world/delve/start', { method: 'POST' }),
  delveDeeper: (expectedDepth: number) => request<NodeWorldMap>('/api/world/delve/deeper', {
    method: 'POST',
    body: JSON.stringify({ expectedDepth })
  }),
  bankDelve: () => request<NodeWorldMap>('/api/world/delve/bank', { method: 'POST' }),
  chooseDelveEvent: (expectedDepth: number, choiceCode: string) => request<NodeWorldMap>('/api/world/delve/choose', {
    method: 'POST',
    body: JSON.stringify({ expectedDepth, choiceCode })
  }),
  towerStatus: () => request<TowerStatus>('/api/tower/status', { cache: 'no-store' }),
  towerChallenge: () => request<TowerChallenge>('/api/tower/challenge', { method: 'POST' }),
  towerSweep: () => request<TowerStatus>('/api/tower/sweep', { method: 'POST' }),
  towerClaimWeekly: () => request<TowerWeeklyReward>('/api/tower/claim-weekly', { method: 'POST' }),
  towerRanking: () => request<TowerRankingEntry[]>('/api/tower/ranking', { cache: 'no-store' }),
  natalArtifact: () => request<NatalArtifactStatus>('/api/natal-artifact', { cache: 'no-store' }),
  natalAwaken: (artifactCode: string) => request<NatalArtifactStatus>('/api/natal-artifact/awaken', {
    method: 'POST',
    body: JSON.stringify({ artifactCode })
  }),
  natalForge: () => request<NatalForgeResult>('/api/natal-artifact/forge', { method: 'POST' }),
  natalReforge: (artifactCode: string) => request<NatalArtifactStatus>('/api/natal-artifact/reforge', {
    method: 'POST',
    body: JSON.stringify({ artifactCode })
  }),
  raidCreateTeam: (name: string, role: string) => request<RaidTeam>('/api/raid/team/create', { method: 'POST', body: JSON.stringify({ name, role }) }),
  raidJoinTeam: (teamId: string, role: string) => request<RaidTeamMember>('/api/raid/team/join', { method: 'POST', body: JSON.stringify({ teamId, role }) }),
  raidSetPuppet: (borrowedPlayerId: string, role: string) => request<RaidTeamMember>('/api/raid/team/set-puppet', { method: 'POST', body: JSON.stringify({ borrowedPlayerId, role }) }),
  raidLeaveTeam: () => request<void>('/api/raid/team/leave', { method: 'POST' }),
  raidDisbandTeam: () => request<void>('/api/raid/team/disband', { method: 'POST' }),
  raidMembers: () => request<RaidTeamMember[]>('/api/raid/team/members', { cache: 'no-store' }),
  raidStart: (raidCode: string) => request<RaidRun>('/api/raid/start', { method: 'POST', body: JSON.stringify({ raidCode }) }),
  raidCurrent: () => request<RaidRun>('/api/raid/current', { cache: 'no-store' }),
  raidChallengeStage: (stageIndex: number) => request<RaidStageResult>('/api/raid/stage/challenge', { method: 'POST', body: JSON.stringify({ stageIndex }) }),
  raidContributeMechanism: (stageIndex: number) => request<RaidStageResult>('/api/raid/stage/mechanism-contribute', { method: 'POST', body: JSON.stringify({ stageIndex }) }),
  raidLoot: () => request<RaidLootRoll[]>('/api/raid/loot', { cache: 'no-store' }),
  raidRoll: (rollId: string, pass: boolean) => request<RaidLootRoll>('/api/raid/loot/roll', { method: 'POST', body: JSON.stringify({ rollId, pass }) }),
  huntStart: (npcTemplateId: number, borrowedPlayerId?: number) => request<HuntResult>('/api/hunt/start', {
    method: 'POST',
    body: JSON.stringify({ npcTemplateId, borrowedPlayerId })
  }),
  petList: () => request<PetView[]>('/api/pet/list', { cache: 'no-store' }),
  petFeed: (petId: string, exp: number) => request<PetView>('/api/pet/feed', { method: 'POST', body: JSON.stringify({ petId, exp }) }),
  petSetActive: (petId: string) => request<PetView>('/api/pet/set-active', { method: 'POST', body: JSON.stringify({ petId }) }),
  petRename: (petId: string, nickname: string) => request<PetView>('/api/pet/rename', { method: 'POST', body: JSON.stringify({ petId, nickname }) }),
  petRerollSkill: (petId: string) => request<PetView>('/api/pet/reroll-skill', { method: 'POST', body: JSON.stringify({ petId }) }),
  petRelease: (petId: string) => request<void>('/api/pet/release', { method: 'POST', body: JSON.stringify({ petId }) }),
  auctionCurrent: () => request<AuctionLot[]>('/api/auction/current', { cache: 'no-store' }),
  auctionBid: (lotId: string, amount: number) => request<AuctionLot>('/api/auction/bid', { method: 'POST', body: JSON.stringify({ lotId, amount }) }),
  codexOverview: () => request<CodexOverview>('/api/spirit-codex/overview', { cache: 'no-store' }),
  codexUnlocked: (type: string) => request<string[]>(`/api/spirit-codex/${type}`, { cache: 'no-store' }),
  longTasks: () => request<LongTaskList>('/api/long-tasks'),
  startLongTask: (templateCode: string, durationTier?: string) => request<LongTaskAction>('/api/long-tasks/start', {
    method: 'POST',
    body: JSON.stringify({ templateCode, durationTier })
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
  intelRecords: (limit = 8) => request<PlayerIntel[]>(`/api/explore/intel-records?limit=${limit}`),
  eventChains: () => request<EventChain[]>('/api/explore/chains'),
  startEventChain: (chainCode?: string) => request<EventChain>('/api/explore/chains/start', {
    method: 'POST',
    body: JSON.stringify({ chainCode })
  }),
  chooseEventChain: (chainId: ApiId | number, choiceCode: string, expectedStep?: number | null) => request<EventChain>('/api/explore/chains/choose', {
    method: 'POST',
    body: JSON.stringify({ chainId: String(chainId), choiceCode, expectedStep })
  }),
  secretRealm: () => request<SecretRealm | null>('/api/explore/secret-realm'),
  startSecretRealm: (realmCode?: string | null) => request<SecretRealm>('/api/explore/secret-realm/start', {
    method: 'POST',
    body: JSON.stringify({ realmCode })
  }),
  advanceSecretRealm: () => request<SecretRealm>('/api/explore/secret-realm/advance', { method: 'POST' }),
  retreatSecretRealm: () => request<SecretRealm>('/api/explore/secret-realm/retreat', { method: 'POST' }),
  claimSecretRealm: () => request<SecretRealm>('/api/explore/secret-realm/claim', { method: 'POST' }),
  regions: () => request<MapRegion[]>('/api/world/regions'),
  npcs: () => request<NpcTemplate[]>('/api/npc/challenges'),
  refreshNpc: () => request<unknown[]>('/api/admin/npc/refresh', { method: 'POST' }),
  battlePrepare: (npcTemplateId: number, sourceType?: string | null, sourceName?: string | null) => request<BattlePrepare>(`/api/battle/npc/${npcTemplateId}/prepare${sourceType || sourceName ? `?${new URLSearchParams({ ...(sourceType ? { sourceType } : {}), ...(sourceName ? { sourceName } : {}) }).toString()}` : ''}`),
  battleSourcePrepare: (sourceType: string, sourceId: string, sourceName?: string | null) => request<BattlePrepare>(`/api/battle/source/prepare?${new URLSearchParams({ sourceType, sourceId, ...(sourceName ? { sourceName } : {}) }).toString()}`),
  startNpcBattle: (npcTemplateId: number, sourceType?: string | null, sourceId?: string | null, sourceName?: string | null, supplyCodes: string[] = []) => request<BattleRoom>('/api/battle/npc/start', {
    method: 'POST',
    body: JSON.stringify({ npcTemplateId, sourceType, sourceId, sourceName, supplyCodes })
  }),
  startSourceBattle: (sourceType: string, sourceId: string, sourceName?: string | null, supplyCodes: string[] = []) => request<BattleRoom>('/api/battle/source/start', {
    method: 'POST',
    body: JSON.stringify({ sourceType, sourceId, sourceName, supplyCodes })
  }),
  simulateTraining: (npcTemplateId: number) => request<TrainingSimulation>('/api/battle/training/simulate', {
    method: 'POST',
    body: JSON.stringify({ npcTemplateId })
  }),
  battleRoom: (roomId: string) => request<BattleRoom>(`/api/battle/${roomId}`),
  challengePlayer: (targetPlayerId: ApiId | number) => request<PlayerChallengeResult>('/api/battle/player/challenge', {
    method: 'POST',
    body: JSON.stringify({ targetPlayerId: String(targetPlayerId) })
  }),
  respondPlayerChallenge: (challengeId: string, accepted: boolean) => request<PlayerChallengeResult>('/api/battle/player/challenge/respond', {
    method: 'POST',
    body: JSON.stringify({ challengeId, accepted })
  }),
  useSkill: (roomId: string, skillId: number, stance = 'BALANCED') => request<BattleRoom>(`/api/battle/${roomId}/action`, {
    method: 'POST',
    body: JSON.stringify({ skillId, stance })
  })
}
