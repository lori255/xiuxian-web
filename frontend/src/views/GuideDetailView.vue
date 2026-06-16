<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import {
  ArrowLeft,
  BookOpen,
  Boxes,
  ChartNoAxesColumnIncreasing,
  Compass,
  Gem,
  HeartPulse,
  MapPinned,
  ScrollText,
  ShieldCheck,
  Sparkles
} from '@lucide/vue'
import { formatElement } from '../utils/format'

type SpiritRootGuide = {
  code: string
  name: string
  obtain: string
  base: [number, number, number, number]
  growth: [number, number, number, number]
  cultivationBase: number
  breakthrough: number
  elementDamage: number
  profession: number
  explore: number
  affinity: string[]
  note: string
}

type DetailSection = {
  id: string
  title: string
  eyebrow: string
  icon: unknown
  summary: string
  points: string[]
}

const spiritRoots: SpiritRootGuide[] = [
  { code: 'FIVE_ELEMENTS', name: '五行杂灵根', obtain: '初始随机', base: [6, 6, 1, 1], growth: [1, 1, 0, 0], cultivationBase: 0, breakthrough: 0, elementDamage: 2, profession: 0, explore: 0, affinity: ['METAL', 'WOOD', 'WATER', 'FIRE', 'EARTH'], note: '覆盖五行亲和但加成较低，适合新手过渡。' },
  { code: 'MIXED', name: '四属性灵根', obtain: '初始随机', base: [10, 10, 1, 1], growth: [1, 1, 1, 1], cultivationBase: 2, breakthrough: 1, elementDamage: 3, profession: 1, explore: 1, affinity: ['WOOD', 'WATER', 'FIRE', 'EARTH'], note: '均衡型，前期没有明显短板。' },
  { code: 'WOOD', name: '木灵根', obtain: '初始随机', base: [24, 8, 0, 2], growth: [3, 1, 0, 1], cultivationBase: 5, breakthrough: 2, elementDamage: 8, profession: 3, explore: 3, affinity: ['WOOD'], note: '气血和副业探索更稳，适合偏长期经营。' },
  { code: 'FIRE', name: '火灵根', obtain: '初始随机', base: [8, 10, 4, 0], growth: [1, 1, 3, 0], cultivationBase: 4, breakthrough: 2, elementDamage: 8, profession: 3, explore: 1, affinity: ['FIRE'], note: '攻击成长突出，适合更主动的斗法路线。' },
  { code: 'METAL', name: '金灵根', obtain: '初始随机', base: [10, 6, 3, 2], growth: [1, 0, 3, 2], cultivationBase: 3, breakthrough: 2, elementDamage: 8, profession: 3, explore: 2, affinity: ['METAL'], note: '攻击和防御兼顾，装备成型后表现稳定。' },
  { code: 'WATER', name: '水灵根', obtain: '初始随机', base: [14, 18, 0, 1], growth: [1, 4, 0, 1], cultivationBase: 6, breakthrough: 3, elementDamage: 8, profession: 3, explore: 3, affinity: ['WATER'], note: '灵力和修炼效率好，适合频繁施法和闭关。' },
  { code: 'EARTH', name: '土灵根', obtain: '初始随机', base: [26, 4, 0, 4], growth: [4, 0, 0, 4], cultivationBase: 3, breakthrough: 2, elementDamage: 8, profession: 2, explore: 3, affinity: ['EARTH'], note: '气血防御很高，容错强但输出依赖装备功法。' },
  { code: 'WIND', name: '风灵根', obtain: '初始随机', base: [10, 16, 3, 1], growth: [1, 3, 3, 1], cultivationBase: 7, breakthrough: 4, elementDamage: 9, profession: 2, explore: 5, affinity: ['WIND'], note: '探索亲和最高的一档，适合跑图和事件链。' },
  { code: 'ICE', name: '冰灵根', obtain: '初始低概率 / 筑基 5 层重塑', base: [18, 20, 2, 3], growth: [2, 4, 2, 2], cultivationBase: 8, breakthrough: 5, elementDamage: 9, profession: 3, explore: 4, affinity: ['ICE', 'WATER'], note: '兼具灵力、防御和双元素亲和，中期泛用性强。' },
  { code: 'THUNDER', name: '雷灵根', obtain: '初始低概率 / 筑基 5 层重塑', base: [12, 18, 6, 1], growth: [1, 3, 5, 1], cultivationBase: 9, breakthrough: 5, elementDamage: 10, profession: 2, explore: 5, affinity: ['THUNDER'], note: '攻击和元素爆发最强，中期斗法优先级高。' },
  { code: 'HEAVENLY', name: '天灵根', obtain: '初始极低概率 / 金丹 1 层重塑', base: [30, 30, 5, 5], growth: [3, 3, 3, 3], cultivationBase: 14, breakthrough: 8, elementDamage: 5, profession: 4, explore: 4, affinity: ['METAL', 'WOOD', 'WATER', 'FIRE', 'EARTH'], note: '高基础与高修炼突破，五行功法都能吃到亲和。' },
  { code: 'CHAOS', name: '混沌灵根', obtain: '初始极低概率 / 金丹 7 层重塑', base: [40, 40, 7, 7], growth: [4, 4, 4, 4], cultivationBase: 18, breakthrough: 10, elementDamage: 4, profession: 6, explore: 6, affinity: ['METAL', 'WOOD', 'WATER', 'FIRE', 'EARTH', 'WIND', 'ICE', 'THUNDER'], note: '全属性最高，亲和覆盖最广，适合后期终局构筑。' }
]

