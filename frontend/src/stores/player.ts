import { readonly, ref } from 'vue'
import { api, type PlayerProfile } from '../services/api'

const player = ref<PlayerProfile | null>(null)
const loading = ref(false)
let inflight: Promise<PlayerProfile> | null = null

const setPlayer = (nextPlayer: PlayerProfile | null) => {
  player.value = nextPlayer
}

const clearPlayer = () => {
  player.value = null
}

const refreshPlayer = async (force = false): Promise<PlayerProfile> => {
  if (!force && player.value) {
    return player.value
  }
  if (inflight) {
    return inflight
  }
  loading.value = true
  inflight = api.me()
    .then((profile) => {
      player.value = profile
      return profile
    })
    .catch((error) => {
      player.value = null
      throw error
    })
    .finally(() => {
      loading.value = false
      inflight = null
    })
  return inflight
}

export const usePlayerStore = () => ({
  player,
  readonlyPlayer: readonly(player),
  loading: readonly(loading),
  setPlayer,
  clearPlayer,
  refreshPlayer
})
