import type { GameResultCard } from '../services/api'
import { formatSystemLabel } from './format'

export type ResultNextAction = {
  actionType?: string
  label?: string
  routeTarget: string
  confirmRequired?: boolean
}

type ResultActionOrigin = 'routeTarget' | 'nextAction' | 'nextRoute' | 'fallback'

type ResultActionCandidate = {
  action: ResultNextAction
  index: number
  origin: ResultActionOrigin
}

export type WorldRouteIntent = 'RESOURCE' | 'CLUE' | 'ENCOUNTER' | 'PREPARE' | 'SECRET_REALM'

export const worldIntentRoute = (intent: WorldRouteIntent) => `/world?intent=${encodeURIComponent(intent)}`

export const worldCenteredRoute = (route: string) => {
  const base = resultRouteBase(route)
  if (base === '/explore') {
    return route.includes('chainCode=') ? route : worldIntentRoute('CLUE')
  }
  if (base === '/secret-realm') {
    return worldIntentRoute('SECRET_REALM')
  }
  if (base === '/battle') {
    return route.includes('room=') || route.includes('sourceType=') ? route : worldIntentRoute('ENCOUNTER')
  }
  return route
}

const worldIntentFromRoute = (route: string): WorldRouteIntent | null => {
  if (!route.startsWith('/world') || !route.includes('?')) return null
  const query = route.split('?')[1] || ''
  const intent = new URLSearchParams(query).get('intent')?.toUpperCase()
  if (intent === 'RESOURCE' || intent === 'CLUE' || intent === 'ENCOUNTER' || intent === 'PREPARE' || intent === 'SECRET_REALM') {
    return intent
  }
  return null
}

const resultOriginPriority: Record<ResultActionOrigin, number> = {
  routeTarget: -18,
  nextAction: -12,
  nextRoute: -6,
  fallback: 22
}

const routeSystemHints: Record<string, string[]> = {
  '/inventory': ['背包', '战利品', '材料', '装备', '道具'],
  '/market': ['坊市', '交易', '价格', '求购', '买卖'],
  '/professions': ['炼丹', '炼器', '制符', '副业', '炼制'],
  '/character': ['状态', '伤势', '构筑', '属性', '恢复'],
  '/skills': ['功法', '神通', '技能'],
  '/sect': ['宗门', '贡献', '援助'],
  '/social': ['传闻', '情报', '消息', '人脉'],
  '/world': ['世界', '地标', '地图', '区域'],
  '/explore': ['探索', '事件', '线索'],
  '/battle': ['斗法', '敌踪', '战斗'],
  '/secret-realm': ['秘境'],
  '/records': ['记录', '战报', '复盘', '纪事'],
  '/achievements': ['名望', '成就'],
  '/facilities': ['洞府', '设施'],
  '/long-tasks': ['派遣', '委托']
}

const actionTypeRouteHints: Record<string, string> = {
  INVENTORY: '/inventory',
  BAG: '/inventory',
  LOOT: '/inventory',
  MARKET: '/market',
  TRADE: '/market',
  BUY_ORDER: '/market',
  PROFESSION: '/professions',
  CRAFT: '/professions',
  ALCHEMY: '/professions',
  FORGE: '/professions',
  CHARACTER: '/character',
  BUILD: '/character',
  RECOVER: '/character',
  SKILL: '/skills',
  SKILLS: '/skills',
  SECT: '/sect',
  SECT_HELP: '/sect',
  SOCIAL: '/social',
  INTEL: '/social',
  WORLD: '/world',
  EXPLORE: worldIntentRoute('CLUE'),
  BATTLE: worldIntentRoute('ENCOUNTER'),
  SECRET_REALM: worldIntentRoute('SECRET_REALM'),
  RECORD: '/records',
  RECORDS: '/records',
  ACHIEVEMENT: '/achievements',
  FACILITY: '/facilities',
  LONG_TASK: '/long-tasks'
}

export const resultRoutePriority: Record<string, number> = {
  '/inventory': 10,
  '/market': 20,
  '/professions': 30,
  '/character': 35,
  '/skills': 36,
  '/sect': 38,
  '/social': 39,
  '/world': 40,
  '/explore': 45,
  '/battle': 50,
  '/secret-realm': 55,
  '/records': 70,
  '/achievements': 72,
  '/chronicle': 74,
  '/rankings': 76,
  '/': 80,
  '/facilities': 85,
  '/long-tasks': 86
}

export const resultRouteBase = (route: string) => route.split('?')[0] || route