const rootChangeRows = [
  { target: '雷灵根', require: '筑基 5 层', stone: '5,000', cooldown: '168 小时', materials: '雷劫髓 x1 / 无垢玉髓 x3 / 镇灵符 x2' },
  { target: '冰灵根', require: '筑基 5 层', stone: '5,000', cooldown: '168 小时', materials: '玄冰灵核 x1 / 无垢玉髓 x3 / 护脉丹 x2' },
  { target: '天灵根', require: '金丹 1 层', stone: '20,000', cooldown: '336 小时', materials: '天髓晶 x1 / 造化灵液 x5' },
  { target: '混沌灵根', require: '金丹 7 层', stone: '50,000', cooldown: '720 小时', materials: '混沌源核 x1 / 五行本源 x5 / 造化灵液 x10' }
]

const itemSourceRows = [
  { item: '破障丹', type: '探索事件', source: '临时洞府触发「壁上残诀」，选择「临摹残诀」获得。' },
  { item: '凝露草', type: '地图/派遣', source: '百草灵田和迷雾林采集/探幽、灵田培育派遣、灵圃小境、系统商人。' },
  { item: '黑铁矿', type: '地图/秘境', source: '黑石矿脉采集/探幽、矿卫掉落、灵矿心窟、矿脉勘测派遣。' },
  { item: '丹光碎片', type: '金丹资源', source: '金丹照影台秘境/事件、金影试压、照影台相关派遣和宗门任务。' },
  { item: '镇灵符', type: '副业/宗门', source: '制符副业绘制，或宗门商店兑换。' }
]

const dropRuleCards = [
  { title: '普通探幽（稳产原型）', rate: '物品总概率约 57.27%', text: '稳产地标深入时遇采集、线索、空手或奇遇；只有采集和奇遇给材料，单物品地标即该材料 57.27%，双物品按权重拆分。其它产出原型（搏稀有/集碎片/进度/灵机波动）的掉落节奏不同：搏稀有靠低概率稀有位、集碎片高概率稳掉残片，以地标卡片上的原型标签为准。' },
  { title: '搜寻玉简', rate: '接受搜寻事件必抽 1 本', text: '普通探幽逐层不会掉功法玉简；只有探幽中触发「搜寻」事件并选择接受，才会进入功法玉简池。玉简池固定挂在每个境界地图的「遗迹/道墟/藏卷楼」(RUINS) 节点上（如金丹·坠桅遗址、元婴·阴司藏卷楼、化神·登仙遗墟……），地图上这些节点会标出醒目的「功法玉简」看点；没有该看点的节点（如元婴·万魂王庭）刷再多也不出玉简，认准标签去探幽即可。' },
  { title: '秘境奖励', rate: '对应层 100%', text: '秘境步骤和首通奖励是固定发放，不是随机爆率；能通到对应层或首次结算，就拿对应奖励。' },
  { title: '核心奖励', rate: '分地标类型', text: '资源型核心直接给核心秘藏；核心守关战胜利后按守关敌人的独立掉落结算，多个物品会各自独立判定。' }
]

const delveDropRows = [
  { place: '大多数单物品地标', drop: '当地材料', rate: '57.27%', note: '如凝露草、黑铁矿、水灵贝、遗迹剑片、炎骨片、咸灵墨、丹光碎片等。' },
  { place: '星陨海、虚空相关双物品地标', drop: '主材料', rate: '35.80%', note: '主材料通常是凝露草或水灵贝，取决于地标。' },
  { place: '星陨海、虚空相关双物品地标', drop: '虚渊魂晶', rate: '21.48%', note: '来自双物品池的副产物，普通层命中物品时再按权重抽中。' },
  { place: '复杂事件', drop: '事件选项奖励', rate: '先 50% 触发事件', note: '触发后还要看事件权重、你的选择和选择成功率；成功后才并入暂存收获。' }
]

const skillManualDropRows = [
  { place: '外门山坡', pool: '练气与基础玉简池', rate: '单本约 2.33%' },
  { place: '断碑遗迹', pool: '筑基与遗迹玉简池', rate: '单本约 3.23%' },
  { place: '金丹照影台', pool: '金丹、元婴与高阶玉简池', rate: '单本约 1.75%' }
]

