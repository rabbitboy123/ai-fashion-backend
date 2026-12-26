# AI recommendation rules

The product catalog and inventory in PostgreSQL are the source of truth. The recommendation engine filters active products with available variants, scores eligible products, and selects the top three. Gemini may explain the selected items but must not invent products, prices, stock, or attributes. If Gemini is unavailable, return deterministic advice based on the selected real products.

Current scoring weights in `RecommendationEngine`: style 30, color 20, budget 20, occasion 15, gender target 15. Keep API responses tied to verified product and variant data. Changes to ranking policy or business behavior require Product Owner review.

## Gemini và nguồn tư vấn

`POST /api/ai/recommend` nhận `generateAdvice: true` khi khách chủ động yêu cầu tư vấn. Khi thiếu trường này, backend vẫn chọn sản phẩm và trả lời dựa trên danh mục. Kết quả có `adviceSource` bằng `GEMINI` hoặc `CATALOG`. Lịch sử mới lưu nguồn trong cột tùy chọn `ai_recommendations.advice_source`. Bản ghi cũ có thể trả về `null`.

Cấu hình backend gồm `GEMINI_API_KEY`, `GEMINI_MODEL` (mặc định `gemini-3.5-flash-lite`), `GEMINI_REQUESTS_PER_MINUTE` (6) và `GEMINI_REQUESTS_PER_DAY` (100). Bộ đếm theo tiến trình và mốc giờ UTC, được đặt lại khi khởi động tiến trình. Các lần gọi lỗi cũng tính vào giới hạn. Quota của dự án Google tiếp tục áp dụng riêng. Có thể đặt một trong hai giới hạn thành 0 để chạy chỉ với gợi ý từ danh mục. Mỗi lần gọi đặt giới hạn 256 token đầu ra.

Kiểm tra bằng tài khoản Gemini của môi trường thử trước khi bật trên production. Xác nhận nguồn `GEMINI` khi trả lời thành công và `CATALOG` khi ứng dụng vượt giới hạn hoặc nhà cung cấp trả lỗi.
