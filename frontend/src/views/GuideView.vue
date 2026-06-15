<script setup lang="ts">
import { computed, ref } from 'vue'
import {
  BookOpen,
  CalendarDays,
  CheckCircle2,
  ChevronRight,
  Compass,
  Hammer,
  History,
  MapPinned,
  PackageCheck,
  ScrollText,
  ShieldCheck,
  Sparkles,
  Swords
} from '@lucide/vue'
import { RouterLink } from 'vue-router'
import Tabs from '../components/Tabs.vue'

type GuideSection = {
  key: string
  title: string
  eyebrow: string
  summary: string
  points: string[]
  details?: { label: string; to: string }[]
}

type UpdateEntry = {
  date: string
  title: string
  tag: string
  summary: string
  items: string[]
}

const activeMode = ref<'guide' | 'updates'>('guide')
const activeSection = ref('daily')

const modes = [
  { key: 'guide', label: '玩法攻略' },
  { key: 'updates', label: '更新进度' }
]

const guideSections: GuideSection[] = [
  {
    key: 'daily',
    title: '每日修行流程',
    eyebrow: '入门主线',
    summary: '上线先看洞府，再按修炼、世界、行动、整备、内务的顺序推进。',
    points: [
      '回洞府查看今日目标、推荐行动、可领取奖励和派遣提醒。',
      '闭关有收益时先出关结算；破境材料齐全时再尝试冲关。',
      '去世界选择当前可达地标，点「探幽」逐层深入，或迎战地标敌踪与核心守关。',
      '战斗或探幽后回背包把战利品转成装备、丹药、材料或灵石；气血灵力不足时在洞府打坐快速回复。',
      '下线前安排长期派遣，适合时再开始闭关或打坐。'
    ]
  },
  {
    key: 'growth',
    title: '成长优先级',
    eyebrow: '角色变强',
    summary: '战力不是单一数值，境界、装备、功法、称号和灵根都会影响战斗表现。',
    points: [
      '前期先装满四件装备，再考虑强化和修理。',
      '功法最多装配四门，优先补满空位，再升级常用或已装配功法。',
      '气血、灵力、攻击、防御都会进入战力计算，不要只堆攻击。',
      '境界阶梯共 10 境（练气→筑基→金丹→元婴→化神→炼虚→合体→大乘→渡劫→飞升），每境 9 层；元婴之上 6 境内容随版本逐期开放。',
      '称号和灵根提供长期属性，解锁后记得去角色和名望页检查。',
      '连续战败时先回整备页处理装备、功法、丹药和耐久；气血灵力见底就在洞府打坐回复，别硬撑。'
    ],
    details: [
      { label: '灵根具体加成', to: '/guide/details#spirit-root' },
      { label: '战力与属性公式', to: '/guide/details#power' },
      { label: '装备整备优先级', to: '/guide/details#equipment' }
    ]
  },
  {
    key: 'world',
    title: '世界与行动',
    eyebrow: '探幽抉择',
    summary: '走到当前地标点「探幽」逐层深入，在「深入」和「收手」之间权衡风险与收获。',
    points: [
      '探幽每深入一层会遇到采集、线索、奇遇或挫折，地标的资源和敌踪决定遇到什么。',
      '部分层会触发「带选项的奇遇事件」（如壁上残诀），需先做出抉择再继续：成功把奖励并入暂存收获，遇挫则损失部分暂存。',
      '下一层风险逐层升高，随时可以「收手」把暂存收获落袋；挫折只损失未落袋的暂存。',
      '探明到底层触发地标核心：资源型直接贯通征服，敌踪型转入核心守关战，胜利即征服此地。',
      '每张地标有「产出原型」（卡片上的彩色标签）：稳产=低险量大但当日衰减快、搏稀有=越深越险但小概率爆大奖、集碎片=攒残片兑成套、进度=首通拿门票、灵机波动=看天象顺时再来。换图就是换刷法，按当前缺口选原型最划算。',
      '同一地标当日反复探幽收获递减，换风险或资源更合适的地标更划算。',
      '赶路期间不能改道；地图会随发现记录、路线和境界逐渐展开。'
    ],
    details: [
      { label: '探幽与核心征服详解', to: '/guide/details#delve' },
      { label: '探幽事件类型详解', to: '/guide/details#world-actions' },
      { label: '探索风险与收益', to: '/guide/details#exploration' }
    ]
  },
  {
    key: 'economy',
    title: '资源循环',
    eyebrow: '背包到收益',
    summary: '材料和丹药不要长期堆在背包里，要让它们进入副业、交易和强化循环。',
    points: [
      '有更好装备时先换装，低评分装备再考虑出售。',
      '缺材料时先看副业页来源，再去坊市现货、求购或安排派遣。',
      '多余丹药和材料可以上架坊市，优先交付已有求购。',
      '灵石要预留给功法、强化、修理、购买材料和破境准备。',
      '闭关或打坐中不能换装、交易、炼制或服丹，处理资产前先出关或收功。'
    ],
    details: [
      { label: '副业和坊市循环', to: '/guide/details#economy' },
      { label: '物品真实来源', to: '/guide/details#item-sources' },
      { label: '灵根重塑材料来源', to: '/guide/details#spirit-root-change' }
    ]
  },
  {
    key: 'social',
    title: '社交与追榜',
    eyebrow: '看人学构筑',
    summary: '排行榜、宗门、聊天里的道号都可以作为互动入口。',
    points: [
      '右键玩家道号可以查看公开面板、私聊、赠送物品或发起切磋。',
      '公开面板只展示战斗相关信息，不展示账号、背包、灵石和位置。',
      '排行榜适合观察高战玩家的境界、战力和装备方向。',
      '宗门提供任务、贡献、资源点和商店，是中期稳定收益来源。',
      '世界纪事和手札记录适合复盘最近收益和全服动态。'
    ]
  },
  {
    key: 'tower',
    title: '试炼塔',
    eyebrow: '单人爬层',
    summary: '每周重置的单人 PVE 爬层，用真实战斗引擎逐层守关，满状态推演、不消耗气血灵力。',
    points: [
      '挑战分两种：「一键速结」由系统按已装配功法自动出招推演整场；「进入战斗」可手动出招，操作更优。',
      '逐层敌人按层数线性放大，越高层境界越高；挑战前可看守关敌人与胜率提示。',
      '爬塔是满状态推演，不消耗真实气血与灵力、不损耗装备耐久，打不过可立即重试。',
      '挑战成功推进 1 层并发该层首通灵石（15+5×层数）；失败不掉层。',
      '每周可扫荡一次到上周最高层的 80%，周结算按最高层领灵纹辅料（每 5 层约 1 份，上限 10）。',
      '塔层无上限，飞升修士借过顶成长仍有挑战；每周排行榜前列按名次结算灵石奖励，是满级后可重复的顶点循环目标。'
    ],
    details: [
      { label: '试炼塔玩法详解', to: '/guide/details#tower' }
    ]
  }
]

