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
  'raidPuppetCandidates',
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
  '选择傀儡队友',
  '可借用队友',
  '开启周本',
  '阶段推进',
  '破解机关',
  '战利品'
]) {
  if (!viewSource.includes(viewTerm)) {
    throw new Error(`RaidView must expose core weekly raid workflow: ${viewTerm}`)
  }
}

if (viewSource.includes('v-model="puppetPlayerId"')) {
  throw new Error('RaidView must not require players to type puppet player IDs manually.')
}

if (!viewSource.includes('showPuppetPicker')) {
  throw new Error('RaidView must use a puppet picker modal instead of an inline ID input.')
}

if (viewSource.includes('创建队伍 / 加入队伍')) {
  throw new Error('RaidView must keep create-team and join-team workflows visually separate.')
}

if (!viewSource.includes('创建固定队') || !viewSource.includes('加入队伍')) {
  throw new Error('RaidView must expose create-team form and join-team link entry.')
}

if (!viewSource.includes('showJoinTeamModal')) {
  throw new Error('RaidView must open join-team as a secondary modal page.')
}

if (!viewSource.includes('class="link-action"') || !viewSource.includes('增加傀儡')) {
  throw new Error('RaidView must expose join-team and puppet replacement as text link actions.')
}

if (viewSource.includes('raid-card--join')) {
  throw new Error('RaidView must not render join-team as a main page card.')
}

if (!viewSource.includes('openPuppetFlow')) {
  throw new Error('RaidView must open puppet replacement as a separate flow from the member card.')
}

if (viewSource.includes('class="puppet-select"')) {
  throw new Error('RaidView must not keep the puppet candidate selector inline in the member card.')
}
