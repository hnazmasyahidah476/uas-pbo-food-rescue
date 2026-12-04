# Smart Food Rescue and Distribution System

Aplikasi **Java OOP + Web Server (pure JDK `HttpServer`) + MySQL JDBC / Local JSON Persistence** untuk menghubungkan surplus makanan dari restoran, hotel, dan supermarket ke panti asuhan, komunitas sosial, dan individu membutuhkan secara layak, objektif, dan cepat (< 2 detik).

**Dokumentasi lengkap (OOA, OOD, 4 Pilar PBO, pengujian): [LAPORAN_OOP.md](LAPORAN_OOP.md)**

## Prasyarat
- JDK 17 atau lebih baru (diuji pada JDK 26).
- *(Opsional)* XAMPP (MySQL/MariaDB) + driver `mysql-connector-j-*.jar` di folder `lib/`. Tanpa MySQL, aplikasi tetap menyimpan data secara permanen ke `data/foodrescue_store.json`.

## Menjalankan Aplikasi Web
```powershell
.\run-web.bat
```
Browser otomatis membuka `http://localhost:8080`.

### Akun Demo (Password: `1234`)
| Peran | Email | Hak Akses |
|---|---|---|
| **Admin** | `admin@foodrescue.id` | Auto-match prioritas, ganti strategi, tugaskan kurir, simulasi waktu, reset |
| **Donor** | `donor1@foodrescue.id` | Mencatat donasi makanan + validasi kelayakan otomatis |
| **Penerima** | `penerima1@foodrescue.id` | Mengajukan permintaan bantuan pangan |
| **Relawan** | `kurir1@foodrescue.id` | Memperbarui status pengantaran tugas miliknya |

## Mode Console & Automated Tests
```powershell
# Simulasi otomatis di terminal
java -cp "out;lib\*" foodrescue.app.Main demo

# Menu interaktif di terminal
java -cp "out;lib\*" foodrescue.app.Main

# Automated tests (Unit OOP & Web API)
java -cp out foodrescue.test.TestRunner
java -cp out foodrescue.test.WebApiTest
```

## Struktur Proyek
```text
database/smart_food_rescue.sql   Skema SQL MySQL
db.properties                    Konfigurasi JDBC MySQL
lib/                             Driver mysql-connector-j-*.jar (opsional)
src/foodrescue/
  app/                           Main, DemoData, ReportPrinter
  exception/                     FoodRescueException, ExpiredFoodException, InsufficientStockException, ...
  model/                         User (+4 subclass), FoodItem (+3 subclass), Donation, DistributionRequest, Distribution
  service/                       DistributionService (HashMap, ArrayList, PriorityQueue)
  storage/                       DataRepository, MySqlDataRepository, InMemoryDataRepository, DatabaseConfig
  strategy/                      PriorityStrategy, WeightedPriority, UrgencyPriority
  test/                          TestRunner & WebApiTest
  util/                          JsonUtil, PasswordUtil
  web/                           FoodRescueWebApp, FoodRescueWebServer
web/index.html                   Antarmuka web responsif (desain FoodRescue)
```
