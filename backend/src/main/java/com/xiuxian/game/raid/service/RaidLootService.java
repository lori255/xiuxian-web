package com.xiuxian.game.raid.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.natal.entity.PlayerNatalArtifact;
import com.xiuxian.game.natal.mapper.PlayerNatalArtifactMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.raid.entity.RaidLootPool;
import com.xiuxian.game.raid.entity.RaidLootRoll;
import com.xiuxian.game.raid.entity.RaidLootRollEntry;
import com.xiuxian.game.raid.entity.RaidRun;
import com.xiuxian.game.raid.entity.RaidTeamMember;
import com.xiuxian.game.raid.mapper.RaidLootPoolMapper;
import com.xiuxian.game.raid.mapper.RaidLootRollEntryMapper;
import com.xiuxian.game.raid.mapper.RaidLootRollMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 组队周本掉落与 roll 点。
 *
 * <p>通关后从 {@code raid_loot_pool} 按权重抽 1~2 件稀有品进入 roll 池，真人成员可需求 roll(1~100) 或放弃；
 * 48 小时（{@code raid.loot_roll_hours}）未表态视为放弃，全放弃则系统按主材缺口最大者分配（简化为随机成员）。
 * 傀儡不参与 roll。roll 结果写入聊天频道（欧非话题）。</p>
 *
 * <p>首通法宝胚：{@code natal.embryo_source=RAID} 时，队内尚无本命法宝且背包无胚的真人成员，通关各得 1 枚法宝胚。</p>
 */
@Service
public class RaidLootService {

    private static final String EMBRYO_CODE = "NATAL_EMBRYO";

    private final RaidLootPoolMapper lootPoolMapper;
    private final RaidLootRollMapper lootRollMapper;
    private final RaidLootRollEntryMapper lootRollEntryMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PlayerNatalArtifactMapper playerNatalArtifactMapper;
    private final PlayerMapper playerMapper;
    private final GameConfigService gameConfigService;
    private final ChatService chatService;

    public RaidLootService(
            RaidLootPoolMapper lootPoolMapper,
            RaidLootRollMapper lootRollMapper,
            RaidLootRollEntryMapper lootRollEntryMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            PlayerNatalArtifactMapper playerNatalArtifactMapper,
            PlayerMapper playerMapper,
            GameConfigService gameConfigService,
            ChatService chatService
    ) {
        this.lootPoolMapper = lootPoolMapper;
        this.lootRollMapper = lootRollMapper;
        this.lootRollEntryMapper = lootRollEntryMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.playerNatalArtifactMapper = playerNatalArtifactMapper;
        this.playerMapper = playerMapper;
        this.gameConfigService = gameConfigService;
        this.chatService = chatService;
    }

    /** 通关时为本次 run 生成 roll 点掉落（1~2 件，按权重抽样，真人成员各建一条表态记录）。 */
    @Transactional
    public void createRollsForRun(RaidRun run, List<RaidTeamMember> members) {
        List<RaidLootPool> pool = lootPoolMapper.selectList(new LambdaQueryWrapper<RaidLootPool>()
                .eq(RaidLootPool::getRaidCode, run.getRaidCode())
                .eq(RaidLootPool::getEnabled, 1));
        if (pool.isEmpty()) {
            return;
        }
        List<Long> humanMembers = members.stream()
                .filter(m -> !Integer.valueOf(1).equals(m.getIsPuppet()))
                .map(RaidTeamMember::getPlayerId)
                .toList();
        if (humanMembers.isEmpty()) {
            return;
        }
        int rollHours = Math.max(1, gameConfigService.intValue("raid.loot_roll_hours", 48));
        int drops = 1 + ThreadLocalRandom.current().nextInt(2); // 1~2 件
        for (int d = 0; d < drops; d++) {
            RaidLootPool picked = weightedPick(pool);
            if (picked == null) {
                continue;
            }
            RaidLootRoll roll = new RaidLootRoll();
            roll.setId(IdWorker.getId());
            roll.setRunId(run.getId());
            roll.setItemTemplateId(picked.getItemTemplateId());
            roll.setQuantity(Math.max(1, picked.getQuantity()));
            roll.setDeadline(LocalDateTime.now().plusHours(rollHours));
            roll.setSettled(0);
            lootRollMapper.insert(roll);
            for (Long pid : humanMembers) {
                RaidLootRollEntry entry = new RaidLootRollEntry();
                entry.setId(IdWorker.getId());
                entry.setRollId(roll.getId());
                entry.setPlayerId(pid);
                entry.setRollValue(null);
                entry.setPassed(0);
                lootRollEntryMapper.insert(entry);
            }
        }
    }

    /** 玩家对某条 roll 表态：需求 roll(1~100) 或放弃。 */
    @Transactional
    public RaidLootRoll roll(Long playerId, Long rollId, boolean pass) {
        RaidLootRoll roll = lootRollMapper.selectById(rollId);
        if (roll == null) {
            throw new BusinessException("掉落不存在");
        }
        if (Integer.valueOf(1).equals(roll.getSettled())) {
            throw new BusinessException("该掉落已分配");
        }
        RaidLootRollEntry entry = lootRollEntryMapper.selectOne(new LambdaQueryWrapper<RaidLootRollEntry>()
                .eq(RaidLootRollEntry::getRollId, rollId)
                .eq(RaidLootRollEntry::getPlayerId, playerId)
                .last("LIMIT 1"));
        if (entry == null) {
            throw new BusinessException("你无权对该掉落 roll 点");
        }
        if (entry.getRollValue() != null || Integer.valueOf(1).equals(entry.getPassed())) {
            throw new BusinessException("你已表态，不可更改");
        }
        if (pass) {
            entry.setPassed(1);
        } else {
            entry.setRollValue(1 + ThreadLocalRandom.current().nextInt(100));
        }
        lootRollEntryMapper.updateById(entry);
        // 全员表态后立即结算。
        maybeSettle(roll);
        return lootRollMapper.selectById(rollId);
    }

