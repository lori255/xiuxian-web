const fs = require('fs')
const path = require('path')

const sourcePath = path.join(__dirname, 'useAsyncAction.ts')
const source = fs.readFileSync(sourcePath, 'utf8')

if (!source.includes('latestRunId')) {
  throw new Error('useAsyncAction must track the latest run so older requests cannot overwrite loading/error state.')
}

if (!source.includes('runId === latestRunId')) {
  throw new Error('useAsyncAction must only update loading/error for the latest run.')
}
