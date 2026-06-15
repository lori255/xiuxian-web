const fs = require('fs')
const path = require('path')

const root = path.resolve(__dirname, '..')
const viewPath = path.join(__dirname, 'RaidView.vue')
const routerPath = path.join(root, 'router', 'index.ts')
const layoutPath = path.join(root, 'layouts', 'MainLayout.vue')
const apiPath = path.join(root, 'services', 'api.ts')

const routerSource = fs.readFileSync(routerPath, 'utf8')
const layoutSource = fs.readFileSync(layoutPath, 'utf8')
const apiSource = fs.readFileSync(apiPath, 'utf8')

if (!fs.existsSync(viewPath)) {
  throw new Error('RaidView.vue must exist so players can access weekly raid UI.')
}

const viewSource = fs.readFileSync(viewPath, 'utf8')

for (const required of [
  "const RaidView = () => import('../views/RaidView.vue')",
  "path: '/raid'",
  "name: 'raid'",
  "component: RaidView"
]) {
  if (!routerSource.includes(required)) {
    throw new Error(`Router must expose weekly raid route: ${required}`)
  }
}

if (!layoutSource.includes("{ label: '周本', to: '/raid' }")) {
  throw new Error('World submenu must include a 周本 link to /raid.')
}

if (!layoutSource.includes("'/raid'")) {
  throw new Error('World nav active paths must include /raid.')
}

for (const apiMethod of [
  'raidCreateTeam',
  'raidMembers',
  'raidStart',
  'raidChallengeStage',
  'raidContributeMechanism',
  'raidLoot',
  'raidRoll'
]) {
  if (!apiSource.includes(apiMethod)) {
    throw new Error(`Raid API method missing from frontend service: ${apiMethod}`)
  }
}

for (const viewTerm of [
  '组队周本',
  '荒古兽王窟',
  '创建队伍',
  '傀儡补位',
  '开启周本',
  '阶段推进',
  '破解机关',
  '战利品'
]) {
  if (!viewSource.includes(viewTerm)) {
    throw new Error(`RaidView must expose core weekly raid workflow: ${viewTerm}`)
  }
}
