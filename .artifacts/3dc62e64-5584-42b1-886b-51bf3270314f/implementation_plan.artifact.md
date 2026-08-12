# Kế hoạch Khắc phục Triệt để Hiển thị Toán học (LaTeX & Currency Precision Fix) 🛠️📐

Bản kế hoạch này thực hiện đợt tinh chỉnh cuối cùng cho bộ máy render, phân biệt chính xác giữa công thức toán học và văn bản/tiền tệ, đồng thời khắc phục lỗi hiển thị mã LaTeX thô.

## 1. Phân cấp Nhận diện (Math vs. Text/Currency)

### [MODIFY] [GeminiService.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/network/GeminiService.java)
- **Cập nhật AI Prompt**: Thay đổi chỉ dẫn để AI không còn "lạm dụng" dấu `$`.
  - Chỉ dùng `$` cho các công thức thực sự phức tạp (có số mũ, phân số, căn thức).
  - Các phép tính đơn giản (`1 + 1 = 2`), số đếm (`10`), và đơn vị đơn giản (`cm`, `kg`) phải dùng văn bản thuần hoặc Unicode (², ³, π, √).
  - Điều này giúp văn bản trông tự nhiên và không bị bọc dấu `$` vô ích.

## 2. Bộ quét Token Thông minh (Safe Tokenizer)

### [MODIFY] [StudyRenderer.java](file:///C:/DragonAIStudy/app/src/main/java/com/chuong/dragonaistudy/utils/StudyRenderer.java)
- **Triển khai Tokenizer thủ công**: Thay thế hoàn toàn các lệnh Regex bằng vòng lặp duyệt ký tự để tìm các khối công thức.
- **Tiêu chí "Thực sự là Toán"**: Một đoạn văn bản trong dấu `$` chỉ được coi là toán học nếu:
  - Nó chứa các ký hiệu LaTeX (vd: `\`, `^`, `_`, `{`).
  - Nó KHÔNG chỉ đơn thuần là các chữ số (để tránh nhầm với tiền tệ `$100`, `20$`).
- **Bảo vệ Backslash**: Chỉ thực hiện nhân đôi dấu `\` (`\\`) **bên trong** các khối toán học đã được xác nhận. Điều này bảo vệ công thức khỏi bộ lọc Markdown mà không làm hỏng văn bản thường.

## 3. Hoàn thiện Tương thích Thư viện

- Đảm bảo cấu hình `JLatexMathPlugin` hỗ trợ đầy đủ các lệnh đơn vị như `\text{cm}`.
- Đồng bộ hóa kích thước chữ của công thức với văn bản xung quanh.

## Verification Plan (Release Test)

Tôi sẽ kiểm tra với các trường hợp cụ thể bạn nêu:
1. **Văn bản thường**: `1 + 1 = 2` -> Không được hiện dấu `$`.
2. **Đơn vị**: `10 cm` -> Không được hiện `\text{cm}`.
3. **Toán học thực sự**: `$V = a \cdot b \cdot c$` -> Phải hiện dấu chấm nhân.
4. **Công thức phức tạp**: `$64\text{ cm}^3$` -> Phải hiện số 3 ở trên đầu và chữ cm chuẩn.
5. **Tiền tệ**: `Giá là 100$` -> Phải hiện đúng `100$`.

**Mục tiêu**: Tuyệt đối không còn mã rác, không còn dấu `$` thừa cho văn bản thường.
