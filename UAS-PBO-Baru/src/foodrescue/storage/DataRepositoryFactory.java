package foodrescue.storage;

/**
 * Factory yang memilih MySqlDataRepository bila driver & server MySQL aktif,
 * atau jatuh kembali ke InMemoryDataRepository (dengan penyimpanan permanen JSON lokal).
 */
public final class DataRepositoryFactory {
    private DataRepositoryFactory() { }

    public static DataRepository createDefault() {
        DatabaseConfig config = DatabaseConfig.load();
        if (!config.enabled()) {
            return new InMemoryDataRepository("db.enabled=false (mode Local JSON Persistence aktif).");
        }
        try {
            return new MySqlDataRepository(config);
        } catch (ClassNotFoundException e) {
            return new InMemoryDataRepository(
                    "Driver MySQL JDBC belum ada di folder lib/ (memakai Local JSON Persistence fallback).");
        } catch (Exception e) {
            return new InMemoryDataRepository(
                    "MySQL tidak terjangkau (" + e.getMessage() + "), memakai Local JSON Persistence fallback.");
        }
    }
}
