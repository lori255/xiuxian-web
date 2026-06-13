const fs = require('fs')
const path = require('path')

const viewPath = path.join(__dirname, 'GuideDetailView.vue')
const source = fs.readFileSync(viewPath, 'utf8')

const requiredSnippets = [
  '掉落规则速查',
  '普通探幽不会掉功法玉简',
  '搜索才会进入功法玉简池',
  '秘境步骤和首通奖励是固定发放',
  '核心守关战胜利后按守关敌人的独立掉落结算',
  '普通层物品总概率约 57.27%'
]

for (const snippet of requiredSnippets) {
  if (!source.includes(snippet)) {
    throw new Error(`GuideDetailView must explain player-facing drop rules: missing "${snippet}".`)
  }
}

if (!source.includes("id: 'drop-rules'")) {
  throw new Error('GuideDetailView must expose drop rules as an indexed guide section.')
}