const updateEntries: UpdateEntry[] = [
  {
    date: '2026-06-15',
    title: '元婴之上 6 境界开放（化神→飞升）',
    tag: '境界',
    summary: '修行境界由 4 境扩展为 10 境：元婴之上的化神、炼虚、合体、大乘、渡劫、飞升全部开放核心内容，战斗等级上限提升至 90，可一路突破直至白日飞升。',
    items: [
      '每境界专属大洲与地图节点、元素×类型技能集（各 10 门，玉简可得）、整套装备（4 槽位）、丹药+配方、新材料（采集/炼制）、怪物（小怪/精英/守关）。',
      '破境丹与突破链全程打通：元婴→化神→炼虚→合体→大乘→渡劫→飞升，破境料由上一境界可达材料炼制。',
      '每境界专属世界Boss（贡献分档奖励）、秘境（难度分档）、组队周本（三阶段攻坚）、灵宠、突破成就与境界称号同步开放。',
      '飞升后顶点循环：无尽塔过顶挑战 + 每周排行榜按名次结算奖励，满级仍有可重复目标。',
      '四维成长、狩猎产出、装备战力、突破消耗沿统一曲线延伸，怪物数值落曲线校验，平衡护栏自动钉死。'
    ]
  },
  {
    date: '2026-06-15',
    title: '高级行动全部并入探幽',
    tag: '世界',
    summary: '地标上分散的 11 个「高级行动」（采集/搜寻/辨药/登记/侦查/追踪/破阵/交涉/挑战/扎营/进入地点）取消独立按钮，改为探幽逐层时按概率触发的机缘事件；地标只保留「探幽」一个入口。',
    items: [
      '行动事件与地标签名复杂事件合并为一个事件池，按权重共抽；是否出现及出哪种受地标资源/敌踪标签与类型加权。',
      '产出/情报型（采集/搜寻/辨药/登记/侦查）接受后并入暂存收获，随探幽收手或贯通核心一起结算，中途遇挫同样折损。',
      '导航型（挑战/追踪/破阵/交涉/进入地点）接受后给出战斗/坊市/秘境跳转入口，探幽会话在限时内保留，处理完返回可继续深入。',
      '功法玉简改由探幽中的「搜寻」事件产出，不再是独立的「搜索」行动。',
      '行动事件整体频率由 game_config world.delve.action_event_weight 调整（0 即关闭）。'
    ]
  },
  {
    date: '2026-06-12',
    title: '试炼塔接入真实战斗引擎',
    tag: '战斗',
    summary: '试炼塔从数值比分改为真实回合制守关战，新增「一键速结/进入战斗」两种挑战方式，满状态推演不消耗资源。',
    items: [
      '修复试炼塔第 1 层一直挑战失败的问题：旧的数值比分公式量级失衡，已删除，改用与斗法一致的真实战斗引擎。',
      '逐层敌人改由怪物池按层数线性缩放（沿玩家四维曲线放大），层数越高境界越高。',
      '「一键速结」由系统按已装配功法自动推演整场；「进入战斗」可手动出招，在线操作更强。',
      '爬塔为满血满灵快照推演，不消耗真实气血/灵力、不损耗装备耐久，打不过可立即重试。',
      '挑战成功推进 1 层并发首通灵石；缩放系数（tower.level.per_floor 等）入 game_config 可调。'
    ]
  },
  {
    date: '2026-06-08',
    title: '探索事件彻底融入探幽',
    tag: '世界',
    summary: '移除独立「探索」页，原探索事件改为探幽逐层时触发的「带选项复杂事件」，奖励并入暂存收获。',
    items: [
      '探幽深入时按概率触发带选项的复杂事件（如壁上残诀），需先在探幽面板做出抉择再继续深入或收手。',
      '复杂事件成功把奖励并入暂存收获（延迟结算，收手或贯通核心才落袋）；遇挫按探幽规则折损暂存。',
      '稀有突破丹（如破障丹）作为深层复杂事件奖励出现，权重更低、需深入到底层附近才更可能遇到。',
      '事件链、秘境、情报继续保留，旧 /explore 页面入口移除，链接统一回到世界地图。',
      '排行榜「秘境榜」改名「探幽榜」，按征服地标数量统计。'
    ]
  },
  {
    date: '2026-06-05',
    title: '打坐回血与斗法并入地图',
    tag: '战斗',
    summary: '新增「打坐」快速回血回灵，丹药改为百分比恢复；斗法/探索并入世界地图，目标随地标决定。',
    items: [
      '新增「打坐」状态（洞府页）：专注调养气血与灵力，恢复速率远高于闭关（气血 200%/时辰、灵力 150%/时辰），但不积累修为；与闭关一样会锁定其他行动，收功后即结算恢复量，离线也按时间累计。',
      '丹药改为按最大气血/灵力的百分比回复（如小还丹 30%、灰骨护脉散 44%），随境界提升仍然有效，不再因等级变高而变鸡肋；丹药数值与丹毒均按品阶分档，品阶越高越强、丹毒越少，传说丹药无毒。',
      '斗法不再单独选怪：迎战目标由地图地标的敌踪或核心守关带入，斗法页不再提供全局选怪抽屉。',
      '探幽探明到核心后，会直接出现「迎战核心」入口；点击迎战即结算暂存收获并转入守关战，不再重复弹出「探幽此地」。',
      '底部菜单移除「行动（探索/斗法）」分页，世界地图成为唯一入口；探索、事件链、情报、秘境改从地标进入。'
    ]
  },
  {
    date: '2026-06-05',
    title: '地标探幽与世界闭环',
    tag: '世界',
    summary: '世界地图改为「探幽」逐层深入玩法，斗法与秘境的战果直接回流地标。',
    items: [
      '当前地标新增「探幽」：每深入一层都会遇到采集、线索、奇遇或挫折，并抬高下一层风险，可随时「收手」把暂存收获落袋。',
      '探明到底层冲击核心：资源型地标即时贯通征服，敌踪型转为核心守关战，胜利后地标标记为已征服。',
      '原资源、线索、敌踪、整备四类行动并入探幽，按地标特性在深入过程中随机遇到；细项退居「高级行动」。',
      '斗法和秘境不再各自为政：在地标的战斗与秘境通关会推进该地标探明度并写回世界，胜利可直接征服核心。',
      '同一地标当日反复探幽收获递减，挫折只损失未结算的暂存收获，已落袋的安全。',
      '菜单调整：攻略移到左下角问号图标，详解入口收进攻略页。'
    ]
  },
  {
    date: '2026-06-05',
    title: '玩家公开面板上线',
    tag: '社交',
    summary: '右键道号可以查看自己或其他玩家的公开战斗面板。',
    items: [
      '新增公开面板接口，展示境界、战力、攻击、防御、气血、灵力和装备。',
      '聊天、排行榜、宗门成员等道号入口统一支持右键查看。',
      '装备格支持鼠标悬停查看品阶、等级、耐久、基础加成、词缀和描述。',
      '自己的道号也可以右键查看面板，对自己隐藏私聊、赠送和切磋操作。'
    ]
  },
  {
    date: '2026-06-05',
    title: '洞府目标刷新修复',
    tag: '体验',
    summary: '长期派遣领取后，洞府首页会正确刷新今日目标和支线牵引。',
    items: [
      '洞府首页加载时强制刷新角色和今日目标，避免缓存旧状态。',
      '派遣开始、领取或撤回后同步刷新目标缓存。',
      '解决领取长任务后回洞府仍看到旧支线的问题。'
    ]
  },
  {
    date: '2026-06-04',
    title: '世界地图迁移为地标模型',
    tag: '世界',
    summary: '世界页从区域选择升级为地标移动和当前位置行动。',
    items: [
      '新增地标、路线、当前位置和发现记录模型。',
      '世界行动按当前位置提供资源、线索、敌踪和整备入口。',
      '探索、事件链、秘境等系统开始跟随当前地标上下文。'
    ]
  },
  {
    date: '2026-06-04',
    title: '探索地点上下文修复',
    tag: '探索',
    summary: '探索和事件链更准确地使用当前地标，减少旧地点数据干扰。',
    items: [
      '修复事件链回退到旧地块的问题。',
      '按当前位置过滤事件链和探索推荐。',
      '优化洞府和探索页目标显示。'
    ]
  },
  {
    date: '近期',
    title: '核心循环完善',
    tag: '玩法',
    summary: '当前版本已经形成修炼、探索、斗法、背包、功法、副业、坊市、宗门和派遣闭环。',
    items: [
      '洞府提供今日目标、推荐行动、修炼和破境入口。',
      '背包支持丹药使用、装备穿戴、出售和一键换装。',
      '坊市支持现货、求购、我的挂单和价格信号。',
      '设施和长期派遣支持离线收益与材料补缺口。'
    ]
  }
]

