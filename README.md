# DailyQuest

DailyQuest 是 Paper 26.x 的每日任務插件。玩家每天從自己所在階級的任務池抽到 10 個任務，一天完成 5 個就能在「蓋章地圖」蓋一個章，同時累積連勝。地圖蓋滿就升到下一階，從新手一路到造物者；連勝中斷可以用補簽券接回。所有操作都在箱子選單用左鍵完成，數值全部可以在設定檔修改。


> **版本檢查提示**：若伺服器有安裝 [HttpHub](https://github.com/clre20/HttpHub)，本插件自動由 HttpHub 集中處理版本檢查與管理員登入通知，避免各插件自開連線與背景執行緒。

## 功能特性

- **每日任務**
  - 每天依權重抽出 10 個不重複的任務（數量可設定），台灣時間 00:00 重置（時區與時間可設定）
  - 每天 5 次重抽，一次換一個任務，換成同一階的其他任務；當天出現過或完成過的任務不會再抽到
  - 35 種任務類型：挖掘、放置、收成、擊殺、合成、熔煉、釣魚、繁殖、馴服、剪毛、擠奶、交易、附魔、鐵砧、鍛造、釀造、吃喝、拾取、射箭、投擲、經驗、升級、跳躍、睡覺、突襲、行走、衝刺、游泳、攀爬、搭船、礦車、騎乘、鞘翅、在線時間，以及自訂事件（`CUSTOM`）
  - 自訂事件任務：`targets` 寫事件名稱（小寫英數、`_`、`.`、`-`），由其他插件或 Skript 執行 `/dq admin progress <玩家> <事件> [數量]` 推進；後台執行時不回訊息
  - 目標可以寫材質、生物或標籤（例如 `#minecraft:logs`）
- **兩條獎勵路線**
  - 進度路線（蓋章地圖）：10 個階級，新手 20 格、每階多 5 格，每一格都能設獎勵，最後一格就是這一階的「底」；蓋滿自動升階，最後一階蓋滿後停住，加入新階級會自動接續
  - 連勝路線：預設 50 格，可設每隔幾天的固定獎勵與指定天數獎勵，走到底後可選擇重新開始或停住；也可以設成每月 1 號從第 1 格重新開始（`reset: MONTHLY`）
- **補簽券**
  - 只是數字，沒有實體物品，不會被複製或交易
  - 連勝中斷時登入提示，玩家自己到連勝路線左鍵補簽；可補天數、補簽期限都可設定
- **獎勵**
  - 錢（Vault，例如 TheosisEconomy）、第二貨幣（ExcellentEconomy，預設企鵝幣 `penguin`）、補簽券、物品（支援 NBT／元件字串）、後台指令，可以混搭
  - 背包滿時物品進入待領取清單，不會掉在地上
  - 當天全部完成、每次蓋章、地圖格子、升階、連勝里程碑都可以設獎勵
- **防刷**
  - 自己放置的方塊、石頭生成器產生的方塊再挖掉不算；記號存在區塊資料裡，重開服後仍有效，被活塞推走也會跟著移動（每個區塊上限 `anti-abuse.placed-blocks-per-chunk`）
  - 生怪磚、生怪蛋生出的生物不算；自己丟出的物品撿起不算；創造模式不算
  - 可指定不計算進度的世界
- **效能**
  - 事件第一行先檢查「有沒有線上玩家有這種任務」，沒有就直接返回
  - 距離與在線時間用統計值定時取樣，不監聽玩家移動
  - 記憶體快取＋髒資料標記，定時批次寫入，單一 I/O 執行緒；SQLite（預設）、MySQL 或 YAML 可選；換類型後啟動時自動把舊資料搬過去
  - 寫入失敗時在同一條執行緒上重試（約 1 分鐘內 5 次，存檔順序不變），已領取的獎勵不會因為一次寫入失敗變回可領；MySQL 斷線時會立即重新連線
- **管理選單**
  - `/dq admin` 開啟線上玩家列表，左鍵頭顱進入該玩家的面板
  - 面板可切換階級、用 -10／-1／+1／+10 按鈕調整章數、連勝、補簽券，重新抽今天的任務、直接完成任務
  - `/dq admin <玩家>` 可管理離線玩家，修改直接寫入存檔；每次點擊都重新檢查權限
  - 文字指令保留給後台與指令方塊
- **其他**
  - PlaceholderAPI 變數、ActionBar 進度、音效
  - 開服與 `/dq version` 檢查 GitHub Releases 更新，結果快取 10 分鐘

## 指令與權限

| 指令 | 說明 | 執行者 | 權限 | 預設 |
|---|---|---|---|---|
| `/dq` | 開啟每日任務選單 | 玩家 | `dailyquest.use` | 所有人 |
| `/dq map` | 開啟蓋章地圖 | 玩家 | `dailyquest.use` | 所有人 |
| `/dq streak` | 開啟連勝路線（補簽在這裡） | 玩家 | `dailyquest.use` | 所有人 |
| `/dq help` | 指令說明 | 玩家／後台 | `dailyquest.help` | 所有人 |
| `/dq version` | 檢查更新；有新版時登入 3 秒後提醒 | 玩家／後台 | `dailyquest.version` | OP |
| `/dq reload` | 重新讀取所有設定檔 | 玩家／後台 | `dailyquest.admin.reload` | OP |
| `/dq admin` | 開啟管理選單（線上玩家列表） | 玩家 | `dailyquest.admin.manage` | OP |
| `/dq admin <玩家>` | 開啟某位玩家的管理面板（可離線） | 玩家 | `dailyquest.admin.manage` | OP |
| `/dq admin help` | 顯示完整文字管理指令 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin info <玩家>` | 查看玩家資料 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin reset <玩家>` | 重新抽今天的任務 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin complete <玩家> <第幾個>` | 直接完成任務 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin settier <玩家> <階級ID>` | 設定階級 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin setstamps <玩家> <數量>` | 設定本階章數 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin setstreak <玩家> <天數>` | 設定連勝 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin ticket <give\|take\|set> <玩家> <數量>` | 補簽券 | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin progress <玩家> <事件> [數量]` | 推進自訂事件（CUSTOM）任務（線上玩家） | 玩家／後台 | `dailyquest.admin.manage` | OP |
| `/dq admin itemstring` | 取得手上物品的獎勵字串 | 玩家 | `dailyquest.admin.manage` | OP |

> `/dq` 是 `/dailyquest` 的別名。`dailyquest.admin` 包含所有權限。離線玩家也能用 `info`、`settier`、`setstamps`、`setstreak`、`ticket`（必須曾經進過伺服器）。

## 使用範例

### 1. 把有附魔的物品設成獎勵

```bash
# 手拿物品後輸入，點擊聊天室的字串即可複製
/dq admin itemstring
```

把複製的字串貼到 `tiers.yml`、`streak.yml` 或 `rewards.yml` 的 `items`：

```yaml
items:
  - item: 'minecraft:diamond_sword[enchantments={levels:{"minecraft:sharpness":5}}]'
    amount: 1
```

### 2. 新增一個任務

在 `tasks.yml` 的階級底下加入：

```yaml
novice:
  copper:
    type: BREAK_BLOCK
    targets: ['#minecraft:copper_ores']
    amount: 16
    display: '&f挖掘 %amount% 個銅礦'
    icon: COPPER_ORE
    reward:
      money: 30
```

```bash
/dq reload
```

### 3. 從商店發補簽券

```bash
/dq admin ticket give Steve 1
```

## 設定檔

| 檔案 | 內容 |
|---|---|
| `config.yml` | 每日任務數、重抽次數、蓋章門檻、時區、補簽規則、防刷、經濟、儲存方式、選單外觀、更新檢查（自動補齊） |
| `messages.yml` | 所有文字（繁體中文，自動補齊） |
| `tiers.yml` | 階級、格數、各格獎勵、該階任務預設獎勵、該階蓋章門檻（`stamp-threshold`，沒寫用 config.yml 的值） |
| `streak.yml` | 連勝路線長度、每月重新開始（`reset`）、走到底後的行為、里程碑獎勵 |
| `rewards.yml` | 當天全部完成、每次蓋章的獎勵 |
| `tasks.yml` | 各階級的任務池 |
| `tasks/` | 任務池也可以分檔放在這個資料夾（可再分子資料夾，例如 `tasks/novice/挖礦.yml`），格式跟 `tasks.yml` 一樣，所有檔案會合併；同一個任務 ID 重複時，排在後面的檔案為準。有這個資料夾時就不會再產生預設的 `tasks.yml` |

`config.yml` 主要區段：

| 區段 | 說明 |
|---|---|
| `daily` | 時區、每日重置時間、每日任務數、重抽次數、蓋章門檻、自動領獎、升階廣播 |
| `makeup` | 補簽規則：最多補幾天、中斷後幾天內可補、補上的天數是否算連勝、登入提示 |
| `anti-abuse` | 防刷：創造模式、自己放的方塊、生怪磚與生怪蛋的生物、自己丟出的物品不算進度 |
| `disabled-worlds` | 不計算任務進度的世界 |
| `progress` | 距離與在線時間的取樣間隔、ActionBar 顯示、各種音效 |
| `economy` | Vault 與第二貨幣（ExcellentEconomy 或後台指令） |
| `pending-items` | 背包滿時待領取物品的上限 |
| `storage` | `sqlite`、`mysql` 或 `yaml`（改了要重開服，換類型時自動搬資料）、定時存檔、清除不活躍玩家 |
| `gui` | 選單填充物品、防連點間隔、格子物品 |
| `update-checker` | `check-on-startup` 啟動時檢查更新、`notify-on-join` 管理員登入提醒 |

## PlaceholderAPI

| 變數 | 說明 |
|---|---|
| `%dailyquest_tier%` | 階級名稱 |
| `%dailyquest_tier_id%`／`%dailyquest_tier_index%` | 階級 ID／第幾階 |
| `%dailyquest_stamps%`／`%dailyquest_stamps_required%` | 本階章數／需要章數 |
| `%dailyquest_streak%`／`%dailyquest_best_streak%` | 連勝／最高連勝 |
| `%dailyquest_completed%`／`%dailyquest_total%` | 今日完成數／任務數 |
| `%dailyquest_stamp_threshold%` | 今天完成幾個任務就能蓋章（依目前階級） |
| `%dailyquest_rerolls_left%` | 剩餘重抽 |
| `%dailyquest_tickets%` | 補簽券 |
| `%dailyquest_stamped_today%` | 今天是否已蓋章 |
| `%dailyquest_streak_broken%`／`%dailyquest_patch_cost%` | 連勝是否中斷可補／補簽需要張數 |

## 需求

- Paper 26.1 以上、Java 25
- 選用：Vault＋經濟插件、ExcellentEconomy、PlaceholderAPI

---

# DailyQuest

DailyQuest is a daily quest plugin for Paper 26.x. Every day each player draws 10 quests from their tier's quest pool; finishing 5 in a day stamps one square on the "stamp map" and adds to their streak. A full map moves the player up a tier, from Novice all the way to Creator, and a broken streak can be recovered with make-up tickets. Everything is done with left clicks in chest menus, and every value can be changed in the config files.

> **Update Checker**: When [HttpHub](https://github.com/clre20/HttpHub) is installed, update checks and admin join notices are handled centrally by HttpHub, so each plugin doesn't open its own connections and background threads.

## Features

- **Daily quests**
  - 10 unique quests drawn by weight every day (count configurable), reset at 00:00 Taiwan time (time zone and time configurable)
  - 5 re-rolls a day, each swapping one quest for another from the same tier; quests already shown or completed that day won't come back
  - 35 quest types: mine, place, harvest, kill, craft, smelt, fish, breed, tame, shear, milk, trade, enchant, anvil, smithing, brew, eat/drink, pick up, shoot, throw, experience, level up, jump, sleep, raid, walk, sprint, swim, climb, boat, minecart, ride, elytra, play time and custom events (`CUSTOM`)
  - Custom event quests: put event names in `targets` (lowercase letters, digits, `_`, `.`, `-`); other plugins or Skript advance them with `/dq admin progress <player> <event> [amount]` (silent when run from console)
  - Targets can be materials, mobs or tags (e.g. `#minecraft:logs`)
- **Two reward paths**
  - Progress path (stamp map): 10 tiers, 20 squares for Novice and 5 more per tier; every square can have a reward, and the last square is the tier's finale. A full map moves you up automatically; the last tier stops when full, and newly added tiers continue on from it
  - Streak path: 50 squares by default, with rewards every N days and on specific days; at the end it can restart or stop
- **Make-up tickets**
  - Just a number, not an item, so they can't be duplicated or traded
  - Players are told on login when their streak breaks and use a ticket themselves on the streak path with a left click; how many days can be made up and the deadline are configurable
- **Rewards**
  - Money (Vault, e.g. TheosisEconomy), a second currency (ExcellentEconomy, penguin coins `penguin` by default), make-up tickets, items (NBT / component strings) and console commands, in any mix
  - If the inventory is full, items go to a pending list instead of dropping on the ground
  - Rewards for finishing every quest of the day, for each stamp, for map squares, for tier-ups and for streak milestones
- **Anti-farming**
  - Blocks you placed yourself or blocks from stone generators don't count when mined; the marks are stored in the chunk data, so they survive restarts and move with blocks pushed by pistons (per-chunk cap `anti-abuse.placed-blocks-per-chunk`)
  - Mobs from spawners or spawn eggs don't count; picking up items you dropped doesn't count; creative mode doesn't count
  - Worlds can be excluded from progress
- **Performance**
  - Every event first checks whether any online player has that quest type, and returns right away if not
  - Distance and play time are sampled from statistics on a timer; there's no movement listener
  - In-memory cache with dirty flags, written in batches on one I/O thread; SQLite (default), MySQL or YAML, and data is moved automatically when you switch
  - Failed writes are retried on the same thread (5 times within about a minute, keeping save order), so a single failed write can't make claimed rewards claimable again; a dropped MySQL connection is re-established right away
- **Admin menu**
  - `/dq admin` opens a list of online players; left-click a head to open that player's panel
  - The panel switches tiers, adjusts stamps, streak and tickets with -10 / -1 / +1 / +10 buttons, re-rolls today's quests and completes quests
  - `/dq admin <player>` manages offline players and writes straight to their data; permissions are re-checked on every click
  - Text commands remain for the console and command blocks
- **Other**
  - PlaceholderAPI placeholders, action bar progress and sounds
  - Checks GitHub Releases for updates on startup and with `/dq version`, cached for 10 minutes

## Commands & Permissions

| Command | Description | Executor | Permission Node | Default |
|---|---|---|---|---|
| `/dq` | Open the daily quest menu | Player | `dailyquest.use` | Everyone |
| `/dq map` | Open the stamp map | Player | `dailyquest.use` | Everyone |
| `/dq streak` | Open the streak path (make-up tickets are used here) | Player | `dailyquest.use` | Everyone |
| `/dq help` | Command help | Player / Console | `dailyquest.help` | Everyone |
| `/dq version` | Check for updates; admins get a notice 3 seconds after joining when one is out | Player / Console | `dailyquest.version` | OP |
| `/dq reload` | Reload every config file | Player / Console | `dailyquest.admin.reload` | OP |
| `/dq admin` | Open the admin menu (online players) | Player | `dailyquest.admin.manage` | OP |
| `/dq admin <player>` | Open a player's admin panel (offline too) | Player | `dailyquest.admin.manage` | OP |
| `/dq admin help` | Show all text admin commands | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin info <player>` | Show player data | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin reset <player>` | Re-roll today's quests | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin complete <player> <number>` | Complete a quest | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin settier <player> <tier ID>` | Set the tier | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin setstamps <player> <amount>` | Set stamps in the current tier | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin setstreak <player> <days>` | Set the streak | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin ticket <give\|take\|set> <player> <amount>` | Make-up tickets | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin progress <player> <event> [amount]` | Advance custom event (CUSTOM) quests (online players) | Player / Console | `dailyquest.admin.manage` | OP |
| `/dq admin itemstring` | Get the reward string of the item in your hand | Player | `dailyquest.admin.manage` | OP |

> `/dq` is an alias of `/dailyquest`. `dailyquest.admin` includes every permission. Offline players work with `info`, `settier`, `setstamps`, `setstreak` and `ticket` (they must have joined before).

## Usage Examples

### 1. Use an enchanted item as a reward

```bash
# Hold the item and run this; click the string in chat to copy it
/dq admin itemstring
```

Paste the copied string into `items` in `tiers.yml`, `streak.yml` or `rewards.yml`:

```yaml
items:
  - item: 'minecraft:diamond_sword[enchantments={levels:{"minecraft:sharpness":5}}]'
    amount: 1
```

### 2. Add a quest

Add this under a tier in `tasks.yml`:

```yaml
novice:
  copper:
    type: BREAK_BLOCK
    targets: ['#minecraft:copper_ores']
    amount: 16
    display: '&fMine %amount% copper ore'
    icon: COPPER_ORE
    reward:
      money: 30
```

```bash
/dq reload
```

### 3. Give make-up tickets from a shop

```bash
/dq admin ticket give Steve 1
```

## Configuration

| File | Contents |
|---|---|
| `config.yml` | Daily quest count, re-rolls, stamp threshold, time zone, make-up rules, anti-farming, economy, storage, menu look, update checks (auto-filled) |
| `messages.yml` | All text (Traditional Chinese, auto-filled) |
| `tiers.yml` | Tiers, square counts, square rewards, default quest rewards per tier, per-tier stamp threshold (`stamp-threshold`, falls back to config.yml) |
| `streak.yml` | Streak path length, monthly restart (`reset`), what happens at the end, milestone rewards |
| `rewards.yml` | Rewards for finishing every quest of the day and for each stamp |
| `tasks.yml` | Quest pools per tier |
| `tasks/` | Quest pools can also be split into files in this folder (subfolders allowed, e.g. `tasks/novice/mining.yml`), same format as `tasks.yml`; all files are merged, and when a quest ID repeats the later file wins. When this folder exists, no default `tasks.yml` is created |

Main sections of `config.yml`:

| Section | Description |
|---|---|
| `daily` | Time zone, daily reset time, quests per day, re-rolls, stamp threshold, auto-claim, tier-up broadcast |
| `makeup` | Make-up rules: max days, how long after a break you can still make up, whether made-up days count toward the streak, login notice |
| `anti-abuse` | Anti-farming: creative mode, your own placed blocks, spawner and spawn-egg mobs, and your own thrown items don't count |
| `disabled-worlds` | Worlds where quest progress doesn't count |
| `progress` | Sampling interval for distance and play-time quests, ActionBar display, sounds |
| `economy` | Vault and a second currency (ExcellentEconomy or a console command) |
| `pending-items` | Cap on items waiting to be claimed when the inventory is full |
| `storage` | `sqlite`, `mysql` or `yaml` (needs a restart; data is moved when switching), autosave, purge inactive players |
| `gui` | Menu filler item, click cooldown, square items |
| `update-checker` | `check-on-startup` checks for updates on start, `notify-on-join` notifies admins on join |

## PlaceholderAPI

| Placeholder | Description |
|---|---|
| `%dailyquest_tier%` | Tier name |
| `%dailyquest_tier_id%` / `%dailyquest_tier_index%` | Tier ID / tier number |
| `%dailyquest_stamps%` / `%dailyquest_stamps_required%` | Stamps in this tier / stamps needed |
| `%dailyquest_streak%` / `%dailyquest_best_streak%` | Streak / best streak |
| `%dailyquest_stamp_threshold%` | Quests needed to stamp today (depends on the current tier) |
| `%dailyquest_completed%` / `%dailyquest_total%` | Quests completed today / quest count |
| `%dailyquest_rerolls_left%` | Re-rolls left |
| `%dailyquest_tickets%` | Make-up tickets |
| `%dailyquest_stamped_today%` | Whether today is stamped |
| `%dailyquest_streak_broken%` / `%dailyquest_patch_cost%` | Whether the streak is broken and can be made up / tickets needed |

## Requirements

- Paper 26.1+ and Java 25
- Optional: Vault with an economy plugin, ExcellentEconomy, PlaceholderAPI