export const resultRouteLabel = (route: string) => {
  const intent = worldIntentFromRoute(route)
  if (intent === 'RESOURCE') return '回世界采集'
  if (intent === 'CLUE') return '回世界找线索'
  if (intent === 'ENCOUNTER') return '回世界处理敌踪'
  if (intent === 'PREPARE') return '回世界整备'
  if (intent === 'SECRET_REALM') return '回世界入核心'
  const base = resultRouteBase(route)
  if (base.startsWith('/battle')) return '去斗法'
  const labels: Record<string, string> = {
    '/world': '回世界',
    '/explore': '处理事件',
    '/secret-realm': '进秘境',
    '/character': '构筑总检',
    '/skills': '调整功法',
    '/inventory': '整理背包',
    '/market': '坊市变现',
    '/professions': '炼制补给',
    '/sect': '回宗门',
    '/social': '问消息',
    '/achievements': '看名望',
    '/chronicle': '看纪事',
    '/rankings': '看榜单',
    '/records': '看复盘',
    '/facilities': '回洞府',
    '/long-tasks': '收派遣',
    '/': '回洞府'
  }
  return labels[base] || '前往'
}

export const resultRouteShortLabel = (route: string) => {
  const intent = worldIntentFromRoute(route)
  if (intent === 'RESOURCE') return '资源'
  if (intent === 'CLUE') return '线索'
  if (intent === 'ENCOUNTER') return '敌踪'
  if (intent === 'PREPARE') return '整备'
  if (intent === 'SECRET_REALM') return '核心'
  const base = resultRouteBase(route)
  if (base.startsWith('/battle')) return '斗法'
  const labels: Record<string, string> = {
    '/world': '世界',
    '/explore': '探索',
    '/secret-realm': '秘境',
    '/character': '构筑',
    '/skills': '功法',
    '/inventory': '背包',
    '/market': '坊市',
    '/professions': '副业',
    '/sect': '宗门',
    '/social': '消息',
    '/achievements': '名望',
    '/chronicle': '纪事',
    '/rankings': '榜单',
    '/records': '复盘',
    '/facilities': '设施',
    '/long-tasks': '派遣',
    '/': '洞府'
  }
  return labels[base] || '前往'
}

export const resultRouteLoopTitle = (route: string, fallback = '执行当前目标') => {
  const intent = worldIntentFromRoute(route)
  if (intent === 'RESOURCE') return '世界采集资源'
  if (intent === 'CLUE') return '世界寻找线索'
  if (intent === 'ENCOUNTER') return '世界处理敌踪'
  if (intent === 'PREPARE') return '世界整备交互'
  if (intent === 'SECRET_REALM') return '世界深入核心'
  const base = resultRouteBase(route)
  if (base.startsWith('/battle')) return '斗法处理敌踪'
  if (base.startsWith('/secret-realm')) return '秘境深入'
  if (base.startsWith('/explore')) return '处理地标事件'
  const labels: Record<string, string> = {
    '/world': '世界定点',
    '/sect': '宗门接线',
    '/market': '坊市流转',
    '/inventory': '整理收获',
    '/professions': '炼制补给',
    '/character': '构筑总检',
    '/skills': '功法调整',
    '/records': '复盘结果',
    '/': '洞府内务'
  }
  return labels[base] || fallback
}

export const resultActionKey = (action: ResultNextAction) => `${action.actionType || ''}:${action.routeTarget}:${action.label || ''}`

export const defaultResultFallbackRoutes = ['/inventory', '/market', '/professions', '/character', '/world', '/records']

export const normalizeResultRoute = (route: string): ResultNextAction => ({
  actionType: resultRouteBase(worldCenteredRoute(route)),
  label: resultRouteLabel(worldCenteredRoute(route)),
  routeTarget: worldCenteredRoute(route),
  confirmRequired: false
})

const hasRoute = (card: GameResultCard | null | undefined, route: string) => {
  const base = resultRouteBase(worldCenteredRoute(route))
  if (card?.routeTarget && resultRouteBase(worldCenteredRoute(card.routeTarget)) === base) return true
  if ((card?.nextActions || []).some((action) => resultRouteBase(worldCenteredRoute(action.routeTarget)) === base)) return true
  return (card?.nextRoutes || []).some((nextRoute) => resultRouteBase(worldCenteredRoute(nextRoute)) === base)
}

const resultType = (card: GameResultCard | null | undefined) => (card?.resultType || '').toUpperCase()
const resultSeverity = (card: GameResultCard | null | undefined) => (card?.severity || '').toUpperCase()

