const fs = require('fs')
const path = require('path')

const sourcePath = path.join(__dirname, 'ChatView.vue')
const source = fs.readFileSync(sourcePath, 'utf8')

if (source.includes(`@click="activeMode === 'HALL' ? loadHall() : loadPrivate()"`)) {
  throw new Error('ChatView refresh button must use a guarded refresh method that sets loading and error.')
}

if (!source.includes('const refreshActiveMessages = async () =>')) {
  throw new Error('ChatView must provide a guarded refreshActiveMessages method.')
}

if (!source.includes('@click="refreshActiveMessages"')) {
  throw new Error('ChatView refresh button must call refreshActiveMessages.')
}
