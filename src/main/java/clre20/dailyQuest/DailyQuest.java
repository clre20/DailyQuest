package clre20.dailyQuest;

import clre20.dailyQuest.command.DqCommand;
import clre20.dailyQuest.config.Messages;
import clre20.dailyQuest.config.PluginConfig;
import clre20.dailyQuest.config.YamlFiles;
import clre20.dailyQuest.data.DataManager;
import clre20.dailyQuest.data.SqlStorage;
import clre20.dailyQuest.data.SqlStore;
import clre20.dailyQuest.data.Storage;
import clre20.dailyQuest.data.YamlStorage;
import clre20.dailyQuest.economy.Economies;
import clre20.dailyQuest.gui.AdminMenus;
import clre20.dailyQuest.gui.GuiListener;
import clre20.dailyQuest.gui.MenuHolder;
import clre20.dailyQuest.gui.Menus;
import clre20.dailyQuest.hook.PapiHook;
import clre20.dailyQuest.listener.PlacedBlocks;
import clre20.dailyQuest.listener.PlayerListener;
import clre20.dailyQuest.listener.ProgressListener;
import clre20.dailyQuest.quest.Definitions;
import clre20.dailyQuest.quest.QuestService;
import clre20.dailyQuest.quest.TaskType;
import clre20.dailyQuest.reward.RewardService;
import clre20.dailyQuest.update.UpdateChecker;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.UUID;
import java.util.logging.Level;

public final class DailyQuest extends JavaPlugin {

    private PluginConfig settings;
    private Messages messages;
    private Definitions defs;
    private Economies economies;
    private RewardService rewards;
    private DataManager data;
    private QuestService quest;
    private Menus menus;
    private AdminMenus adminMenus;
    private ProgressListener progressListener;
    private PlayerListener playerListener;
    private UpdateChecker updates;
    private Runnable papiUnregister;

    private BukkitTask tickTask;
    private BukkitTask autosaveTask;
    private BukkitTask sampleTask;

    @Override
    public void onEnable() {
        clre20.dailyQuest.config.ConsoleText.init(this);
        clre20.dailyQuest.data.SqlStore.setText(clre20.dailyQuest.config.ConsoleText::t);
        getDataFolder().mkdirs();
        loadFiles();

        Storage storage = createStorage();
        data = new DataManager(this, storage, TaskType.all().length);
        economies = new Economies(this, settings);
        rewards = new RewardService(this, economies, settings, messages);
        quest = new QuestService(data, rewards, settings, messages, defs);
        menus = new Menus(this, data, quest, rewards, settings, messages);
        adminMenus = new AdminMenus(this, menus);
        menus.setAdmin(adminMenus);
        progressListener = new ProgressListener(quest, new PlacedBlocks(this, settings.placedCacheSize), settings);
        playerListener = new PlayerListener(this);
        updates = new UpdateChecker(this, settings.updateRepository, messages);

        getServer().getPluginManager().registerEvents(progressListener, this);
        getServer().getPluginManager().registerEvents(playerListener, this);
        getServer().getPluginManager().registerEvents(new GuiListener(this, menus), this);

        PluginCommand cmd = getCommand("dailyquest");
        if (cmd != null) {
            DqCommand executor = new DqCommand(this);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                papiUnregister = PapiHook.register(this);
                if (papiUnregister != null) {
                    getLogger().info(clre20.dailyQuest.config.ConsoleText.t("papi-registered"));
                }
            } catch (LinkageError e) {
                getLogger().warning(clre20.dailyQuest.config.ConsoleText.t("papi-failed", "reason", e));
            }
        }