const secretRealmDropRows = [
  { realm: '灵圃小境', drops: '凝露草、凝气丹；首通清灵丹' },
  { realm: '断碑剑境', drops: '遗迹剑片；首通遗迹剑片' },
  { realm: '灵矿心窟', drops: '黑铁矿；首通黑铁矿斧' },
  { realm: '清溪水府', drops: '水灵贝；首通溪云履、玄冰灵核' },
  { realm: '炎骨窟', drops: '炎骨片、雷劫髓；首通炎骨甲、无垢玉髓' },
  { realm: '灰烬熔窟', drops: '灰骨粉、焦骨板、灰骨护脉散、炉心灰晶；首通烬刃戒、焦骨臂甲、炉心灰晶' },
  { realm: '金丹照影台', drops: '丹光碎片、造化灵液、五行本源；首通丹光符坠、天髓晶、混沌源核' },
  { realm: '虚渊星墟', drops: '虚渊魂晶、元婴·神魂符、元婴养魂丹；首通元婴·踏星靴、虚渊魂晶' }
]

const coreDropRows = [
  { enemy: '资源型核心', drops: '青云坊咸灵墨、外门山坡/临时洞府凝露草、百草灵田凝露草、断碑遗迹遗迹剑片、黑石矿脉黑铁矿：贯通核心时 100%' },
  { enemy: '礁壳水魅 / 潮舟劫修 / 遗迹剑影 / 黑石矿卫', drops: '水灵贝 32% 或咸灵墨 30% / 水灵贝 28% / 遗迹剑片 28% / 黑铁矿 42%，对应装备 6%~10%' },
  { enemy: '炎骨兽 / 焦骨巡卫 / 灰骨猎修', drops: '炎骨片 36%，焦骨板 26%，灰骨粉 34%，炎骨片 28%，对应装备 6%' },
  { enemy: '丹纹守影 / 寒宫玄卫 / 雷羽鹏 / 云炉守阵傀 / 风雷天门守将', drops: '丹光碎片 28%~40%，丹纹护符或金丹装备 4%，丹药 5%~8%' },
  { enemy: '星砂巨蟒 / 坠星残魂 / 鬼渡夺魄修', drops: '丹光碎片 30%~34%，金丹装备 4%，金丹丹药 7%~8%' },
  { enemy: '星门虚影 / 虚潮巨兽 / 冥河骨将 / 黄泉怨灵 / 冥君残识', drops: '虚渊魂晶 30%~45%，元婴装备 2%~4%，元婴丹药 6%~8%' }
]