const sectionTabs = computed(() => guideSections.map((section) => ({ key: section.key, label: section.title })))
const activeGuideSection = computed(() => guideSections.find((section) => section.key === activeSection.value) || guideSections[0])

const guideStats = [
  { icon: Sparkles, label: '主循环', value: '修炼 -> 行动 -> 整备' },
  { icon: Swords, label: '战斗成长', value: '装备 / 功法 / 境界' },
  { icon: PackageCheck, label: '资源流转', value: '背包 / 副业 / 坊市' },
  { icon: ShieldCheck, label: '长期收益', value: '设施 / 派遣 / 宗门' }
]

const quickLinks = [
  { icon: Compass, title: '不知道做什么', text: '先回洞府看推荐行动和今日目标。' },
  { icon: MapPinned, title: '缺材料', text: '先查图鉴真实来源，再去对应地标、秘境、副业或商店。' },
  { icon: Swords, title: '打不过', text: '检查气血灵力、装备耐久、功法槽位和丹药。' },
  { icon: Hammer, title: '背包满收益低', text: '把材料炼制、出售、求购或用于强化。' }
]
</script>

<template>
  <div class="view-container">
    <div class="guide-page">
      <section class="guide-hero">
        <div class="guide-hero__copy">
          <span class="text-label">修行手册</span>
          <h1>攻略与更新进度</h1>
          <p>这里汇总当前版本的核心玩法、每日流程、系统入口和最近更新内容。</p>
          <RouterLink class="guide-detail-link" to="/guide/details">
            <ScrollText :size="16" />
            <span>打开详细攻略索引</span>
            <ChevronRight :size="15" />
          </RouterLink>
          <RouterLink class="guide-detail-link" to="/codex">
            <PackageCheck :size="16" />
            <span>查看物品图鉴</span>
            <ChevronRight :size="15" />
          </RouterLink>
        </div>
        <Tabs v-model="activeMode" :tabs="modes" />
      </section>

      <template v-if="activeMode === 'guide'">
        <section class="guide-stat-grid">
          <article v-for="stat in guideStats" :key="stat.label" class="guide-stat-card">
            <component :is="stat.icon" :size="18" />
            <span>{{ stat.label }}</span>
            <strong>{{ stat.value }}</strong>
          </article>
        </section>

        <section class="guide-layout">
          <aside class="guide-index">
            <div class="guide-index__head">
              <BookOpen :size="18" />
              <span>攻略章节</span>
            </div>
            <button
              v-for="section in guideSections"
              :key="section.key"
              type="button"
              :class="{ active: activeSection === section.key }"
              @click="activeSection = section.key"
            >
              <strong>{{ section.title }}</strong>
              <small>{{ section.eyebrow }}</small>
            </button>
          </aside>

          <main class="guide-content">
            <section class="guide-section-card">
              <span class="text-label">{{ activeGuideSection.eyebrow }}</span>
              <h2>{{ activeGuideSection.title }}</h2>
              <p>{{ activeGuideSection.summary }}</p>
              <ol>
                <li v-for="point in activeGuideSection.points" :key="point">{{ point }}</li>
              </ol>
              <div v-if="activeGuideSection.details?.length" class="guide-deep-links">
                <RouterLink v-for="detail in activeGuideSection.details" :key="detail.to" :to="detail.to">
                  <span>{{ detail.label }}</span>
                  <ChevronRight :size="14" />
                </RouterLink>
              </div>
            </section>

            <section class="guide-quick-grid">
              <article v-for="link in quickLinks" :key="link.title" class="guide-tip-card">
                <component :is="link.icon" :size="18" />
                <strong>{{ link.title }}</strong>
                <span>{{ link.text }}</span>
              </article>
            </section>
          </main>
        </section>
      </template>

      <template v-else>
        <section class="update-layout">
          <div class="update-summary">
            <CalendarDays :size="20" />
            <div>
              <span class="text-label">更新进度</span>
              <strong>{{ updateEntries.length }} 条记录</strong>
              <small>按最近更新时间倒序展示，后续发版时在本页追加记录。</small>
            </div>
          </div>

          <div class="update-timeline">
            <article v-for="entry in updateEntries" :key="`${entry.date}-${entry.title}`" class="update-card">
              <div class="update-card__date">
                <History :size="16" />
                <span>{{ entry.date }}</span>
              </div>
              <div class="update-card__body">
                <div class="update-card__head">
                  <div>
                    <span class="tag tag-primary">{{ entry.tag }}</span>
                    <h2>{{ entry.title }}</h2>
                  </div>
                  <CheckCircle2 :size="18" />
                </div>
                <p>{{ entry.summary }}</p>
                <ul>
                  <li v-for="item in entry.items" :key="item">{{ item }}</li>
                </ul>
              </div>
            </article>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<style scoped>
