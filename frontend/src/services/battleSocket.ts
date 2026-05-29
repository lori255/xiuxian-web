import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import type { BattleRoom } from './api'

export function subscribeBattle(roomId: string, onMessage: (room: BattleRoom) => void) {
  const client = new Client({
    webSocketFactory: () => new SockJS('/ws'),
    reconnectDelay: 3000,
    onConnect: () => {
      client.subscribe(`/topic/battle/${roomId}`, (message: IMessage) => {
        onMessage(JSON.parse(message.body) as BattleRoom)
      })
    }
  })
  client.activate()
  return () => client.deactivate()
}