const sections: DetailSection[] = [
  {
    id: 'spirit-root',
    title: '灵根具体加成',
    eyebrow: '角色底盘',
    icon: Sparkles,
    summary: '灵根同时提供固定属性、百分比成长、修炼突破、元素亲和、副业亲和和探索亲和。',
    points: [
      '固定属性会直接进入角色面板，气血、灵力、攻击、防御分别独立加成。',
      '百分比成长用于放大对应属性，装备和称号成型后价值更明显。',
      '元素亲和只作用于匹配元素的技能效果，亲和元素越多，能吃到加成的功法范围越广。',
      '修炼加成会按境界放大：练气为 100%，筑基为 120%，金丹为 140%，元婴为 160%。'
    ]
  },
  {
    id: 'power',
    title: '战力与属性公式',
    eyebrow: '判断能否开战',
    icon: ChartNoAxesColumnIncreasing,
    summary: '战力用于估算挑战风险，但实战还会受到功法类型、冷却、灵力和耐久影响。',
    points: [
      '气血决定容错，灵力决定持续施法能力，攻击影响输出，防御降低承伤。',
      '灵根、装备、称号和功法被动都会进入属性池，战力只是属性池的压缩结果。',
      '战力接近时优先检查技能元素是否吃灵根亲和，以及装备耐久是否过低。',
      '连续失败时不要只补攻击，气血、防御和恢复手段往往能更快降低翻车率。'
    ]
  },
  {
    id: 'recovery',
    title: '气血灵力的回复手段',
    eyebrow: '战后续航',
    icon: HeartPulse,
    summary: '战斗只会扣气血灵力、不会归零（最低保留 1 点），回复有四种手段，按场景搭配使用。',
    points: [
      '自然脱战恢复：脱离战斗/闭关/打坐时，气血约 20%/时辰、灵力约 15%/时辰，读取面板时按真实流逝时间结算，在线离线一致，无需挂机。',
      '打坐（洞府）：专注调养气血与灵力，气血 200%/时辰、灵力 150%/时辰，恢复最快但不积累修为；与闭关一样会锁定探索、战斗、服丹等行动，收功后结算，离线也按时间累计。',
      '闭关（洞府）：以累积修为为主，同时回血回灵（气血 50%/时辰、灵力 35%/时辰）；想顺带涨修为可用闭关，纯赶时间回血用打坐。',
      '丹药：按最大气血/灵力的百分比即时回复（如小还丹 +30% 气血、灰骨护脉散 +44% 气血/+44% 灵力、避潮丹 +32% 气血/+32% 灵力），修为类按固定值，随境界放大仍有效。丹药数值与丹毒都按品阶（凡品→传说）分档，品阶越高数值越强、丹毒越少。',
      '丹毒约束：服丹按品阶累积丹毒——凡品 +5 层、良品 +3、上品 +2、极品 +1、传说 0（无毒），24 小时缓慢消散。丹毒按层数压制闭关效率（每层 3%、上限 45%），并降低突破成功率（每层 2%、上限 30%）；可用清灵丹（清空）或玉清化丹丸（化解多层）化解。急救可服低阶丹，长线回复优先打坐，突破前先清丹毒。',
      '破境失败会让气血直接掉到一半，冲关前后建议先打坐或服丹回满再行动。'
    ]
  },
  {
    id: 'equipment',
    title: '装备整备优先级',
    eyebrow: '背包到战力',
    icon: ShieldCheck,
    summary: '装备先补齐槽位，再处理强化、修理和替换。',
    points: [
      '四个核心槽位是法器、护甲、护符、步履，空槽位的损失通常大于低级装备的品阶差。',
      '法器优先看攻击，护甲优先看防御和气血，护符和步履适合补短板。',
      '耐久过低会拖累实战稳定性，高风险斗法和秘境前先修理。',
      '强化消耗灵石和材料，建议优先强化长期会保留的上品以上装备。'
    ]
  },
  {
    id: 'tower',
    title: '试炼塔（心魔塔）',
    eyebrow: '满状态战力校验',
    icon: ShieldCheck,
    summary: '每周重置的单人爬层，用真实战斗引擎逐层挑战，满状态推演、不消耗真实气血灵力，是验证构筑的最佳试金石。',
    points: [
      '每层敌人取自现有妖兽池，按层数线性放大战斗等级（练气→元婴），气血/灵力/攻防沿玩家曲线同步成长，不是只换等级数字。',
      '超过元婴 9 级（约第 36 层）后战斗等级封顶，守关怪改为每层按固定百分比继续放大气血/灵力/攻防（默认 HP+15%、攻+10%、防+8% 每层，可调），越往上越硬，最终满级玩家也会被挡住——不存在无限白刷的层。',
      '挑战采用「满状态快照」：以满血满灵进场推演，结算不回写真实气血灵力、不掉装备耐久，打完不影响在外探索与战斗，可立即重试。',
      '两种入口：「一键速结」由系统按你装配的功法自动出招、真实引擎推演直接出结果；「进入战斗」则进战斗页手动出招，操作得当往往比自动更稳。',
      '挑战成功推进 1 层并发该层首通灵石（15 + 5×层数）；失败不掉层，调整功法、装备或学新功法后再来。',
      '每周可扫荡一次到上周最高层的八成，并按本周最高层结算灵纹辅料（每 5 层约 1 份、上限 10 份），辅料计入每周上限，周奖励需手动领取。',
      '打不动某层说明当前构筑到瓶颈：回角色页换功法、强化装备或补丹药，再回塔验证，比硬冲更有效。'
    ]
  },
  {
    id: 'delve',
    title: '探幽与核心征服',
    eyebrow: '逐层抉择',
    icon: Gem,
    summary: '探幽是地标的核心玩法：每深入一层都要在更高风险和更多收获之间做选择。',
    points: [
      '在当前地标点「探幽」开始：第一层稳得收获，之后每次「深入」会先按当前风险判定是否遇挫。',
      '风险 = 地标威胁度（固定）+ 你与地标怪物的境界差：同境界约三成基线，你境界越高越安全、越低越凶险，再叠加层数与天象。',
      '地标威胁度越高，核心守关与敌踪的怪物战斗等级越高（练气→元婴线性提升），气血/灵力/攻防按对应等级同步成长，不是只换个等级数字。',
      '遇挫只损失「暂存收获」的一部分，已「收手」落袋进背包的收获不会丢，见好就收是稳健打法。',
      '探明到底层进入地标核心：资源型地标直接贯通、获得大额秘藏并征服；敌踪型转为核心守关战，胜利后才征服。',
      '征服后的地标标记「已征服」，核心可再次挑战；探明度也会随探幽、斗法和秘境结算累积写回世界。',
      '每张地标有「产出原型」（卡片彩标），决定产什么、怎么产、衰减节奏：稳产（药田/矿脉等）低险量大、当日衰减快，缺基础料就来；搏稀有（林地/荒原/险礁等）越深越险、小概率爆稀料与大额灵石、衰减平缓；集碎片（遗迹/墓域等）稳掉残片、攒够兑成套大件；进度（天城试炼）首通拿门票、重复价值低；灵机波动（部分渡口）天象顺时整体抬升、看天再来。',
      '同一地标当日反复探幽，基础收获按各原型自己的曲线递减（稳产最陡、搏稀有最缓）；想要不同产出就换不同原型的地标，而不是一直刷同一张。'
    ]
  },
  {
    id: 'world-actions',
    title: '探幽中的事件类型',
    eyebrow: '深入遭遇',
    icon: MapPinned,
    summary: '探幽时按地标的资源和敌踪，每层会随机遇到不同事件，决定这层的收获方向。原先地标上分散的「高级行动」已全部并入这里，作为机缘事件触发。',
    points: [
      '产出/情报型（采集、搜寻、辨药、登记、侦查）：选「接受」后所得并入暂存收获，与逐层收获一起收手结算；其中「搜寻」是功法玉简的唯一来源。',
      '导航型（挑战、追踪、破阵、交涉、进入地点）：选「接受」给出战斗/坊市/秘境等跳转入口，探幽会话在限时内保留，处理完回来可继续深入。',
      '线索 / 奇遇：指向事件链、秘境入口或低概率大额秘藏，可能展开多步事件。',
      '空手或遇挫：偶尔只是更深一层，或散落部分暂存收获，但都会推进探明度。',
      '是否出现行动事件、出哪一种，受地标资源/敌踪标签与类型加权；整体频率由后台 world.delve.action_event_weight 控制。'
    ]
  },
  {
    id: 'drop-rules',
    title: '掉落规则速查',
    eyebrow: '爆率与入口',
    icon: ScrollText,
    summary: '掉落先看玩法入口：探幽逐层给地标材料，探幽中触发的「搜寻」事件给功法玉简，秘境给固定奖励，核心守关按敌人独立掉落。',
    points: [
      '普通探幽逐层不会掉功法玉简；功法玉简只在探幽触发「搜寻」事件并选择接受时，从有玉简池的地标抽取。',
      '普通探幽普通层物品总概率约 57.27%，再按当地材料池权重拆成具体物品概率。',
      '同一地标当天反复探幽只降低数量收益，不改变命中哪类事件的基础概率。',
      '复杂事件先按当前 50% 基础率触发，再由事件、选项和成功率决定额外物品，不适合按单一固定爆率理解。',
      '秘境步骤和首通奖励是固定发放，核心守关战胜利后按守关敌人的独立掉落结算。'
    ]
  },
  {
    id: 'exploration',
    title: '探索风险与收益',
    eyebrow: '事件推进',
    icon: Compass,
    summary: '同样是探幽，灵根的探索亲和、当前地标和事件链推进会左右你的真实收益。',
    points: [
      '探索亲和越高的灵根，越适合在高风险地标深入和推进事件链。',
      '缺什么材料就去对应的资源地标，不要只看稀有标签，风险高不一定收益高。',
      '事件链通常要分多次推进，途中获得的情报、入口和资源点也都算收益。',
      '先想清目标再探：补材料、找秘境入口、推事件链还是冲核心征服，方向不同，选的地标也不同。'
    ]
  },
  {
    id: 'economy',
    title: '副业和坊市循环',
    eyebrow: '材料变现',
    icon: Boxes,
    summary: '材料的价值取决于当前缺口，最优处理方式可能是炼制、交付求购、上架或保留。',
    points: [
      '副业优先处理自己常用丹药、符箓和重塑材料辅材。',
      '坊市现货适合快速补缺口，求购适合缺稀有材料但不急于当天完成。',
      '多余材料先查是否有人求购，再决定上架或留给宗门与强化。',
      '闭关期间不能炼制或交易，整理资产前先回洞府出关。'
    ]
  },
  {
    id: 'item-sources',
    title: '物品来源与图鉴',
    eyebrow: '统一资料',
    icon: BookOpen,
    summary: '物品获取以图鉴页为准；图鉴来源由后端从掉落、奖励、配方、商店、派遣、秘境和地图节点配置解析生成。',
    points: [
      '图鉴不是单独写一份攻略文案，而是从当前版本真实配置读取：NPC 掉落、探索事件选择、秘境步骤/首通、每日目标、宗门任务/商店、长期派遣、副业配方、系统商人和地图采集/探幽。',
      '搜索物品名后，卡片下方「真实来源」会列出入口类型、来源名称、获取细节和跳转位置；多个来源会优先展示前几条。',
      '地图类材料以世界节点配置为准，例如黑石矿脉产黑铁矿、清溪渡口产水灵贝、断碑遗迹产遗迹剑片、炎荒外缘产炎骨片。',
      '攻略页只保留路线解释和关键样例，不再承担完整物品来源表，避免和实际配置漂移。',
      '如果图鉴来源与攻略文字冲突，以图鉴为准；图鉴没有结构化来源时才会退回模板摘要。'
    ]
  },
  {
    id: 'spirit-root-change',
    title: '灵根重塑路线',
    eyebrow: '中后期规划',
    icon: Gem,
    summary: '第一版重塑是 100% 成功，但有境界、灵石、材料和冷却限制。',
    points: [
      '筑基 5 层后可以规划雷灵根或冰灵根，二者分别偏爆发和泛用。',
      '金丹 1 层开放天灵根，适合五行功法和高速修炼突破。',
      '金丹 7 层开放混沌灵根，材料最重但覆盖所有亲和元素。',
      '重塑材料主要来自高危探索、秘境首通、宗门高阶兑换、副业炼制和坊市流转。'
    ]
  }
]

