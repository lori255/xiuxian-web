import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { authStore, type BattleRoom } from './api'

export function subscribeBattle(roomId: string, onMessage: (room: BattleRoom) => void) {
  const token = authStore.token ?? ''
  const client = new Client({
    webSocketFactory: () => new SockJS(`/ws?access_token=${encodeURIComponent(token)}`),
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
