import { request } from './http'

export const gmApi = {
  async listPlayers(page: number, size: number, keyword?: string) {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (keyword) params.set('keyword', keyword)
    return request(`/api/gm/players?${params}`)
  },

  async getPlayerDetail(playerId: number) {
    return request(`/api/gm/players/${playerId}`)
  },

  async grantReward(playerId: number, data: any) {
    return request(`/api/gm/players/${playerId}/grant-reward`, {
      method: 'POST',
      body: JSON.stringify(data)
    })
  },

  async banPlayer(playerId: number, data: any) {
    return request(`/api/gm/players/${playerId}/ban`, {
      method: 'POST',
      body: JSON.stringify(data)
    })
  },

  async unbanPlayer(playerId: number) {
    return request(`/api/gm/players/${playerId}/unban`, { method: 'POST' })
  },

  async updatePlayerProfile(playerId: number, data: any) {
    return request(`/api/gm/players/${playerId}`, {
      method: 'PATCH',
      body: JSON.stringify(data)
    })
  },

  async deductResource(playerId: number, data: any) {
    return request(`/api/gm/players/${playerId}/deduct`, {
      method: 'POST',
      body: JSON.stringify(data)
    })
  },

  async clearCultivation(playerId: number) {
    return request(`/api/gm/players/${playerId}/clear-cultivation`, { method: 'POST' })
  }
}
