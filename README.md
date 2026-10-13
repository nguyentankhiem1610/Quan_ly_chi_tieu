# Sổ Chi Tiêu — Android Java

Ứng dụng Android Java/XML lưu dữ liệu bằng Room, dùng MVVM, LiveData và Material Design 3. Mã nguồn nằm trong `app/src/main/java/com/example/quan_ly_chi_tieu`.

## 1. Mở và chạy trong Android Studio

1. Chọn **File → Open**, mở thư mục `D:\Quan_ly_chi_tieu` (thư mục có `settings.gradle.kts`).
2. Trong **SDK Manager**, cài Android SDK **API 37**, SDK Platform-Tools và Android Emulator. Dự án giữ `compileSdk = 37`, `targetSdk = 37`, `minSdk = 30` của dự án ban đầu; thiết bị cần Android 11 trở lên.
3. Trong **Settings → Build, Execution, Deployment → Build Tools → Gradle**, chọn **Gradle JDK: Embedded JDK** của Android Studio. Java source/target là 11; JDK chạy Gradle là JDK đi kèm Android Studio mới.
4. Chọn **Sync Project with Gradle Files**. Lần đầu cần mạng để tải thư viện từ Google Maven, Maven Central và JitPack.
5. Mở **Device Manager**, khởi động máy ảo Android API 30+ hoặc kết nối điện thoại bật USB debugging.
6. Chọn cấu hình **app**, nhấn **Run ▶**.
7. Vào tab **Túi tiền**, tạo `VCB` với số dư `1000000`, tạo `Tiền mặt` với số dư `0`. Không nhập dấu phân cách hàng nghìn.
8. Vào **Ghi chép**, chọn mẫu `Cà phê`, chọn VCB và lưu. VCB còn `955000` đồng.
9. Chọn loại `Chuyển giữa các túi`, chuyển `100000` từ VCB sang Tiền mặt. Hai số dư là `855000` và `100000`.
10. Tạo khoản lưu hoàn `50000` từ VCB cho `An`. Vào **Báo cáo → Chờ hoàn**, chạm khoản này và chọn Tiền mặt để nhận hoàn. VCB còn `805000`, Tiền mặt có `150000`. Chi tiêu vẫn chỉ là `45000`; chuyển khoản và lưu hoàn không tạo doanh thu/chi phí.

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

## 2. Cấu hình thư viện

Dự án có sẵn **Gradle Kotlin DSL** (`.gradle.kts`); điều này không thay đổi ngôn ngữ ứng dụng: toàn bộ mã Android được viết bằng **Java**. Giữ nguyên các tệp `.kts`, không tạo thêm `build.gradle` cạnh chúng.

`app/build.gradle.kts` đã cấu hình:

```kotlin
implementation("androidx.room:room-runtime:2.8.5")
annotationProcessor("androidx.room:room-compiler:2.8.5")
implementation("androidx.lifecycle:lifecycle-livedata:2.10.0")
implementation("androidx.lifecycle:lifecycle-viewmodel:2.10.0")
implementation("androidx.recyclerview:recyclerview:1.4.0")
implementation("androidx.cardview:cardview:1.0.0")
implementation("androidx.viewpager2:viewpager2:1.1.0")
implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
implementation(libs.material) // 1.14.0, trong gradle/libs.versions.toml
```

Nếu tạo dự án mới với **Groovy DSL**, phần tương đương trong `app/build.gradle` là:

```groovy
dependencies {
    implementation 'androidx.appcompat:appcompat:1.8.0'
    implementation 'androidx.activity:activity:1.13.0'
    implementation 'com.google.android.material:material:1.14.0'
    implementation 'androidx.room:room-runtime:2.8.5'
    annotationProcessor 'androidx.room:room-compiler:2.8.5'
    implementation 'androidx.lifecycle:lifecycle-livedata:2.10.0'
    implementation 'androidx.lifecycle:lifecycle-viewmodel:2.10.0'
    implementation 'androidx.recyclerview:recyclerview:1.4.0'
    implementation 'androidx.cardview:cardview:1.0.0'
    implementation 'androidx.viewpager2:viewpager2:1.1.0'
    implementation 'com.github.PhilJay:MPAndroidChart:v3.1.0'
    testImplementation 'junit:junit:4.13.2'
    androidTestImplementation 'androidx.test.ext:junit:1.3.0'
    androidTestImplementation 'androidx.test:runner:1.7.0'
    androidTestImplementation 'androidx.room:room-testing:2.8.5'
}
```

