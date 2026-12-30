# WiFi Check

Ứng dụng Android gốc viết bằng Java. Hỗ trợ điện thoại Android 10 trở lên, mạng Wi-Fi cá nhân có mật khẩu WPA2-PSK hoặc WPA3-SAE. ID được hiểu là tên mạng (SSID). Không hỗ trợ tài khoản 802.1X, mạng ẩn, WEP, mạng mở hay khóa PSK thô 64 ký tự hex.

## Cách kiểm tra

1. Cài WiFiCheck.apk trên điện thoại. Chỉ dùng với mạng bạn có quyền truy cập.
2. Bật Wi-Fi và ở trong vùng phủ sóng. Để kiểm tra đúng mật khẩu vừa nhập, tốt nhất dùng điện thoại chưa lưu mạng này. Nếu chọn **Quên mạng** trong Cài đặt, điện thoại sẽ xóa thông tin đăng nhập cũ.
3. Nhập đúng tên Wi-Fi và mật khẩu, kể cả khoảng trắng. Chọn WPA2 hoặc WPA3 theo cấu hình bộ phát. Chọn **Kết nối và kiểm tra**.
4. Cho phép tìm thiết bị ở gần trên Android 13 trở lên. Android 10–12 cần quyền vị trí chính xác và bật Vị trí. Chọn **Kết nối** khi Android yêu cầu xác nhận.
5. Chờ kết quả tối đa 60 giây. Chọn **Kết thúc kiểm tra** để dừng kết nối thử. Trên Android 11 trở lên, chọn **Lưu mạng vào điện thoại** và xác nhận trong Cài đặt nếu muốn hệ thống lưu cấu hình. Trên Android 10, thêm mạng thủ công trong Cài đặt.

## Đọc kết quả

- **Đã kết nối Wi-Fi** cho biết Android đã cấp kết nối theo yêu cầu. Trên máy đã kết nối hoặc đã lưu mạng này, kết quả không chứng minh chắc chắn Android đã dùng mật khẩu mới nhập.
- **Xác thực thất bại** cho biết Android báo lỗi xác thực. Mật khẩu có thể sai hoặc kiểu bảo mật chưa phù hợp. Từ Android 14, ứng dụng có thể nhận thêm nguyên nhân như không tìm thấy mạng, lỗi liên kết và lỗi cấp địa chỉ IP.
- **Chưa xác nhận được mật khẩu** xuất hiện khi Android không nêu nguyên nhân cụ thể, kể cả khi hủy hoặc quá thời gian chờ.
- Kết nối thử dùng WifiNetworkSpecifier, có thể tạm ngắt mạng Wi-Fi trước đó. Kết quả không xác nhận truy cập Internet. Android quyết định có tự kết nối sau khi lưu hay không.

## Quyền riêng tư

Ứng dụng chỉ thử một mật khẩu khi bạn nhấn nút. Ứng dụng không ghi mật khẩu ra tệp, nhật ký hay máy chủ. Android nhận thông tin để thiết lập kết nối và có thể lưu cấu hình nếu bạn yêu cầu. Không cần nhập thông tin Wi-Fi vào mã nguồn.

## Biên dịch

Mở thư mục chứa settings.gradle trong Android Studio với JDK 17, Android SDK 35, Android Gradle Plugin 8.8.2 và Gradle 8.10.2. Dự án không kèm Gradle Wrapper. Có thể chạy `gradle :app:assembleDebug` nếu đã cài Gradle tương thích.

Trên Windows có thể biên dịch ngoại tuyến với JDK 17, Android SDK Platform 35 và Build Tools 35.0.0. Trong PowerShell, chạy lệnh sau với đường dẫn phù hợp.

```powershell
.\build-local.ps1 -Sdk 'C:\Program Files (x86)\Android\android-sdk' -Jdk 'C:\Program Files (x86)\Android\openjdk\jdk-17.0.14'
```

Script chạy 16 kiểm thử đầu vào, tạo build\WiFiCheck.apk, ký bằng khóa thử nghiệm cục bộ và xác minh APK. Không dùng khóa thử nghiệm để phát hành. Khóa ký của APK gửi kèm không có trong ZIP. Khi tự biên dịch với khóa khác, cần gỡ bản cũ trước khi cài mới.

## Kiểm thử trên thiết bị

Dùng mạng thử của bạn, kiểm tra lần lượt mật khẩu sai rồi mật khẩu đúng khi máy chưa lưu mạng. Thử hủy hộp thoại, tắt Wi-Fi, từ chối quyền và nhập sai SSID. Trên Android 14 trở lên, kiểm tra thông báo chi tiết khi máy báo lỗi xác thực. Không dùng mạng ảo AndroidWifi để đánh giá độ chính xác của mật khẩu WPA.

## Tài liệu Android

- [Yêu cầu kết nối Wi-Fi cục bộ](https://developer.android.com/develop/connectivity/wifi/wifi-bootstrap)
- [Quyền thiết bị ở gần](https://developer.android.com/develop/connectivity/wifi/wifi-permissions)
- [Thông báo lỗi kết nối](https://developer.android.com/reference/android/net/wifi/WifiManager.LocalOnlyConnectionFailureListener)
- [Lưu mạng vào hệ thống](https://developer.android.com/develop/connectivity/wifi/wifi-save-network-passpoint-config)