const quickIndex = computed(() => sections.map((section) => ({ id: section.id, title: section.title, icon: section.icon })))
const rootWeights: Record<string, number> = {
  FIVE_ELEMENTS: 260,
  MIXED: 210,
  WOOD: 95,
  FIRE: 95,
  METAL: 95,
  WATER: 95,
  EARTH: 95,
  WIND: 36,
  ICE: 28,
  THUNDER: 24,
  HEAVENLY: 10,
  CHAOS: 2
}
const rootTotalWeight = Object.values(rootWeights).reduce((total, weight) => total + weight, 0)

const formatPercentChance = (root: SpiritRootGuide) => {
  const weight = rootWeights[root.code]
  return `${root.obtain}，初始约 ${(weight / rootTotalWeight * 100).toFixed(1)}%`
}

const affinityText = (root: SpiritRootGuide) => root.affinity.map(formatElement).join('、') || '无'
const statText = (values: [number, number, number, number], suffix = '') => `血 ${values[0]}${suffix} / 灵 ${values[1]}${suffix} / 攻 ${values[2]}${suffix} / 防 ${values[3]}${suffix}`
const cultivationText = (root: SpiritRootGuide) => `练气 +${root.cultivationBase}% / 筑基 +${Math.round(root.cultivationBase * 1.2)}% / 金丹 +${Math.round(root.cultivationBase * 1.4)}%`
</script>

