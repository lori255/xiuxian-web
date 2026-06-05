-- 统一旧探索/斗法/秘境泛入口：界面主入口回到世界地标，由世界再带入执行页。
UPDATE daily_task_template
SET route_target = '/world?intent=ENCOUNTER',
    recommendation_title = '处理世界敌踪',
    short_desc = '今日目标需要击破矿槽试剑影，先回世界地标处理敌踪或核心守关。'
WHERE task_code = 'DAILY_MINE_SWORD_TRIAL_SHADE';

UPDATE event_step_template
SET choices_json = REPLACE(
        REPLACE(
            REPLACE(
                REPLACE(
                    REPLACE(
                        CAST(choices_json AS CHAR),
                        '/battle?npc=3005&sourceType=EVENT_CHAIN&sourceName=遗迹剑鸣',
                        '/world?intent=ENCOUNTER'
                    ),
                    '/battle?npc=3004&sourceType=EVENT_CHAIN&sourceName=荒原兽踪',
                    '/world?intent=ENCOUNTER'
                ),
                '进入斗法准备',
                '回世界处理敌踪'
            ),
            '/secret-realm',
            '/world?intent=SECRET_REALM'
        ),
        '前往秘境页',
        '回世界深入核心'
    )
WHERE chain_code IN ('RUINS_SWORD_ECHO_CHAIN', 'WASTELAND_BEAST_HUNT', 'ASH_VAULT_CLUE', 'CORE_LIGHT_CLUE');