.guide-page {
  display: grid;
  height: 100%;
  min-height: 0;
  overflow-y: auto;
  gap: 12px;
}

.guide-hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(280px, 360px);
  align-items: end;
  gap: 14px;
  padding: 14px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background:
    linear-gradient(135deg, color-mix(in srgb, var(--color-primary) 8%, transparent), transparent 58%),
    var(--color-surface-muted);
}

.guide-hero__copy {
  display: grid;
  gap: 5px;
  min-width: 0;
}

.guide-hero h1 {
  margin: 0;
  color: var(--color-text);
  font-size: 24px;
  line-height: 1.2;
}

.guide-hero p,
.guide-section-card p,
.update-card p {
  margin: 0;
  color: var(--color-muted);
  line-height: 1.6;
}

.guide-detail-link,
.guide-deep-links a {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  width: fit-content;
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
}

.guide-detail-link:hover,
.guide-deep-links a:hover {
  text-decoration: underline;
}

.guide-stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.guide-stat-card,
.guide-tip-card,
.guide-section-card,
.guide-index,
.update-summary,
.update-card__body {
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: var(--color-surface);
}

.guide-stat-card {
  display: grid;
  gap: 5px;
  min-width: 0;
  padding: 11px;
}

.guide-stat-card svg,
.guide-tip-card svg,
.guide-index__head svg,
.update-summary svg,
.update-card__date svg,
.update-card__head svg {
  color: var(--color-primary);
}

