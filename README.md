# Bộ Chuyển Đổi

App Android chuyển đổi đơn vị và tính toán nhanh, giao diện tiếng Việt, số viết kiểu Việt Nam (1.000.000,5; dấu
chấm tự chèn khi gõ).

- **Ngoại tệ:** tỷ giá Vietcombank (mua tiền mặt / mua chuyển khoản / bán), lưu lại để dùng khi không có mạng
- **Độ dài, trọng lượng, diện tích, thể tích, tốc độ, thời gian, dữ liệu:** cả đơn vị Việt Nam (thước, lạng, yến,
  tạ, lượng / chỉ vàng, sào, mẫu, công), KB và KiB; ghim đơn vị hay dùng
- **Nhiệt độ:** °C, °F, K, Rankine, Réaumur
- **Tài chính:** vay / trả góp (dư nợ giảm dần, gốc đều, lãi phẳng + lãi thực tương đương), tiết kiệm (gửi một lần,
  tái tục, gửi góp), **lương Gross ↔ Net** theo luật thuế TNCN 2026 (5 bậc, giảm trừ 15,5 triệu / 6,2 triệu), lạm
  phát và lãi suất thực
- **Ngày:** khoảng cách giữa hai ngày (cả ngày làm việc), cộng / trừ ngày, **âm lịch ↔ dương lịch**
- **Giảm giá:** giảm chồng, voucher, VAT, tìm % giảm hoặc giá gốc
- **Hệ thống số:** nhị phân, bát phân, thập phân, thập lục phân, hệ 2–36
- **BMI:** ngưỡng cho người châu Á (WHO) và quốc tế

Chỉ mục Ngoại tệ cần Internet. Không quảng cáo, không theo dõi.

## Build

Nhấn **Ctrl+Shift+B** trong VS Code, rồi chép file APK trong `build\apk\` sang điện thoại và mở để cài.

## Lưu ý

- Tỷ giá, thuế, bảo hiểm chỉ để tham khảo. Quy định lương lưu theo ngày áp dụng (đã có lương tối thiểu vùng từ
  01/01/2027); khi luật đổi cần cập nhật app.
- Âm lịch tính cho năm 1800–2199 theo múi giờ Việt Nam.
