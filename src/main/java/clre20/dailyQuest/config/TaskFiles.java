package clre20.dailyQuest.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * 讀取任務池：tasks.yml 加上 tasks/ 資料夾（含子資料夾）裡所有 .yml，合併成一份。
 * <p>每個檔案的格式跟 tasks.yml 一樣（頂層是階級 ID）。同一階級出現在多個檔案就合併；
 * 同一任務 ID 重複時，後讀的覆蓋先讀的（tasks.yml 最先讀，資料夾依路徑排序）。
 * 資料夾裡的檔案不會自動補值，也不會產生預設內容；只讀 tasks/ 內部的一般檔案，不跟隨符號連結。</p>
 */
public final class TaskFiles {

    public static final String FOLDER = "tasks";
    private static final int MAX_FILES = 1000;
    private static final int MAX_DEPTH = 8;

    private TaskFiles() {
    }

    public static YamlConfiguration load(JavaPlugin plugin) {
        File folder = new File(plugin.getDataFolder(), FOLDER);
        File single = new File(plugin.getDataFolder(), "tasks.yml");
        YamlConfiguration merged = new YamlConfiguration();
        // 沒有資料夾時照舊：tasks.yml 不存在就產生預設檔；有資料夾時只在使用者自己留著 tasks.yml 時才讀
        if (!folder.isDirectory() || single.isFile()) {
            merge(plugin, merged, YamlFiles.loadUserFile(plugin, "tasks.yml"), "tasks.yml");
        }
        if (!folder.isDirectory()) {
            return merged;
        }
        Path root;
        try {
            root = folder.toPath().toRealPath();
        } catch (IOException e) {
            plugin.getLogger().warning(ConsoleText.t("task-folder-unreadable", "reason", String.valueOf(e.getMessage())));
            return merged;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root, MAX_DEPTH, new FileVisitOption[0])) {
            walk.filter(p -> Files.isRegularFile(p, java.nio.file.LinkOption.NOFOLLOW_LINKS))
                    .filter(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".yml"))
                    .sorted()
                    .forEach(files::add);
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning(ConsoleText.t("task-folder-unreadable", "reason", String.valueOf(e.getMessage())));
        }
        if (files.size() > MAX_FILES) {
            plugin.getLogger().warning(ConsoleText.t("task-folder-too-many", "max", MAX_FILES));
            files = files.subList(0, MAX_FILES);
        }
        for (Path p : files) {
            String name = FOLDER + "/" + root.relativize(p).toString().replace(File.separatorChar, '/');
            try {
                // 再確認一次真實路徑仍在 tasks/ 裡（避免中途被換成連結）
                if (!p.toRealPath(java.nio.file.LinkOption.NOFOLLOW_LINKS).startsWith(root)) {
                    continue;
                }
                YamlConfiguration y = new YamlConfiguration();
                y.load(p.toFile());
                merge(plugin, merged, y, name);
            } catch (IOException | InvalidConfigurationException e) {
                plugin.getLogger().warning(ConsoleText.t("task-file-broken", "file", name, "reason", String.valueOf(e.getMessage())));
            }
        }
        return merged;
    }

    private static void copy(ConfigurationSection from, ConfigurationSection to) {
        for (String k : from.getKeys(false)) {
            ConfigurationSection child = from.getConfigurationSection(k);
            if (child != null) {
                copy(child, to.createSection(k));
            } else {
                to.set(k, from.get(k));
            }
        }
    }

    private static void merge(JavaPlugin plugin, YamlConfiguration into, YamlConfiguration from, String file) {
        for (String tier : from.getKeys(false)) {
            ConfigurationSection src = from.getConfigurationSection(tier);
            if (src == null) {
                continue;
            }
            ConfigurationSection dst = into.getConfigurationSection(tier);
            if (dst == null) {
                dst = into.createSection(tier);
            }
            for (String id : src.getKeys(false)) {
                if (dst.contains(id)) {
                    plugin.getLogger().warning(ConsoleText.t("task-duplicate", "file", file, "tier", tier, "id", id));
                    dst.set(id, null);
                }
                ConfigurationSection task = src.getConfigurationSection(id);
                if (task != null) {
                    copy(task, dst.createSection(id));
                }
            }
        }
    }
}