    /** 到期或全员表态后结算：取最高 roll 点者；全放弃则随机一名真人成员。 */
    @Transactional
    public void settleExpiredRolls() {
        List<RaidLootRoll> due = lootRollMapper.selectList(new LambdaQueryWrapper<RaidLootRoll>()
                .eq(RaidLootRoll::getSettled, 0)
                .le(RaidLootRoll::getDeadline, LocalDateTime.now()));
        for (RaidLootRoll roll : due) {
            settle(roll);
        }
    }

    private void maybeSettle(RaidLootRoll roll) {
        List<RaidLootRollEntry> entries = entries(roll.getId());
        boolean allResponded = entries.stream()
                .allMatch(e -> e.getRollValue() != null || Integer.valueOf(1).equals(e.getPassed()));
        if (allResponded) {
            settle(roll);
        }
    }

    private void settle(RaidLootRoll roll) {
        RaidLootRoll fresh = lootRollMapper.selectById(roll.getId());
        if (fresh == null || Integer.valueOf(1).equals(fresh.getSettled())) {
            return;
        }
        List<RaidLootRollEntry> entries = entries(roll.getId());
        RaidLootRollEntry winner = entries.stream()
                .filter(e -> e.getRollValue() != null)
                .max((a, b) -> Integer.compare(a.getRollValue(), b.getRollValue()))
                .orElse(null);
        Long winnerId;
        int winningRoll;
        if (winner != null) {
            winnerId = winner.getPlayerId();
            winningRoll = winner.getRollValue();
        } else {
            // 全放弃/全超时：随机一名真人成员保底。
            if (entries.isEmpty()) {
                fresh.setSettled(1);
                lootRollMapper.updateById(fresh);
                return;
            }
            winnerId = entries.get(ThreadLocalRandom.current().nextInt(entries.size())).getPlayerId();
            winningRoll = 0;
        }
        grantItem(winnerId, fresh.getItemTemplateId(), fresh.getQuantity());
        fresh.setAssignedPlayerId(winnerId);
        fresh.setSettled(1);
        lootRollMapper.updateById(fresh);

        Player winnerPlayer = playerMapper.selectById(winnerId);
        ItemTemplate item = itemTemplateMapper.selectById(fresh.getItemTemplateId());
        String nickname = winnerPlayer == null ? "某修士" : winnerPlayer.getNickname();
        String itemName = item == null ? "稀有战利品" : item.getName();
        chatService.broadcastSystem("【周本 roll 点】" + nickname + " 以 " + winningRoll
                + " 点拿下 " + itemName + " ×" + fresh.getQuantity()
                + (winningRoll == 0 ? "（无人需求，系统分配）" : "") + "！");
    }

    /** 首通法宝胚：natal.embryo_source=RAID 且玩家未认主、背包无胚时发放 1 枚。 */
    @Transactional
    public void grantFirstClearEmbryoIfEligible(Long playerId) {
        String source = gameConfigService.value("natal.embryo_source", "WORLD_BOSS");
        if (!"RAID".equalsIgnoreCase(source)) {
            return;
        }
        PlayerNatalArtifact owned = playerNatalArtifactMapper.selectById(playerId);
        if (owned != null) {
            return;
        }
        if (ownedQuantity(playerId, EMBRYO_CODE) > 0) {
            return;
        }
        grantItem(playerId, EMBRYO_CODE, 1);
    }

    public List<RaidLootRoll> rollsForRun(Long runId) {
        return lootRollMapper.selectList(new LambdaQueryWrapper<RaidLootRoll>()
                .eq(RaidLootRoll::getRunId, runId)
                .orderByAsc(RaidLootRoll::getId));
    }

    public List<RaidLootRollEntry> entries(Long rollId) {
        return lootRollEntryMapper.selectList(new LambdaQueryWrapper<RaidLootRollEntry>()
                .eq(RaidLootRollEntry::getRollId, rollId));
    }

    private RaidLootPool weightedPick(List<RaidLootPool> pool) {
        int total = pool.stream().mapToInt(p -> Math.max(1, p.getWeight())).sum();
        if (total <= 0) {
            return pool.get(0);
        }
        int r = ThreadLocalRandom.current().nextInt(total);
        int acc = 0;
        for (RaidLootPool p : pool) {
            acc += Math.max(1, p.getWeight());
            if (r < acc) {
                return p;
            }
        }
        return pool.get(pool.size() - 1);
    }

    private int ownedQuantity(Long playerId, String code) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code).last("LIMIT 1"));
        if (template == null) {
            return 0;
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, template.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        return owned == null || owned.getQuantity() == null ? 0 : owned.getQuantity();
    }

    private void grantItem(Long playerId, String code, int quantity) {
        if (quantity <= 0) {
            return;
        }
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code).last("LIMIT 1"));
        if (template == null) {
            return;
        }
        playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
    }

    private void grantItem(Long playerId, Long itemTemplateId, int quantity) {
        if (quantity <= 0 || itemTemplateId == null) {
            return;
        }
        playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, itemTemplateId, quantity, "BOUND");
    }
}
