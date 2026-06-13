const fs = require('fs')
const path = require('path')

const viewPath = path.join(__dirname, 'BattleView.vue')
const source = fs.readFileSync(viewPath, 'utf8')

if (!source.includes('const battlePlayer = computed')) {
  throw new Error('BattleView must derive battlePlayer from room.units or the legacy room.player field.')
}

if (!source.includes('const battleNpc = computed')) {
  throw new Error('BattleView must derive battleNpc from room.units or the legacy room.npc field.')
}

for (const legacyAccess of ['room.value.npc.name', 'room.value?.npc.name', 'room.value?.player.name', 'room.player.name', 'room.npc.name']) {
  if (source.includes(legacyAccess)) {
    throw new Error(`BattleView must not directly access ${legacyAccess}; use battlePlayer/battleNpc instead.`)
  }
}
