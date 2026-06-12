const fs = require('fs')
const path = require('path')

const sourcePath = path.join(__dirname, 'http.ts')
const source = fs.readFileSync(sourcePath, 'utf8')

const authExpiredBranch = source.indexOf('const authExpired')
const silentBranch = source.indexOf('!silent')

if (authExpiredBranch === -1) {
  throw new Error('http request must compute authExpired before deciding whether an error is silent.')
}

if (silentBranch === -1) {
  throw new Error('http request must keep an explicit silent error branch.')
}

if (authExpiredBranch > silentBranch) {
  throw new Error('Silent requests must still clear auth and emit authExpired before throwing.')
}