Trong `settings.gradle` của dự án Groovy:

```groovy
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url 'https://jitpack.io'
            content { includeGroup 'com.github.PhilJay' }
        }
    }
}
```

Room Java dùng `annotationProcessor`; không cần KAPT hoặc KSP. MPAndroidChart dùng phiên bản cố định `v3.1.0`, theo hướng dẫn của dự án gốc. Không dùng phiên bản `+`.

## 3. Cấu trúc và luồng dữ liệu

```text
MainActivity                       ViewPager2 + BottomNavigationView
ui/
  AddTransactionFragment           Thu, chi, chuyển tiền, lưu hoàn, mẫu nhanh
  ManagementFragment               Quản lý túi và danh mục
  ReportsFragment                  Danh sách, nhận hoàn, PieChart, BarChart
  ExpenseViewModel                  LiveData, trạng thái lưu, executor nền
  Ui                               Adapter RecyclerView và biểu mẫu
domain/
  ExpenseRepository                Hợp đồng thao tác dữ liệu
  Money                            Kiểm tra tiền nguyên, định dạng VND
  Period                           Biên thời gian ngày/tuần/tháng
data/
  Wallet, Category, Transaction, QuickTemplate
  ExpenseDao                       SQL, GROUP BY và các truy vấn LiveData
  AppDatabase                      Singleton, seed lần tạo DB đầu tiên
  RoomExpenseRepository            Kiểm tra nghiệp vụ + atomic transaction
```

Luồng ghi: **Fragment → ViewModel → Executor → Repository → Room**. Luồng đọc: **Room LiveData → ViewModel → Fragment.observe(viewLifecycleOwner)**. Không dùng `allowMainThreadQueries()` trong ứng dụng. ViewModel được dùng chung theo Activity để các tab cập nhật ngay sau mỗi lần ghi.

Đây là MVVM với phân tầng thực dụng, **chưa phải Clean Architecture độc lập framework hoàn toàn**: interface repository chia sẻ các model Room và LiveData; các quy tắc cần tính nhất quán DB nằm trong implementation Room. Khi tách thành nhiều module, nên tạo model domain thuần Java, mapper Entity ↔ Domain, các use case và abstraction observable riêng. `Money` và `Period` hiện là Java thuần, đã có unit test.

## 4. Thiết kế database và quy ước

| Bảng | Trường đáng chú ý |
|---|---|
| `wallets` | `id`, `name`, `type` BANK/CASH/OTHER, `balance` |
| `categories` | `id`, `name`, `type` EXPENSE/INCOME, `iconName`, `isDefault` |
| `transactions` | `id`, `walletId`, `categoryId`, `type`, `amount`, `note`, `personName`, `toWalletId`, `timestamp` |
| `quick_templates` | `id`, `categoryId`, `type`, `title`, `defaultAmount` |

Để thực hiện nhận hoàn đầy đủ, `transactions` có thêm `refundStatus` (PENDING/RETURNED), `returnedWalletId`, `returnedAt`. `categoryId` được phép null cho chuyển tiền/lưu hoàn; repository bắt buộc danh mục đúng loại cho thu/chi. Túi nguồn, túi đích, túi nhận hoàn và danh mục đều có khóa ngoại và index. Không dùng cascade xóa lịch sử.