<template>
  <div class="view-container guide-detail-shell">
    <div class="guide-detail-page">
      <section class="detail-hero">
        <div class="detail-hero__copy">
          <RouterLink class="back-link" to="/guide">
            <ArrowLeft :size="16" />
            <span>返回攻略概览</span>
          </RouterLink>
          <span class="text-label">详细攻略</span>
          <h1>系统数值与功能详解</h1>
          <p>概览页负责给方向，本页负责查具体数值、系统规则、材料来源和中后期规划。</p>
        </div>
        <div class="detail-hero__panel">
          <BookOpen :size="20" />
          <strong>{{ sections.length }} 个详解章节</strong>
          <small>支持从概览页通过超链接直接跳到指定段落。</small>
        </div>
      </section>

      <section class="detail-layout">
        <aside class="detail-index" aria-label="详细攻略索引">
          <div class="detail-index__head">
            <ScrollText :size="18" />
            <span>章节索引</span>
          </div>
          <a v-for="item in quickIndex" :key="item.id" :href="`#${item.id}`">
            <component :is="item.icon" :size="16" />
            <span>{{ item.title }}</span>
          </a>
        </aside>

        <main class="detail-content">
          <section
            v-for="section in sections"
            :id="section.id"
            :key="section.id"
            class="detail-section">
            <div class="detail-section__head">
              <div>
                <span class="text-label">{{ section.eyebrow }}</span>
                <h2>{{ section.title }}</h2>
              </div>
              <component :is="section.icon" :size="20" />
            </div>
            <p>{{ section.summary }}</p>
            <ul>
              <li v-for="point in section.points" :key="point">{{ point }}</li>
            </ul>

            <div v-if="section.id === 'spirit-root'" class="root-detail-block">
              <div class="root-table-wrap">
                <table class="root-table">
                  <thead>
                    <tr>
                      <th>灵根</th>
                      <th>获取</th>
                      <th>固定属性</th>
                      <th>成长</th>
                      <th>修炼 / 突破</th>
                      <th>亲和</th>
                      <th>副业 / 探索</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="root in spiritRoots" :key="root.code">
                      <td>
                        <strong>{{ root.name }}</strong>
                        <small>{{ root.note }}</small>
                      </td>
                      <td>{{ formatPercentChance(root) }}</td>
                      <td>{{ statText(root.base) }}</td>
                      <td>{{ statText(root.growth, '%') }}</td>
                      <td>{{ cultivationText(root) }} / 突破 +{{ root.breakthrough }}%</td>
                      <td>{{ affinityText(root) }} 技能 +{{ root.elementDamage }}%</td>
                      <td>副业 +{{ root.profession }}% / 探索 +{{ root.explore }}%</td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <div class="detail-note">
                <Sparkles :size="16" />
                <span>表中的修炼加成为练气、筑基、金丹显示值；元婴阶段继续按基础值的 160% 显示。固定属性和成长百分比会在角色面板中合并展示。</span>
              </div>
            </div>

            <div v-if="section.id === 'spirit-root-change'" class="change-grid">
              <article v-for="row in rootChangeRows" :key="row.target" class="change-card">
                <div>
                  <span class="text-label">{{ row.require }}</span>
                  <h3>{{ row.target }}</h3>
                </div>
                <p>{{ row.materials }}</p>
                <div class="change-card__meta">
                  <span>灵石 {{ row.stone }}</span>
                  <span>冷却 {{ row.cooldown }}</span>
                </div>
              </article>
            </div>

            <div v-if="section.id === 'drop-rules'" class="drop-rule-block">
              <div class="drop-rule-cards">
                <article v-for="row in dropRuleCards" :key="row.title" class="drop-rule-card">
                  <span class="text-label">{{ row.rate }}</span>
                  <h3>{{ row.title }}</h3>
                  <p>{{ row.text }}</p>
                </article>
              </div>

              <div class="drop-rule-panel">
                <div class="drop-rule-panel__head">
                  <strong>普通探幽</strong>
                  <span>每个普通层先抽事件类型，再抽当地物品池。</span>
                </div>
                <div class="drop-rule-table-wrap">
                  <table class="drop-rule-table">
                    <thead>
                      <tr>
                        <th>地点类型</th>
                        <th>物品</th>
                        <th>单层概率</th>
                        <th>说明</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="row in delveDropRows" :key="`${row.place}-${row.drop}`">
                        <td>{{ row.place }}</td>
                        <td>{{ row.drop }}</td>
                        <td>{{ row.rate }}</td>
                        <td>{{ row.note }}</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>

              <div class="drop-rule-grid">
                <article class="drop-rule-panel">
                  <div class="drop-rule-panel__head">
                    <strong>功法玉简</strong>
                    <span>来自探幽中的「搜寻」事件，不是逐层掉落。</span>
                  </div>
                  <div class="mini-row" v-for="row in skillManualDropRows" :key="row.place">
                    <strong>{{ row.place }}</strong>
                    <span>{{ row.pool }}</span>
                    <em>{{ row.rate }}</em>
                  </div>
                </article>

                <article class="drop-rule-panel">
                  <div class="drop-rule-panel__head">
                    <strong>秘境固定奖励</strong>
                    <span>到层即发，首通另发一次。</span>
                  </div>
                  <div class="mini-row mini-row--stacked" v-for="row in secretRealmDropRows" :key="row.realm">
                    <strong>{{ row.realm }}</strong>
                    <span>{{ row.drops }}</span>
                  </div>
                </article>
              </div>

              <div class="drop-rule-panel">
                <div class="drop-rule-panel__head">
                  <strong>核心守关掉落</strong>
                  <span>核心守关胜利后，各物品独立判定；资源型核心直接给对应秘藏。</span>
                </div>
                <div class="core-drop-list">
                  <article v-for="row in coreDropRows" :key="row.enemy">
                    <strong>{{ row.enemy }}</strong>
                    <p>{{ row.drops }}</p>
                  </article>
                </div>
              </div>
            </div>

            <div v-if="section.id === 'item-sources'" class="source-guide-block">
              <div class="source-guide-head">
                <BookOpen :size="17" />
                <div>
                  <strong>常查物品样例</strong>
                  <span>完整来源请进入物品图鉴搜索物品名。</span>
                </div>
                <RouterLink class="source-guide-link" to="/codex">
                  <span>打开图鉴</span>
                  <ScrollText :size="14" />
                </RouterLink>
              </div>
              <div class="source-guide-grid">
                <article v-for="row in itemSourceRows" :key="row.item" class="source-guide-card">
                  <span class="tag tag-primary">{{ row.type }}</span>
                  <strong>{{ row.item }}</strong>
                  <p>{{ row.source }}</p>
                </article>
              </div>
            </div>
          </section>
        </main>
      </section>
    </div>
  </div>
