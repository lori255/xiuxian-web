# 五期详细设计:赛季运营件(拍卖行 · 图鉴 · 宗门论剑 · 排位)

日期:2026-06-12
前置依赖:拍卖行/图鉴无前置;宗门论剑依赖一期引擎;各件独立发版,按本文顺序为优先级
上游文档:《玩法扩展总体规划》

## A. 拍卖行(优先级 1)

### 目标

每周一次的全服事件 + 第二大灵石回收器。英式拍卖,出价实时广播聊天频道,制造小社区围观话题。

### 数据模型

```sql
CREATE TABLE auction_lot (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  week_key VARCHAR(16) NOT NULL,
  item_template_id BIGINT NOT NULL, quantity INT NOT NULL,
  start_price INT NOT NULL,
  current_bid INT NULL, current_bidder_id BIGINT NULL,
  preview_at DATETIME NOT NULL,         -- 提前 48h 展示
  ends_at DATETIME NOT NULL,            -- 周日 20:00(服务器展示时区),延时见规则
  status VARCHAR(16) NOT NULL,          -- PREVIEW/BIDDING/SETTLED/PASSED
  settled_at DATETIME
);
CREATE TABLE auction_bid_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  lot_id BIGINT NOT NULL, player_id BIGINT NOT NULL,
  bid_amount INT NOT NULL, created_at DATETIME, INDEX idx_lot (lot_id)
);
CREATE TABLE auction_pool_item (        -- 拍品池(后台配置)
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  item_template_id BIGINT NOT NULL, quantity INT NOT NULL,
  start_price INT NOT NULL, weight INT NOT NULL DEFAULT 100,
  min_realm VARCHAR(32) NULL, enabled TINYINT DEFAULT 1
);
```

### 规则

- 每周五 20:00 从拍品池按权重抽 3~5 件(`auction.weekly_lot_count`)进入 48h 展示,周日 20:00 截拍;
- 出价 ≥ 当前价 × 1.05(向上取整);出价即冻结灵石,被超价立即解冻退回;
- **防狙击**:截拍前 5 分钟内有人出价,截止时间顺延 5 分钟(可多次,最长顺延 30 分钟);
- 每次出价广播聊天大厅("XX 以 8400 灵石竞得领先《九转丹炉残方》!")+ 截拍结果写世界纪事;
- 成交灵石直接销毁(回收);流拍(无人出价)回池下周重抽;
- 拍品池首批:高阶灵纹礼包、稀有配方、限定称号道具、易兽丹礼盒、强化材料大包——以"加速但不独占"为原则,**不上架法宝主材**(主材必须打周本,保住核心循环)。

### API/前端/配置

`GET /api/auction/current`、`POST /api/auction/bid`;前端坊市页新增"拍卖"标签页(倒计时、出价记录滚动、领先者高亮)。配置:`auction.weekly_lot_count=4`、`auction.bid_step_percent=5`、`auction.anti_snipe_minutes=5`、`auction.anti_snipe_cap_minutes=30`。出价接口加分布式锁与冻结余额校验。

### 验收

并发出价不超卖不重复冻结;延时规则边界正确(UTC 口径测试);流拍回池;广播与纪事可见;player_guide 更新坊市章节。

工作量:后端 4~5 人日,前端 2~3 人日。

## B. 图鉴·万物志(优先级 2)

### 目标

收集型长线目标,把既有内容(物品/事件链/秘境/地标)与新内容(灵宠)纳入统一收集度,给完成型玩家"清单"。

### 数据模型

```sql
CREATE TABLE player_codex_entry (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  player_id BIGINT NOT NULL,
  codex_type VARCHAR(24) NOT NULL,   -- ITEM/PET/EVENT_CHAIN/SECRET_REALM/MAP_NODE
  ref_code VARCHAR(64) NOT NULL,     -- 对应模板 code
  unlocked_at DATETIME,
  UNIQUE KEY uk_player_entry (player_id, codex_type, ref_code)
);
```

### 规则

- 解锁埋点全部挂在已有事件位:首次获得物品(奖励发放服务)、收服灵宠、事件链 COMPLETED、秘境首通、地标探明全层——与成就系统 `recordAction` 同位置,新增一行调用,不另起事件体系;
- 完成度奖励走现有成就+称号框架(新增成就类型 CODEX):每类 30%/60%/100% 三档,奖励灵石+称号(如"博物君子",全属性 +1 级别的小数值);
- 图鉴页按类分栏,未解锁条目显示剪影与获取提示(提示文案来自 `source_text` 既有字段)——图鉴本身就是新手攻略;
- 存量玩家回填:上线时跑一次性回填任务(从背包/成就/首通记录反推已解锁条目),避免老玩家从零开始的挫败。

### API/前端

`GET /api/codex/overview`、`GET /api/codex/{type}`;整备区新增"万物志"页。

### 验收

五类埋点全部触发解锁;回填任务幂等;完成度成就正确发放;不产生明显查询热点(overview 做按玩家缓存)。

工作量:后端 3~4 人日,前端 2~3 人日。

## C. 宗门论剑 3v3(优先级 3)

### 目标

宗门间的双周赛事,多人引擎的第二个消费场景;放在周本稳定运行之后上线,避免多人玩法同期分流。

### 规则

- 每两周一届:报名周(宗主/长老提交 3 人名单 + 职责,可含 1 傀儡位)→ 比赛周(系统按宗门积分蛇形配对,每届每宗 1~3 场);
- 战斗:3v3 同场共战房,双方真人各自出招、缺席者傀儡代打;比赛窗口由双方约定(沿用周本约战窗口组件),超 48h 未约定则系统指定时间、双方全傀儡结算(保证赛程不卡死);
- 胜场积分入宗门赛季榜;奖励:宗门资金 + 参赛成员称号 + 灵石;赛果与 MVP(伤害/承伤/治疗三维加权)写世界纪事;
- 数据模型:`sect_duel_season`、`sect_duel_match`(双方名单/约定时间/房间id/结果)、复用 raid_team_member 的职责枚举。

### 验收

配对、约定、超时全傀儡结算、积分与发奖正确;与周本共用引擎无回归。

工作量:后端 5~6 人日,前端 3 人日(大量复用周本组件)。

## D. 斗法排位(优先级最低,可延后或裁撤)

### 启动门槛

**周活跃玩家 ≥ 20 时才立项**;不足时以轻量替代方案"切磋积分月榜"满足攀比需求:现有切磋胜场计分(胜 +3/负 +1),月榜前三发称号,纯统计无新战斗功能,后端 1~2 人日。

### 正式版规则(达到门槛后)

- 异步天梯:每日 5 次排位挑战,匹配名次相邻 ±3 的对手,打其离线快照(切磋离线应战链路);胜则交换名次;
- 赛季 10 周(与法宝成型周期对齐),结算发限定称号 + 灵纹辅料;
- 防守方无损失(不通知失败细节,只通知名次变动),避免小社区结仇;
- 灵宠不入场(四期红线);数据模型:`ladder_rank`(player_id, rank, season_key)+ 挑战流水。

工作量:后端 4~5 人日,前端 2 人日——在门槛达成前不投入。

## 各件验收共同项

每件上线:实跑迁移与应用验证;数值入 game_config 并接入 GM 后台;player_guide 同步更新;上线公告走世界纪事。
