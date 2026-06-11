const fs = require('fs')
const path = require('path')

const viewPath = path.join(__dirname, 'ItemCodexView.vue')
const source = fs.readFileSync(viewPath, 'utf8')

if (source.includes('api.itemCatalog(')) {
  throw new Error('ItemCodexView must use api.codexItems(), not legacy api.itemCatalog().')
}

if (!source.includes('api.codexItems(')) {
  throw new Error('ItemCodexView must call api.codexItems().')
}
