import type { RealtimeEvent } from '../services/battleSocket'
import type { ChatMessage, PlayerChallengeInvite } from '../services/api'

export const xiuxianEvents = {
  authExpired: 'xiuxian:auth-expired',
  apiError: 'xiuxian:api-error',
  playerUpdated: 'xiuxian:player-updated',
  inventoryUpdated: 'xiuxian:inventory-updated',
  longTaskChanged: 'xiuxian:long-task-changed',
  goalsUpdated: 'xiuxian:goals-updated',
  achievementsUpdated: 'xiuxian:achievements-updated',
  sectUpdated: 'xiuxian:sect-updated',
  exploreUpdated: 'xiuxian:explore-updated',
  facilityUpdated: 'xiuxian:facility-updated',
  marketUpdated: 'xiuxian:market-updated',
  rankingUpdated: 'xiuxian:ranking-updated',
  worldBossUpdated: 'xiuxian:world-boss-updated',
  chatPrivateUpdated: 'xiuxian:chat-private-updated',
  chatPresenceUpdated: 'xiuxian:chat-presence-updated',
  battleChallengeInvite: 'xiuxian:battle-challenge-invite',
  battleChallengeUpdated: 'xiuxian:battle-challenge-updated',
  playerChallengeRequested: 'xiuxian:player-challenge-requested',
  playerInspectRequested: 'xiuxian:player-inspect-requested',
  playerGiftRequested: 'xiuxian:player-gift-requested',
  chatGiftSent: 'xiuxian:chat-gift-sent'
} as const

export type XiuxianEventName = typeof xiuxianEvents[keyof typeof xiuxianEvents]

export type XiuxianEventPayloads = {
  [xiuxianEvents.authExpired]: { message?: string }
  [xiuxianEvents.apiError]: { message?: string }
  [xiuxianEvents.playerUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.inventoryUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.longTaskChanged]: RealtimeEvent | undefined
  [xiuxianEvents.goalsUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.achievementsUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.sectUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.exploreUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.facilityUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.marketUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.rankingUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.worldBossUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.chatPrivateUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.chatPresenceUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.battleChallengeInvite]: PlayerChallengeInvite
  [xiuxianEvents.battleChallengeUpdated]: RealtimeEvent | undefined
  [xiuxianEvents.playerChallengeRequested]: { playerId: string; nickname: string }
  [xiuxianEvents.playerInspectRequested]: { playerId: string; nickname: string }
  [xiuxianEvents.playerGiftRequested]: { playerId: string; nickname: string }
  [xiuxianEvents.chatGiftSent]: ChatMessage
}

export type XiuxianCustomEvent<K extends XiuxianEventName> = CustomEvent<XiuxianEventPayloads[K]>

export const emitXiuxianEvent = <K extends XiuxianEventName>(
  name: K,
  detail?: XiuxianEventPayloads[K]
) => {
  window.dispatchEvent(new CustomEvent(name, { detail }))
}

export const addXiuxianEventListener = <K extends XiuxianEventName>(
  name: K,
  handler: (event: XiuxianCustomEvent<K>) => void
) => {
  window.addEventListener(name, handler as EventListener)
}

export const removeXiuxianEventListener = <K extends XiuxianEventName>(
  name: K,
  handler: (event: XiuxianCustomEvent<K>) => void
) => {
  window.removeEventListener(name, handler as EventListener)
}
