const fs = require('fs')
const path = require('path')

const sourcePath = path.join(__dirname, 'RankingsView.vue')
const source = fs.readFileSync(sourcePath, 'utf8')

if (source.includes('ranking.value = await api.ranking(type)')) {
  throw new Error('RankingsView must not assign ranking inside the async task; stale requests can overwrite the active ranking.')
}

if (!source.includes('const result = await run(type)') || !source.includes('activeType.value === type')) {
  throw new Error('RankingsView must apply async ranking results only when they still match the active type.')
}

if (!source.includes("{ key: 'explore', label: '探幽榜' }")) {
  throw new Error('The explore ranking label must match backend meaning: 探幽榜.')
}
