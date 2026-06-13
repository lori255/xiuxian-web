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