- Tiền lưu bằng `long`/SQLite INTEGER, đơn vị **đồng Việt Nam**, không dùng `double` để tính số dư. Mỗi khoản và số dư một túi giới hạn 9.000 tỷ đồng; không cho số dư âm.
- `float` chỉ dùng để vẽ biểu đồ. Bên dưới biểu đồ luôn có số tiền nguyên chính xác.
- Số dư ban đầu là cấu hình ban đầu, không phải thu nhập. Khi sửa túi chỉ đổi tên/loại; không ghi đè số dư đã phát sinh.
- Xóa túi chỉ khi số dư bằng 0 và chưa có giao dịch. Danh mục mặc định được bảo vệ; danh mục tùy chỉnh đang được tham chiếu bởi giao dịch/mẫu không thể xóa hoặc đổi loại.
- `REFUND` nghĩa là tiền **xuất ra để cho mượn/tạm ứng**, không phải hoàn tiền mua hàng. Nhận hoàn chỉ hỗ trợ **toàn bộ khoản một lần**; không hỗ trợ hoàn từng phần.
- Tên người đã từng xuất hiện trong lưu hoàn được truy vấn DISTINCT để gợi ý. Không cần quyền danh bạ.
- Seed gồm đủ 11 danh mục chi được yêu cầu, thêm Lương/Thưởng/Thu nhập khác và hai mẫu Cà phê/Ăn sáng. Seed chạy trong callback tạo DB, không ghi lại mỗi lần mở ứng dụng.
- Thời gian lưu epoch milliseconds, hiển thị và phân kỳ theo múi giờ thiết bị. Tuần bắt đầu thứ Hai. Kỳ dùng `[start, end)`. Mục tiêu dùng tại Việt Nam: đặt thiết bị theo `Asia/Ho_Chi_Minh`.

## 5. Mã các thao tác cốt lõi

Các ví dụ này chạy trong Fragment khi đã có `ExpenseViewModel vm`; ID ví/danh mục lấy từ lựa chọn thật của người dùng, không hardcode.

### Thêm khoản chi / thu

```java
Transaction t = new Transaction();
t.walletId = selectedWallet.id;
t.categoryId = selectedCategory.id; // Phải đúng loại EXPENSE hoặc INCOME
t.type = "EXPENSE";                // Đổi thành INCOME cho khoản thu
t.amount = 45000L;
t.note = "Cà phê";
t.timestamp = System.currentTimeMillis();
vm.record(t);                      // ViewModel tự đưa xuống worker thread
```

Repository kiểm tra dữ liệu rồi chạy cùng transaction: cập nhật số dư và thêm bản ghi. Nếu insert thất bại, số dư được rollback.

### Chuyển tiền atomic

```java
Transaction t = new Transaction();
t.walletId = sourceWallet.id;
t.toWalletId = destinationWallet.id;
t.type = "TRANSFER";
t.amount = 100000L;
t.note = "Rút tiền mặt";
t.timestamp = System.currentTimeMillis();
vm.record(t);
```

Trong `RoomExpenseRepository.record()`, các thao tác sau nằm trong `db.runInTransaction(...)`:

```java
dao.setBalance(source.id, Money.change(source.balance, -t.amount));
dao.setBalance(target.id, Money.change(target.balance, t.amount));
return dao.insertTransaction(t);
```

Đọc số dư cũng nằm bên trong transaction, không đọc trước ở UI rồi ghi lại. Thiếu tiền, túi không tồn tại, cùng túi hoặc vượt giới hạn số dư đều làm thao tác thất bại mà không trừ tiền một phía.

### Cho mượn và nhận hoàn

```java
Transaction t = new Transaction();
t.type = "REFUND";
t.walletId = selectedWallet.id;
t.amount = 200000L;
t.personName = "An";
t.note = "Tạm ứng tiền ăn";
t.timestamp = System.currentTimeMillis();
vm.record(t);

// Khi người dùng chọn một khoản chờ hoàn và túi nhận:
vm.settle(pendingTransaction.id, receivingWallet.id);
```

`settle()` kiểm tra trạng thái, cập nhật có điều kiện `WHERE refundStatus='PENDING'`, rồi cộng tiền, tất cả trong cùng transaction. Gọi hai lần hoặc đồng thời chỉ một lần được cộng tiền. Nếu cộng tiền thất bại, trạng thái vẫn là PENDING.

### Tổng chi theo danh mục

`ExpenseDao.expenseByCategory(start, end)`:

```sql
SELECT t.categoryId, c.name, SUM(t.amount) AS total
FROM transactions t
JOIN categories c ON c.id = t.categoryId
WHERE t.type = 'EXPENSE'
  AND t.timestamp >= :start
  AND t.timestamp < :end
GROUP BY t.categoryId, c.name
ORDER BY total DESC
```

