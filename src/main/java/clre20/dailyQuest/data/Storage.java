package clre20.dailyQuest.data;

import java.util.UUID;

/**
 * 玩家資料的儲存方式。所有方法都只在 I/O 執行緒（或關服時的主執行緒）呼叫，不需要額外同步。
 */
public interface Storage {

    void init() throws Exception;

    /** 讀取玩家資料；沒有資料回傳 null。 */
    String load(UUID uuid) throws Exception;

    void save(UUID uuid, String data, long lastSeenDay) throws Exception;

    /** 刪除最後上線日早於 beforeDay 的玩家資料，回傳刪除筆數。 */
    int purge(long beforeDay) throws Exception;

    /** 是否沒有任何玩家資料（搬移前檢查，避免重複）。 */
    boolean isEmpty() throws Exception;

    /** 逐筆讀出所有玩家資料（搬移用）。 */
    void forEach(Entry consumer) throws Exception;

    void close();

    /** 寫入失敗後呼叫：讓下次寫入重新確認連線（資料庫用；檔案儲存不需要）。 */
    default void recover() {
    }

    /** 一筆玩家資料。 */
    @FunctionalInterface
    interface Entry {
        void accept(UUID uuid, String data, long lastSeenDay) throws Exception;
    }
}