</template>

<style scoped>
.guide-detail-shell {
  overflow: auto;
}

.guide-detail-page {
  display: grid;
  gap: 12px;
  min-height: 100%;
}

.detail-hero,
.detail-section,
.detail-index,
.detail-hero__panel,
.change-card {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.detail-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 260px;
  gap: 14px;
  align-items: end;
  padding: 16px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 9%, transparent), transparent 56%),
    var(--color-surface-muted);
}

.detail-hero__copy,
.detail-hero__panel,
.detail-section,
.change-card {
  display: grid;
  gap: 8px;
}

.source-guide-block {
  display: grid;
  gap: 10px;
  margin-top: 4px;
}

.source-guide-head {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 9px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-bg-accent);
}

.source-guide-head svg {
  color: var(--color-primary);
}

.source-guide-head div {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.source-guide-head span,
.source-guide-card p {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.5;
}

.source-guide-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  white-space: nowrap;
}

.source-guide-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 8px;
}

.source-guide-card {
  display: grid;
  gap: 6px;
  padding: 10px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.source-guide-card strong {
  color: var(--color-text);
}

.drop-rule-block {
  display: grid;
  gap: 10px;
}

.drop-rule-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}

.drop-rule-card,
.drop-rule-panel,
.core-drop-list article {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.drop-rule-card {
  display: grid;
  gap: 6px;
  padding: 10px;
}

.drop-rule-card h3,
.drop-rule-panel strong,
.core-drop-list strong {
  margin: 0;
  color: var(--color-text);
}

.drop-rule-card p,
.drop-rule-panel span,
.mini-row em,
.core-drop-list p {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.5;
}

.drop-rule-panel {
  display: grid;
  gap: 8px;
  padding: 10px;
}

.drop-rule-panel__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
}

