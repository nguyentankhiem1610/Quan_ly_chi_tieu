# Kết quả kiểm tra — 13/10/2026

## Sửa bố cục khi mở bàn phím

- `MainActivity`: root xử lý system bars, display cutout và IME, trả `WindowInsetsCompat.CONSUMED` để các view con không áp dụng lại khoảng trống đã xử lý.
- Ẩn BottomNavigationView và đường phân cách khi IME hiện; khôi phục khi IME đóng. Giữ `adjustResize` và vùng nhập cuộn được.
- Build APK ứng dụng và test: PASS. Android Test Runner: **13/13 PASS**, 12,958 giây.
- `KeyboardLayoutTest` mở/đóng bàn phím hai lần, kiểm tra ô nội dung vẫn nhìn thấy, vùng nhập không bị co do thanh tab, và thanh tab hiện lại sau khi đóng bàn phím.
- Kiểm tra trên emulator; chưa kiểm tra trực tiếp bàn phím Laban trên điện thoại trong ảnh người dùng.
- Tham khảo cách consume insets: https://developer.android.com/develop/ui/views/layout/edge-to-edge

## Tích hợp giao diện từ quanlychitieu_new.zip

- Đã tích hợp 25 tệp giao diện/tài nguyên, gồm `Ui`, `ReportsFragment`, `ManagementFragment`, layout, theme sáng/tối và biểu tượng.
- Không thay đổi schema hoặc các lớp xử lý database.
- Build APK và APK kiểm thử: PASS. Lint: 0 Error, 68 Warning.
- Chạy lại Android Test Runner: **12/12 PASS**, 5,324 giây.
- Đã xem ảnh màn hình Ghi chép thực tế: `build/expense-ui-preview.png`.
- Bản sao các tệp cũ đã thay thế: `build/ui-backups/before-new-ui-20261013-143619.zip`.

## Kiểm tra bản chức năng ban đầu

- `:app:assembleDebug`: **PASS**, APK tại `app/build/outputs/apk/debug/app-debug.apk`.
- `:app:testDebugUnitTest`: **8/8 PASS** (7 test Money/Period và 1 test scaffold ban đầu).
- `:app:assembleDebugAndroidTest`: **PASS**, gồm test điều hướng và Room.
- `:app:lintDebug`: **PASS**, không có Error. Vẫn có Warning về phiên bản thư viện/AGP, khai báo dependency trực tiếp, chuỗi tiếng Việt hardcode, adapter refresh và resource chưa dùng. Chưa tuyên bố Lint sạch cảnh báo.
- Android Test Runner trên AVD `Medium_Phone`, thiết bị `emulator-5554`: **12/12 PASS**, thời gian runner 5,349 giây. Gồm 10 test repository, 1 test điều hướng/recreate Activity và 1 test scaffold.

Lệnh `connectedDebugAndroidTest` bị chậm ở bước tải thành phần hỗ trợ kiểm thử. Đã hủy lệnh đó, build APK test offline và chạy cùng bộ test trực tiếp:

```powershell
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w com.example.quan_ly_chi_tieu.test/androidx.test.runner.AndroidJUnitRunner
```

Kết quả cuối của Android Test Runner:

```text
com.example.quan_ly_chi_tieu.ExampleInstrumentedTest:.
com.example.quan_ly_chi_tieu.NavigationTest:.
com.example.quan_ly_chi_tieu.RepositoryTest:..........
Time: 5.349
OK (12 tests)
```

Không có HTML connected-test report cho lần chạy trực tiếp này. Báo cáo unit test và Lint nằm trong `app/build/reports`.

Giới hạn kiểm tra: chưa duyệt trực quan từng trạng thái trên nhiều kích thước màn hình, chưa stress-test dữ liệu lớn. Instrumentation đã xác minh mở đủ bốn tab, tạo lại Activity và các quy tắc tiền/Room quan trọng; không thay thế toàn bộ kiểm thử tương tác nhập liệu thủ công.
