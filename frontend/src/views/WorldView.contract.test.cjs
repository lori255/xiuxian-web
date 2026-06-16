const fs = require('fs')
const path = require('path')

const viewPath = path.join(__dirname, 'WorldView.vue')
const baseCssPath = path.join(__dirname, '../styles/base.css')

const viewSource = fs.readFileSync(viewPath, 'utf8')
const baseCss = fs.readFileSync(baseCssPath, 'utf8')

const detailSummaryRule = baseCss.match(/\.node-detail-panel--summary\s*\{[^}]*\}/)
if (!detailSummaryRule) {
  throw new Error('base.css must define .node-detail-panel--summary for the /world summary column.')
}

if (/align-self:\s*start/.test(detailSummaryRule[0])) {
  throw new Error('/world summary column must not align to content height; it needs to stretch so overflow-y scrolling can reveal delve event choices.')
}

if (!/align-self:\s*stretch/.test(detailSummaryRule[0])) {
  throw new Error('/world summary column should explicitly stretch within the page grid.')
}

const eventChoiceRule = viewSource.match(/\.delve-event__choice\s*\{[^}]*\}/)
if (!eventChoiceRule) {
  throw new Error('WorldView must define .delve-event__choice styling for pending delve event choices.')
}

if (!/white-space:\s*normal/.test(eventChoiceRule[0])) {
  throw new Error('Delve event choice buttons must allow wrapping instead of inheriting .btn nowrap behavior.')
}

if (!/activeDrawer\s*=\s*ref<[^>]*'drops'/.test(viewSource)) {
  throw new Error('WorldView should open map node drops through a secondary drawer state instead of inline rendering.')
}

if (!/openNodeDrops/.test(viewSource) || !/api\.nodeDrops/.test(viewSource)) {
  throw new Error('WorldView should load selected node drops on demand when the secondary menu is opened.')
}

if (!/SideDrawer[\s\S]*activeDrawer === 'drops'/.test(viewSource)) {
  throw new Error('WorldView should render node drops in a SideDrawer secondary menu.')
}

if (/if\s*\(\s*!result\.resultCard\s*&&\s*result\.messages\.length\s*\)\s*\{\s*notice\.value\s*=\s*result\.messages\[0\]/.test(viewSource)) {
  throw new Error('WorldView must surface world action messages even when the backend also returns a resultCard.')
}

// 地图节点必须暴露由真实内容派生的「看点」标签（尤其「功法玉简」），否则玩家无从知道去哪个节点搜功法。
if (!/node\.highlights/.test(viewSource)) {
  throw new Error('WorldView must render node.highlights so players can see which node yields skill manuals (功法玉简) etc.')
}

if (!/node-highlight--manual/.test(viewSource)) {
  throw new Error("WorldView must visually emphasize the 功法玉简 highlight (node-highlight--manual) so the skill-manual node is obvious on the map.")
}

const skyRule = baseCss.match(/\.world-compact-header__sky\s*\{[^}]*\}/)
if (!skyRule) {
  throw new Error('base.css must style .world-compact-header__sky.')
}

if (/border-radius:/.test(skyRule[0]) || /border:\s*1px\s+solid/.test(skyRule[0])) {
  throw new Error('world-compact-header__sky should blend into the compact header instead of rendering as a rounded mini-card.')
}

if (!/border-left:\s*2px\s+solid/.test(skyRule[0]) || !/background:\s*transparent/.test(skyRule[0])) {
  throw new Error('world-compact-header__sky should use a lightweight status accent inside the header.')
}