.guide-stat-card span,
.guide-tip-card span,
.update-summary small {
  color: var(--color-muted);
  font-size: 12px;
}

.guide-stat-card strong,
.guide-tip-card strong {
  color: var(--color-text);
  font-size: 14px;
  overflow-wrap: anywhere;
}

.guide-layout {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: 12px;
  min-height: 0;
}

.guide-index {
  display: grid;
  align-content: start;
  gap: 6px;
  padding: 10px;
}

.guide-index__head {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 4px 4px 8px;
  color: var(--color-text);
  font-weight: 600;
}

.guide-index button {
  display: grid;
  gap: 3px;
  width: 100%;
  padding: 9px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: transparent;
  color: var(--color-text);
  cursor: pointer;
  font: inherit;
  text-align: left;
}

.guide-index button:hover,
.guide-index button.active {
  border-color: color-mix(in srgb, var(--color-primary) 30%, var(--color-border));
  background: var(--color-primary-soft);
}

.guide-index small {
  color: var(--color-muted);
  font-size: 12px;
}

.guide-content {
  display: grid;
  align-content: start;
  gap: 12px;
  min-width: 0;
}

.guide-section-card {
  display: grid;
  gap: 10px;
  padding: 14px;
}

.guide-section-card h2,
.update-card h2 {
  margin: 0;
  color: var(--color-text);
}