Kết quả là `LiveData<List<CategoryTotal>>`. ViewModel dùng `Transformations.switchMap()` khi thay đổi kỳ, để bỏ quan sát kỳ cũ. ReportsFragment chuyển kết quả thành `PieEntry`; BarChart thể hiện thu/chi từng ngày trong tuần hoặc tổng kỳ cho ngày/tháng. Các dòng văn bản dưới biểu đồ cung cấp số tiền chính xác.

## 6. Giao diện XML

- `app/src/main/res/layout/activity_main.xml`: ViewPager2 và BottomNavigationView.
- `app/src/main/res/layout/fragment_add_transaction.xml`: Spinner loại giao dịch, túi, danh mục, túi đích; Material TextInputLayout; AutoCompleteTextView tên người; chọn ngày; lưu mẫu.
- `app/src/main/res/layout/fragment_reports.xml`: chọn kỳ, tổng số dư, BarChart, PieChart, RecyclerView giao dịch và khoản chờ hoàn.
- `app/src/main/res/layout/fragment_management.xml`: danh sách quản lý túi/danh mục.
- `app/src/main/res/layout/item_row.xml`: MaterialCardView (kế thừa CardView), tên và nội dung.
- Theme `Theme.Material3.DayNight.NoActionBar` hỗ trợ sáng/tối; Activity xử lý system bar và bàn phím khi chạy edge-to-edge.

## 7. Kiểm thử

Trong terminal PowerShell tại thư mục dự án:

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug :app:assembleDebugAndroidTest
# Khởi động emulator hoặc kết nối điện thoại trước:
.\gradlew.bat :app:connectedDebugAndroidTest
```

- `MoneyTest`: tiền nguyên, chuỗi nhập không hợp lệ, thiếu số dư, vượt giới hạn.
- `PeriodTest`: tuần qua năm, tháng nhuận, ngày đổi giờ DST.
- `RepositoryTest`: Room in-memory thật; chuyển tiền, rollback khi túi đích vượt giới hạn, hoàn trùng/đồng thời, khóa ngoại nghiệp vụ, báo cáo loại trừ chuyển tiền/lưu hoàn và biên cuối kỳ.
- `NavigationTest`: mở bốn tab và tạo lại Activity.
- Kết quả chạy thực tế, cách chạy Test Runner trực tiếp và giới hạn kiểm tra được ghi trong [VALIDATION.md](VALIDATION.md).
- Kết quả unit test: `app/build/reports/tests/testDebugUnitTest/index.html`.
- Kết quả Lint: `app/build/reports/lint-results-debug.html`.
- Kết quả kiểm thử thiết bị: `app/build/reports/androidTests/connected/debug/index.html`.

Kiểm tra thủ công thêm trên điện thoại: giao diện sáng/tối, xoay màn hình, bàn phím, ngày cũ, danh sách nhiều giao dịch và cỡ chữ lớn.

## 8. Khi mở rộng ứng dụng

Database hiện là version 1; schema Room được xuất vào `app/schemas`. Khi thay đổi bảng, tăng version và thêm `Migration`, kiểm tra bảo toàn dữ liệu. Không dùng destructive migration cho dữ liệu chi tiêu.

Phạm vi hiện tại: một loại tiền VND, dữ liệu Room cục bộ, hoàn toàn bộ, không sửa/xóa lịch sử giao dịch, không đồng bộ tài khoản hoặc xuất báo cáo. Báo cáo nạp các giao dịch trong kỳ để tổng hợp theo ngày; khi có dữ liệu lớn nên chuyển sang aggregate SQL và Paging. `iconName` đang lưu và hiển thị tên biểu tượng, chưa có bộ ánh xạ đầy đủ sang drawable.

## Tài liệu chính thức tham khảo

- [Cài Android 17 / API 37](https://developer.android.com/about/versions/17/setup-sdk)
- [Room và cấu hình annotationProcessor Java](https://developer.android.com/jetpack/androidx/releases/room)
- [MPAndroidChart: cài đặt và tài liệu](https://github.com/PhilJay/MPAndroidChart)
- [Material Components Android](https://github.com/material-components/material-components-android)

Phiên bản đã ghim cho dự án; không giả định mọi thư viện đều là bản mới nhất. SDK 37 và bộ AGP/Gradle được giữ theo dự án Android Studio ban đầu.
