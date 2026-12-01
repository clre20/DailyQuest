package clre20.dailyQuest.listener;

import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * 記住「玩家放置的方塊」，挖掉時不算任務。
 * 記號存在方塊所在區塊的 PDC（跟著區塊存檔），重開服、世界卸載後仍然有效；
 * 每格壓成一個 int（區塊內 x、z 與高度），每個區塊有數量上限，超過時忘記最舊的。
 */
public final class PlacedBlocks {

    private static final int[] EMPTY = new int[0];

    private final NamespacedKey key;
    private int limit;

    public PlacedBlocks(Plugin plugin, int limit) {
        this.key = new NamespacedKey(plugin, "placed");
        this.limit = limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }

    private static int pack(Block b) {
        // 區塊內 x、z 各 4 位元，高度從世界最低點起算 12 位元
        int y = (b.getY() - b.getWorld().getMinHeight()) & 0xFFF;
        return (y << 8) | ((b.getX() & 15) << 4) | (b.getZ() & 15);
    }

    private static int indexOf(int[] arr, int v) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == v) {
                return i;
            }
        }
        return -1;
    }

    public void add(Block b) {
        PersistentDataContainer pdc = b.getChunk().getPersistentDataContainer();
        int[] arr = pdc.getOrDefault(key, PersistentDataType.INTEGER_ARRAY, EMPTY);
        int v = pack(b);
        if (indexOf(arr, v) >= 0) {
            return;
        }
        int keep = Math.min(arr.length, Math.max(0, limit - 1));
        int[] out = new int[keep + 1];
        // 超過上限時丟掉最前面（最舊）的
        System.arraycopy(arr, arr.length - keep, out, 0, keep);
        out[keep] = v;
        pdc.set(key, PersistentDataType.INTEGER_ARRAY, out);
    }

    /** 方塊被挖掉（或移走）：回傳它是否為玩家放置的，並移除紀錄。 */
    public boolean remove(Block b) {
        PersistentDataContainer pdc = b.getChunk().getPersistentDataContainer();
        int[] arr = pdc.get(key, PersistentDataType.INTEGER_ARRAY);
        if (arr == null) {
            return false;
        }
        int i = indexOf(arr, pack(b));
        if (i < 0) {
            return false;
        }
        if (arr.length == 1) {
            pdc.remove(key);
            return true;
        }
        int[] out = new int[arr.length - 1];
        System.arraycopy(arr, 0, out, 0, i);
        System.arraycopy(arr, i + 1, out, i, arr.length - i - 1);
        pdc.set(key, PersistentDataType.INTEGER_ARRAY, out);
        return true;
    }
}
