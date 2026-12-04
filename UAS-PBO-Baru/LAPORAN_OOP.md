# Laporan OOA, OOD & Implementasi 4 Pilar PBO — Smart Food Rescue & Distribution System

## 1. Latar Belakang & Masalah
Makanan berlebih dari restoran, hotel, dan supermarket sering terbuang, sementara panti asuhan, komunitas sosial, dan individu membutuhkan masih kesulitan memperoleh pasokan pangan layak secara tepat waktu. Sistem ini menghubungkan **Donor**, **Penerima**, **Relawan/Kurir**, dan **Admin** dengan validasi kelayakan konsumsi otomatis dan pemeringkatan prioritas penyaluran.

## 2. Aktor & Hak Akses (RBAC)
- **Admin**: mengelola strategi prioritas, menjalankan pencocokan otomatis (`matchAndDistribute`), menugaskan relawan, memajukan waktu simulasi, memantau seluruh laporan.
- **Donor**: mencatat donasi makanan (`CookedFood`, `PackagedFood`, `FreshProduce`).
- **Recipient (Penerima)**: mengajukan `DistributionRequest` sesuai kebutuhan dan urgensi.
- **Volunteer (Relawan/Kurir)**: memperbarui status pengantaran (`IN_TRANSIT`, `DELIVERED`) untuk tugas miliknya.

## 3. Aturan Bisnis
1. **Validasi Kelayakan Konsumsi (`FoodItem.isEligible(LocalDateTime)`)**:
   - `CookedFood`: layak maksimal **4 jam** setelah dimasak (`cookedAt`).
   - `PackagedFood`: layak jika segel utuh dan tanggal saat ini `<= expiryDate`.
   - `FreshProduce`: layak maksimal **24 jam** setelah dipanen/diterima (`harvestedAt`).
   - Item tidak layak otomatis ditolak (`ExpiredFoodException`) dan dicatat pada `RejectedFoodRecord`.
2. **Prioritas Penyaluran (`PriorityStrategy` + `PriorityQueue`)**:
   - `WeightedPriority`: `skor = 0.4×urgensi + 0.3×jumlah_jiwa + 0.2×lama_menunggu + 0.1×kedekatan_jarak`.
   - `UrgencyPriority`: memprioritaskan urgensi tertinggi lebih dahulu.
3. **Batas Stok**: penyaluran tidak boleh melebihi stok tersedia (`InsufficientStockException`).

## 4. Penerapan 4 Pilar PBO
| Pilar PBO | Implementasi di Kode |
|---|---|
| **Abstraction** | `abstract class User`, `abstract class FoodItem`, `interface PriorityStrategy`, `interface DataRepository` |
| **Inheritance** | `Admin`, `Donor`, `Recipient`, `Volunteer` mewarisi `User`; `CookedFood`, `PackagedFood`, `FreshProduce` mewarisi `FoodItem` |
| **Polymorphism** | Override `isEligible(LocalDateTime)` pada 3 subclass `FoodItem`; Strategy Pattern pada `WeightedPriority` & `UrgencyPriority` |
| **Encapsulation** | Atribut `private`, validasi di konstruktor & mutator tervalidasi (`reduceStock`, `assignVolunteer`, `updateStatus`) |
| **Composition** | `Donation` memiliki `ArrayList<FoodItem>` |
| **Collections** | `HashMap` (lookup user/donasi/item), `ArrayList` (daftar transaksi/riwayat), `PriorityQueue` (antrean prioritas penerima) |
| **Custom Exceptions** | `ExpiredFoodException`, `InsufficientStockException`, `UnauthorizedException`, `EntityNotFoundException`, `InvalidDataException` |

## 5. Kebutuhan Nonfungsional
- **Kemudahan Penggunaan**: UI web bersih bergaya editorial crimson & cream dengan akses cepat 1-klik tiap aktor.
- **Performa**: pencocokan menggunakan `PriorityQueue` & `HashMap` berjalan dalam hitungan milidetik (`< 2000 ms`).
- **Keandalan Data**: mendukung persistensi permanen ke **MySQL JDBC** maupun fallback otomatis **Local JSON Persistence** (`data/foodrescue_store.json`).
- **Keamanan**: password di-hash dengan SHA-256 (`PasswordUtil`), autentikasi berbasis session token `X-Auth-Token`, dan validasi peran RBAC di backend Java.
