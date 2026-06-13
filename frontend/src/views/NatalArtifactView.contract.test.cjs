const fs = require('fs')
const path = require('path')

const viewPath = path.join(__dirname, 'NatalArtifactView.vue')
const apiPath = path.join(__dirname, '..', 'services', 'api.ts')
const viewSource = fs.readFileSync(viewPath, 'utf8')
const apiSource = fs.readFileSync(apiPath, 'utf8')

for (const removedTerm of [
  '修行路线',
  'pathLevelAllows',
  'pathLevel',
  'unlockPathLevel'
]) {
  if (viewSource.includes(removedTerm)) {
    throw new Error(`NatalArtifactView must not depend on removed cultivation path term: ${removedTerm}`)
  }
}

if (!apiSource.includes('availableArtifacts: NatalArtifactOption[]')) {
  throw new Error('NatalArtifactStatus must expose availableArtifacts for awaken/reforge selection.')
}

if (!apiSource.includes('stageCapAllows: boolean')) {
  throw new Error('NatalStageCost must use stageCapAllows instead of pathLevelAllows.')
}

if (!apiSource.includes('natalAwaken: (artifactCode: string)')) {
  throw new Error('natalAwaken must require an artifactCode argument.')
}

if (!apiSource.includes('natalReforge: (artifactCode: string)')) {
  throw new Error('natalReforge must require an artifactCode argument.')
}

for (const requiredUxTerm of [
  'next-step-card',
  '材料缺口',
  '需要 1 枚',
  '来源：组队周本',
  '法宝胚只在认主时消耗'
]) {
  if (!viewSource.includes(requiredUxTerm)) {
    throw new Error(`NatalArtifactView must explain natal artifact requirements and next steps: ${requiredUxTerm}`)
  }
}

for (const removedApi of ['CultivationPath', '/api/paths', 'selectCultivationPath']) {
  if (apiSource.includes(removedApi)) {
    throw new Error(`api.ts must not expose removed cultivation path API: ${removedApi}`)
  }
}
