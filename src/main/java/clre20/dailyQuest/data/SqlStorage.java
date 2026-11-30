package clre20.dailyQuest.data;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * SQLite（plugins/DailyQuest/data.db）或 MySQL：一張表、一條連線，只在 I/O 執行緒使用。
 * 一律使用 PreparedStatement。Paper 伺服器本身附帶 SQLite 與 MySQL 驅動。
 */
public final class SqlStorage implements Storage {

    static final String TABLE = "dq_players";

    private final SqlStore.Settings settings;
    private SqlStore db;

    public SqlStorage(SqlStore.Settings settings) {
        this.settings = settings;
    }

    @Override
    public void init() throws Exception {
        db = SqlStore.open(settings, List.of(TABLE));
        db.sqlite("PRAGMA journal_mode=WAL");
        db.sqlite("PRAGMA synchronous=NORMAL");
        db.execute("CREATE TABLE IF NOT EXISTS dq_players ("
                + "uuid {key} PRIMARY KEY, data {text} NOT NULL, last_seen {int} NOT NULL)");
    }

    @Override
    public String load(UUID uuid) throws SQLException {
        try (PreparedStatement ps = db.prepare("SELECT data FROM dq_players WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    @Override
    public void save(UUID uuid, String data, long lastSeenDay) throws SQLException {
        try (PreparedStatement ps = db.prepare(db.upsert(TABLE, List.of("uuid", "data", "last_seen"),
                List.of("uuid"), List.of("data", "last_seen")))) {
            ps.setString(1, uuid.toString());
            ps.setString(2, data);
            ps.setLong(3, lastSeenDay);
            ps.executeUpdate();
        }
    }

    @Override
    public int purge(long beforeDay) throws SQLException {
        try (PreparedStatement ps = db.prepare("DELETE FROM dq_players WHERE last_seen < ?")) {
            ps.setLong(1, beforeDay);
            return ps.executeUpdate();
        }
    }

    @Override
    public boolean isEmpty() throws SQLException {
        try (PreparedStatement ps = db.prepare("SELECT 1 FROM dq_players LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return !rs.next();
        }
    }

    @Override
    public void forEach(Entry consumer) throws Exception {
        try (PreparedStatement ps = db.prepare("SELECT uuid, data, last_seen FROM dq_players");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UUID id;
                try {
                    id = UUID.fromString(rs.getString(1));
                } catch (IllegalArgumentException e) {
                    continue;
                }
                consumer.accept(id, rs.getString(2), rs.getLong(3));
            }
        }
    }

    @Override
    public void recover() {
        if (db != null) {
            db.markSuspect();
        }
    }

    @Override
    public void close() {
        if (db != null) {
            db.close();
        }
    }
}