.drop-rule-table-wrap {
  overflow: auto;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

.drop-rule-table {
  width: 100%;
  min-width: 720px;
  border-collapse: collapse;
  color: var(--color-text);
  font-size: 13px;
}

.drop-rule-table th,
.drop-rule-table td {
  padding: 8px;
  border-bottom: 1px solid var(--color-border);
  text-align: left;
  vertical-align: top;
}

.drop-rule-table th {
  background: var(--color-surface-muted);
  color: var(--color-muted);
  font-size: 12px;
}

.drop-rule-table tr:last-child td {
  border-bottom: 0;
}

.drop-rule-grid {
  display: grid;
  grid-template-columns: minmax(0, 0.85fr) minmax(0, 1.15fr);
  gap: 10px;
}

.mini-row {
  display: grid;
  grid-template-columns: 104px minmax(0, 1fr) auto;
  gap: 8px;
  align-items: baseline;
  padding: 8px;
  border-radius: 7px;
  background: var(--color-surface-muted);
}

.mini-row--stacked {
  grid-template-columns: 92px minmax(0, 1fr);
}

.mini-row em {
  font-style: normal;
  white-space: nowrap;
}

.core-drop-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.core-drop-list article {
  display: grid;
  gap: 5px;
  padding: 9px;
}

.core-drop-list p {
  margin: 0;
}

.detail-hero h1,
.detail-section h2,
.change-card h3 {
  margin: 0;
  color: var(--color-text);
}

.detail-hero h1 {
  font-size: 26px;
  line-height: 1.2;
}

.detail-hero p,
.detail-section p,
.detail-section li,
.change-card p,
.detail-note {
  color: var(--color-muted);
  line-height: 1.6;
}

.detail-hero p,
.detail-section p,
.change-card p {
  margin: 0;
}

.back-link,
.section-next-link,
.detail-index a {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
}

.back-link:hover,
.section-next-link:hover,
.detail-index a:hover {
  text-decoration: underline;
}

.detail-hero__panel {
  padding: 12px;
}

.detail-hero__panel svg,
.detail-section__head svg,
.detail-index svg,
.detail-note svg {
  color: var(--color-primary);
}

.detail-hero__panel strong {
  color: var(--color-text);
}

.detail-hero__panel small {
  color: var(--color-muted);
  line-height: 1.5;
}

.detail-layout {
  display: grid;
  grid-template-columns: 230px minmax(0, 1fr);
  gap: 12px;
  align-items: start;
}

.detail-index {
  position: sticky;
  top: 0;
  display: grid;
  gap: 5px;
  padding: 10px;
}

.detail-index__head {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 4px 4px 8px;
  color: var(--color-text);
  font-weight: 700;
}

.detail-index a {
  width: 100%;
  padding: 8px;
  border-radius: 6px;
  color: var(--color-text);
}

.detail-index a:hover {
  background: var(--color-primary-soft);
}

.detail-content {
  display: grid;
  gap: 12px;
  min-width: 0;
}

.detail-section {
  scroll-margin-top: 12px;
  padding: 14px;
}

.detail-section__head {
  display: flex;
  align-items: start;
  justify-content: space-between;
  gap: 12px;
}

.detail-section ul {
  display: grid;
  gap: 7px;
  margin: 0;
  padding-left: 20px;
}

.root-detail-block {
  display: grid;
  gap: 10px;
}

.root-table-wrap {
  overflow: auto;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

.root-table {
  width: 100%;
  min-width: 980px;
  border-collapse: collapse;
  color: var(--color-text);
  font-size: 13px;
}

.root-table th,
.root-table td {
  padding: 9px;
  border-bottom: 1px solid var(--color-border);
  text-align: left;
  vertical-align: top;
}

.root-table th {
  background: var(--color-surface-muted);
  color: var(--color-muted);
  font-size: 12px;
}

.root-table tr:last-child td {
  border-bottom: 0;
}

.root-table td:first-child {
  min-width: 160px;
}

.root-table strong,
.root-table small {
  display: block;
}

.root-table small {
  margin-top: 4px;
  color: var(--color-muted);
  line-height: 1.45;
}

.detail-note {
  display: flex;
  gap: 8px;
  padding: 10px;
  border: 1px solid color-mix(in srgb, var(--color-primary) 22%, var(--color-border));
  border-radius: 8px;
  background: var(--color-primary-soft);
  font-size: 13px;
}

.change-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.change-card {
  padding: 12px;
}

.change-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.change-card__meta span {
  padding: 4px 7px;
  border-radius: 6px;
  background: var(--color-surface-muted);
  color: var(--color-text);
  font-size: 12px;
}

.section-next-link {
  width: fit-content;
}

@media (max-width: 900px) {
  .detail-hero,
  .detail-layout {
    grid-template-columns: 1fr;
  }

  .detail-index {
    position: static;
  }

  .change-grid {
    grid-template-columns: 1fr;
  }

  .drop-rule-cards,
  .drop-rule-grid,
  .core-drop-list {
    grid-template-columns: 1fr;
  }

  .drop-rule-panel__head,
  .mini-row,
  .mini-row--stacked {
    grid-template-columns: 1fr;
  }

  .drop-rule-panel__head {
    display: grid;
  }
}
</style>