.guide-section-card ol,
.update-card ul {
  display: grid;
  gap: 7px;
  margin: 0;
  padding-left: 20px;
  color: var(--color-text);
  line-height: 1.55;
}

.guide-deep-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 2px;
}

.guide-deep-links a {
  padding: 6px 8px;
  border: 1px solid color-mix(in srgb, var(--color-primary) 24%, var(--color-border));
  border-radius: 6px;
  background: var(--color-primary-soft);
}

.guide-quick-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.guide-tip-card {
  display: grid;
  gap: 6px;
  padding: 12px;
}

.update-layout {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr);
  gap: 12px;
  min-height: 0;
}

.update-summary {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  align-content: start;
  gap: 10px;
  padding: 12px;
}

.update-summary > div {
  display: grid;
  gap: 4px;
}

.update-summary strong {
  color: var(--color-text);
}

.update-timeline {
  display: grid;
  align-content: start;
  gap: 10px;
  min-height: 0;
  overflow: auto;
  padding-right: 2px;
}

.update-card {
  display: grid;
  grid-template-columns: 118px minmax(0, 1fr);
  gap: 10px;
}

.update-card__date {
  display: flex;
  align-items: start;
  gap: 6px;
  padding-top: 12px;
  color: var(--color-muted);
  font-size: 12px;
}

.update-card__body {
  display: grid;
  gap: 9px;
  padding: 12px;
}

.update-card__head {
  display: flex;
  align-items: start;
  justify-content: space-between;
  gap: 10px;
}

.update-card__head > div {
  display: grid;
  gap: 6px;
}

@media (max-width: 900px) {
  .guide-hero,
  .guide-layout,
  .update-layout,
  .update-card {
    grid-template-columns: 1fr;
  }

  .guide-stat-grid,
  .guide-quick-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .update-card__date {
    padding-top: 0;
  }
}

@media (max-width: 560px) {
  .guide-stat-grid,
  .guide-quick-grid {
    grid-template-columns: 1fr;
  }
}
</style>