        scheduleTasks();
        if (settings.purgeInactiveDays > 0) {
            data.purge(quest.today() - settings.purgeInactiveDays);
        }
        // 重載插件（例如 /reload）時，替已在線的玩家讀取資料
        for (Player p : Bukkit.getOnlinePlayers()) {
            playerListener.load(p);
        }
        if (getServer().getPluginManager().isPluginEnabled("HttpHub") && clre20.httpHub.api.HttpHubAPI.isAvailable()) {
            if (settings.updateCheckOnStartup) clre20.httpHub.api.HttpHubAPI.registerUpdateCheck(this, "clre20/DailyQuest", getPluginMeta().getVersion(), "dailyquest.version", null);
        } else if (settings.updateCheckOnStartup && !settings.updateRepository.isEmpty()) {
            updates.logStartup();
        }
        getLogger().info(clre20.dailyQuest.config.ConsoleText.t("enabled", "tiers", defs.tiers.size(), "tasks", defs.taskCount(), "storage",
                settings.storageType));
    }

    @Override
    public void onDisable() {
        cancelTasks();
        // 關掉所有本插件的選單，避免關服或重載後還能操作
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof MenuHolder) {
                p.closeInventory();
            }
        }
        if (papiUnregister != null) {
            papiUnregister.run();
            papiUnregister = null;
        }
        if (updates != null) {
            updates.shutdown();
        }
        if (progressListener != null) {
            progressListener.clear();
        }
        if (data != null) {
            data.shutdown();
        }
    }

    // ------------------------------------------------------------ 設定

    /** 舊版的「補簽卷」是錯字，改成「補簽券」並寫回 messages.yml。 */
    private void fixTicketTypo(YamlConfiguration yaml) {
        String wrong = "\u88dc\u7c3d\u5377";
        String right = "\u88dc\u7c3d\u5238";
        boolean changed = false;
        for (String key : yaml.getKeys(true)) {
            if (yaml.isString(key)) {
                String v = yaml.getString(key, "");
                if (v.contains(wrong)) {
                    yaml.set(key, v.replace(wrong, right));
                    changed = true;
                }
            } else if (yaml.isList(key)) {
                java.util.List<String> list = yaml.getStringList(key);
                if (list.stream().anyMatch(s -> s.contains(wrong))) {
                    yaml.set(key, list.stream().map(s -> s.replace(wrong, right)).toList());
                    changed = true;
                }
            }
        }
        if (changed) {
            try {
                yaml.save(new java.io.File(getDataFolder(), "messages.yml"));
            } catch (java.io.IOException ignored) {
                // 寫不回去時這次仍使用修正後的文字
            }
        }
    }

    private void loadFiles() {
        settings = new PluginConfig(YamlFiles.loadMerged(this, "config.yml"), getLogger());
        org.bukkit.configuration.file.YamlConfiguration loadedMessages = YamlFiles.loadMerged(this, "messages.yml");
        fixTicketTypo(loadedMessages);
        clre20.dailyQuest.config.ConsoleText.bind(loadedMessages);
        messages = new Messages(loadedMessages, YamlFiles.loadDefaults(this, "messages.yml"));
        YamlConfiguration tiers = YamlFiles.loadUserFile(this, "tiers.yml");
        YamlConfiguration tasks = clre20.dailyQuest.config.TaskFiles.load(this);
        YamlConfiguration streak = YamlFiles.loadUserFile(this, "streak.yml");
        YamlConfiguration rewardsYml = YamlFiles.loadUserFile(this, "rewards.yml");
        defs = new Definitions(tiers, tasks, streak, rewardsYml, getLogger());
    }

    /** yaml、sqlite、mysql 對應的儲存方式（還沒初始化）。 */
    private Storage newStorage(String type) {
        if (type.equals("yaml")) {
            return new YamlStorage(getDataFolder().toPath(), settings.zone);
        }
        SqlStore.Settings s = SqlStore.Settings.load(this, settings.storageSection, "data.db", "dailyquest_")
                .withType(type.equals("mysql") ? SqlStore.Type.MYSQL : SqlStore.Type.SQLITE);
        return new SqlStorage(s);
    }

    /**
     * 開啟設定的儲存方式。上次用的方式（database-state.yml）與設定不同時，先把舊資料全部搬過來
     * （新的儲存是空的才搬，不會覆蓋或重複）。只在啟動時執行一次。
     */
    private Storage createStorage() {
        String type = settings.storageType;
        java.io.File stateFile = new java.io.File(getDataFolder(), "database-state.yml");
        YamlConfiguration state = YamlConfiguration.loadConfiguration(stateFile);
        String last = state.getString("type");
        if (last == null) {
            // 還沒有紀錄：依現有的資料判斷上次用哪一種
            if (new java.io.File(getDataFolder(), "data.db").isFile()) {
                last = "sqlite";
            } else {
                java.io.File[] files = new java.io.File(getDataFolder(), "data").listFiles((d, n) -> n.endsWith(".yml"));
                last = files != null && files.length > 0 ? "yaml" : type;
            }
        }
        Storage target = newStorage(type);
        try {
            target.init();
            if (!last.equals(type)) {
                migrate(last, type, target);
            }
            state.set("type", type);
            try {
                state.save(stateFile);
            } catch (java.io.IOException e) {
                getLogger().warning(clre20.dailyQuest.config.ConsoleText.t("db-state-failed", "reason", e.getMessage()));
            }
            return target;
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, clre20.dailyQuest.config.ConsoleText.t("storage-open-failed", "type", type), e);
            target.close();
        }
        YamlStorage y = new YamlStorage(getDataFolder().toPath(), settings.zone);
        try {
            y.init();
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, clre20.dailyQuest.config.ConsoleText.t("data-folder-failed"), e);
        }
        return y;
    }

    /** 把舊儲存方式的資料搬到新的（新的必須是空的）。 */
    private void migrate(String from, String to, Storage target) throws Exception {
        if (!target.isEmpty()) {
            getLogger().warning(clre20.dailyQuest.config.ConsoleText.t("storage-migrate-skip", "from", from, "to", to));
            return;
        }
        Storage source = newStorage(from);
        try {
            source.init();
            int[] n = {0};
            source.forEach((uuid, data, day) -> {
                target.save(uuid, data, day);
                n[0]++;
            });
            getLogger().info(clre20.dailyQuest.config.ConsoleText.t("storage-migrated", "count", n[0], "from", from, "to", to));
        } finally {
            source.close();
        }
    }

    /** /dq reload：重新讀取所有設定檔（儲存方式要重開服才會換）。 */
    public void reloadAll() {
        String oldStorage = settings.storageType;
        loadFiles();
        if (!oldStorage.equals(settings.storageType)) {
            getLogger().warning(clre20.dailyQuest.config.ConsoleText.t("storage-restart"));
        }
        economies.reload(settings);
        rewards.reload(settings, messages);
        quest.reload(settings, messages, defs);
        menus.reload(settings, messages);
        progressListener.reload(settings);
        updates.reload(settings.updateRepository, messages);
        // 關掉開著的選單，避免顯示舊內容
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof MenuHolder) {
                p.closeInventory();
            }
        }
        cancelTasks();
        scheduleTasks();
    }

    private void scheduleTasks() {
        tickTask = Bukkit.getScheduler().runTaskTimer(this, quest::tick, 20L, 20L);
        long save = settings.autosaveSeconds * 20L;
        autosaveTask = Bukkit.getScheduler().runTaskTimer(this, data::saveDirty, save, save);
        long sample = settings.sampleSeconds * 20L;
        sampleTask = Bukkit.getScheduler().runTaskTimer(this, this::sampleAll, sample, sample);
    }

    private void cancelTasks() {
        for (BukkitTask t : new BukkitTask[]{tickTask, autosaveTask, sampleTask}) {
            if (t != null) t.cancel();
        }
        tickTask = autosaveTask = sampleTask = null;
    }

    private void sampleAll() {
        if (quest.sampledPlayers().isEmpty()) return;
        for (UUID id : new ArrayList<>(quest.sampledPlayers())) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) quest.sample(p);
        }
    }

    // ------------------------------------------------------------ 存取

    public PluginConfig settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public DataManager data() {
        return data;
    }

    public QuestService quest() {
        return quest;
    }

    public Menus menus() {
        return menus;
    }

    public AdminMenus adminMenus() {
        return adminMenus;
    }

    public UpdateChecker updates() {
        return updates;
    }
}