export const resultRoutePriorityFor = (
  card: GameResultCard | null | undefined,
  action: ResultNextAction,
  origin: ResultActionOrigin = 'nextAction'
) => {
  const routeTarget = worldCenteredRoute(action.routeTarget)
  const base = resultRouteBase(routeTarget)
  const type = resultType(card)
  const severity = resultSeverity(card)
  const rawLinkedSystems = card?.linkedSystems || []
  const linkedSystems = [...rawLinkedSystems, ...rawLinkedSystems.map(formatSystemLabel)].join(' ')
  let priority = (resultRoutePriority[base] ?? 100) + resultOriginPriority[origin]

  if (origin === 'fallback' && !hasRoute(card, base)) {
    priority += 35
  }

  const actionRouteHint = action.actionType ? actionTypeRouteHints[action.actionType.toUpperCase()] : undefined
  if (actionRouteHint && resultRouteBase(actionRouteHint) === base) {
    priority -= 10
  }

  if (routeSystemHints[base]?.some((hint) => linkedSystems.includes(hint))) {
    priority -= 12
  }

  if (type === 'ENCOUNTER') {
    if (base.startsWith('/battle')) priority -= 65
    if (base === '/world') priority -= 10
    if (base === '/inventory') priority += 24
  }

  if (type === 'SECRET_REALM') {
    if (base === '/secret-realm') priority -= 70
    if (base === '/explore') priority -= 12
    if (base === '/inventory' && !hasRoute(card, '/inventory')) priority += 18
  }

  if (type === 'SECT_PROGRESS') {
    if (base === '/sect') priority -= 45
    if (base === '/social') priority -= 30
    if (base === '/inventory' && !hasRoute(card, '/inventory')) priority += 18
  }

  if (type === 'MARKET_SIGNAL') {
    if (base === '/market') priority -= 45
    if (base === '/social') priority -= 12
  }

  if (type === 'CLUE') {
    if (base === '/explore') priority -= 28
    if (base === '/world') priority -= 18
    if (base === '/inventory' && !hasRoute(card, '/inventory')) priority += 18
  }

  const rewardLike = ['RESOURCE', 'REWARD', 'ITEM_USE', 'BATTLE'].includes(type) || linkedSystems.includes('背包') || linkedSystems.includes('战利品')
  if (rewardLike) {
    if (base === '/inventory') priority -= 16
    if (base === '/market') priority -= 8
    if (base === '/professions') priority -= 6
  }

  const riskLike = severity === 'RISK' || ['WOUND', 'DEFEAT', 'RETREAT'].includes(type) || card?.title.includes('失利') || card?.title.includes('受阻')
  if (riskLike) {
    if (base === '/character') priority -= 28
    if (base === '/inventory') priority -= 20
    if (base === '/professions') priority -= 18
    if (base === '/facilities') priority -= 16
    if (base === '/sect') priority -= 10
    if (base === '/world') priority += 10
    if (base.startsWith('/battle')) priority += 26
    if (base === '/explore' || base === '/secret-realm') priority += 18
  }

  return priority
}

export const resultNextActions = (
  card: GameResultCard | null | undefined,
  actions: ResultNextAction[] | undefined,
  fallbackRoutes: string[] = [],
  max = 4
) => {
  const source: ResultActionCandidate[] = [
    ...(card?.routeTarget ? [{ action: normalizeResultRoute(card.routeTarget), origin: 'routeTarget' as const }] : []),
    ...((actions?.length ? actions : card?.nextActions || []).map((action) => ({ action: { ...action, routeTarget: worldCenteredRoute(action.routeTarget), label: action.label || resultRouteLabel(worldCenteredRoute(action.routeTarget)) }, origin: 'nextAction' as const }))),
    ...((card?.nextRoutes || []).map((route) => ({ action: normalizeResultRoute(route), origin: 'nextRoute' as const }))),
    ...(fallbackRoutes.map((route) => ({ action: normalizeResultRoute(route), origin: 'fallback' as const })))
  ].map((candidate, index) => ({ ...candidate, index }))
  const seen = new Set<string>()
  return source
    .filter((candidate) => candidate.action.routeTarget)
    .filter((candidate) => {
      const base = resultRouteBase(candidate.action.routeTarget)
      const key = candidate.action.routeTarget.startsWith('/world?intent=') ? candidate.action.routeTarget : base
      if (seen.has(key)) return false
      seen.add(key)
      return true
    })
    .sort((left, right) => {
      const leftPriority = resultRoutePriorityFor(card, left.action, left.origin)
      const rightPriority = resultRoutePriorityFor(card, right.action, right.origin)
      if (leftPriority !== rightPriority) return leftPriority - rightPriority
      if (left.action.confirmRequired !== right.action.confirmRequired) return left.action.confirmRequired ? 1 : -1
      return left.index - right.index
    })
    .map(({ action }) => ({
      ...action,
      label: action.label || resultRouteLabel(action.routeTarget),
      confirmRequired: Boolean(action.confirmRequired)
    }))
    .slice(0, max)
}

export const resultActionRoute = (card: GameResultCard | null | undefined, fallback = '/inventory') => {
  const action = resultNextActions(card, undefined, [fallback], 1)[0]
  return action?.routeTarget || fallback
}

export const resultActionLabel = (card: GameResultCard | null | undefined, fallbackRoutes: string[] = []) => {
  const action = resultNextActions(card, undefined, fallbackRoutes, 1)[0]
  return action?.label || '回主循环'
}
