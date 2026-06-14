const fs = require('fs')
const path = require('path')

const viewSource = fs.readFileSync(path.join(__dirname, 'ChronicleView.vue'), 'utf8')
const apiSource = fs.readFileSync(path.join(__dirname, '../services/api.ts'), 'utf8')

if (/refreshWorldToday/.test(viewSource) || /刷新天象/.test(viewSource) || /refresh-today/.test(viewSource)) {
  throw new Error('ChronicleView must not expose manual sky refresh controls.')
}

if (/refreshWorldToday/.test(apiSource) || /\/api\/world\/refresh-today/.test(apiSource)) {
  throw new Error('frontend api must not expose manual world sky refresh.')
}
