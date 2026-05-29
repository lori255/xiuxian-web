import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { authStore, type BattleRoom, type MarketListing } from './api'

const createSocket = (token: string) => new SockJS(`/ws?access_token=${encodeURIComponent(token)}`, undefined, {
  transports: ['websocket']
})

export function subscribeBattle(roomId: string, onMessage: (room: BattleRoom) => void) {
  const token = authStore.token ?? ''
  const client = new Client({
    webSocketFactory: () => createSocket(token),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 3000,
    onConnect: () => {
      client.subscribe(`/user/queue/battle/${roomId}`, (message: IMessage) => {
        onMessage(JSON.parse(message.body) as BattleRoom)
      })
    }
  })
  client.activate()
  return () => client.deactivate()
}

export interface MarketEvent {
  type: 'LISTED' | 'SOLD' | 'CANCELED' | string
  listing: MarketListing
}

export interface RealtimeEvent {
  type: string
  scope: 'PLAYER' | 'PUBLIC' | string
  resource: string
  message: string
}

export function subscribeMarket(onMessage: (event: MarketEvent) => void) {
  const token = authStore.token ?? ''
  const client = new Client({
    webSocketFactory: () => createSocket(token),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 3000,
    onConnect: () => {
      client.subscribe('/topic/market', (message: IMessage) => {
        onMessage(JSON.parse(message.body) as MarketEvent)
      })
    }
  })
  client.activate()
  return () => client.deactivate()
}

export function subscribeRealtime(onMessage: (event: RealtimeEvent) => void) {
  const token = authStore.token ?? ''
  const client = new Client({
    webSocketFactory: () => createSocket(token),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 3000,
    onConnect: () => {
      client.subscribe('/user/queue/events', (message: IMessage) => {
        onMessage(JSON.parse(message.body) as RealtimeEvent)
      })
      client.subscribe('/topic/events', (message: IMessage) => {
        onMessage(JSON.parse(message.body) as RealtimeEvent)
      })
    }
  })
  client.activate()
  return () => client.deactivate()
}
