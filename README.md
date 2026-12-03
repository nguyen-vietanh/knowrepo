# KnowRepo

Hệ thống kho tri thức tích hợp LLM, dùng cơ chế RAG.

| Thư mục | Nội dung |
|---|---|
| `backend/` | Spring Boot 4.2, Java 25, Spring AI (OpenAI), MongoDB, Redis, Qdrant |
| `frontend/` | React 19, TypeScript, Vite, MUI |
| `nginx/` | Cấu hình reverse proxy dùng khi chạy full hệ thống bằng Docker |
| `compose.yaml` | Docker Compose cho toàn bộ hệ thống |

## Yêu cầu

- Java 25
- Node.js 24
- Docker Desktop (đang chạy)
- [mkcert](https://github.com/FiloSottile/mkcert): chỉ cần khi chạy full hệ thống với HTTPS
- OpenAI API key

## Cài đặt lần đầu

1. Copy `.env.example` thành `.env` ở thư mục gốc rồi điền OpenAI API key (file `.env` không được commit):

   ```
   OPENAI_API_KEY=sk-...
   ```

   Đây là nơi duy nhất cần khai báo biến môi trường. Backend chạy trên máy (IDE, `mvnw`) và Docker Compose đều tự đọc file này.

2. Cài thư viện frontend:

   ```
   cd frontend
   npm install
   ```

3. Tạo chứng chỉ HTTPS cho `localhost` (chỉ cần nếu chạy full hệ thống bằng Docker):

   ```
   mkcert -install
   mkcert -cert-file certs/cert.pem -key-file certs/key.pem localhost 127.0.0.1 ::1
   ```

## Dev hằng ngày

Hạ tầng (MongoDB, Redis, Qdrant) chạy trong Docker. Backend và frontend chạy trực tiếp trên máy để thấy thay đổi ngay.

**1. Bật hạ tầng** (một lần, để chạy suốt; dữ liệu được giữ lại giữa các lần bật/tắt):

```
docker compose up -d mongodb redis qdrant
```

**2. Chạy backend** ở `http://localhost:8080`:

```
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Hoặc chạy class `KnowrepoApplication` từ IDE. Spring Boot DevTools tự khởi động lại app khi code được biên dịch lại.

**3. Chạy frontend** ở `http://localhost:5173`:

```
cd frontend
npm run dev
```

Vite tự cập nhật trình duyệt khi lưu file. Request tới `/api/...` được Vite chuyển sang backend ở `http://localhost:8080`, nên trong code frontend luôn gọi đường dẫn tương đối, ví dụ `axios.get('/api/...')`.

**Tắt hạ tầng** khi không dùng:

```
docker compose stop mongodb redis qdrant
```

## Test

### Backend

Docker phải đang chạy: test dùng Testcontainers để tự bật MongoDB, Redis và Qdrant trong container riêng, không đụng tới dữ liệu dev. Test không gọi OpenAI nên không cần API key.

```
cd backend
./mvnw test                   # Windows: mvnw.cmd test
```

Lần chạy đầu mất vài phút để tải image; các lần sau khoảng 30 giây.

- Test đặt trong `backend/src/test/java/com/knowrepo/`.
- Test cần cả ứng dụng thì dùng `@SpringBootTest` kèm `@Import(TestcontainersConfiguration.class)`, xem `KnowrepoApplicationTests`.

### Frontend

Dùng Vitest và React Testing Library, chạy trên jsdom (không cần trình duyệt).

```
cd frontend
npm test                      # chế độ watch: tự chạy lại khi lưu file
npx vitest run                # chạy một lần
```

- Test đặt cạnh file cần test, tên dạng `*.test.tsx`, ví dụ `src/App.test.tsx`.
- Matcher của jest-dom (`toBeInTheDocument`, ...) đã được nạp sẵn trong `src/setupTests.ts`.

### Trước khi push

CI (GitHub Actions, `.github/workflows/ci.yml`) chạy các bước dưới đây cho mỗi push lên `main` và mỗi pull request. Chạy trước trên máy để không bị fail trên CI:

```
cd backend
./mvnw verify

cd ../frontend
npm run lint
npx vitest run
npm run build
```

## Chạy full hệ thống bằng Docker

Dùng để kiểm tra toàn bộ hệ thống giống môi trường thật: Nginx (HTTPS) → frontend + backend → MongoDB, Redis, Qdrant.

Cần có `.env` và chứng chỉ trong `certs/` (xem [Cài đặt lần đầu](#cài-đặt-lần-đầu)).

```
docker compose up -d --build
```

Mở `https://localhost`. HTTP ở cổng 80 tự chuyển sang HTTPS. Nginx chuyển `/api/...` tới backend (giữ nguyên tiền tố `/api`), các đường dẫn khác tới frontend.

### Cập nhật sau khi sửa

| Đã sửa | Lệnh |
|---|---|
| Code backend (gồm `pom.xml`, `application.properties`) | `docker compose up -d --build backend` |
| Code frontend | `docker compose up -d --build frontend` |
| `nginx/nginx.conf` hoặc `certs/` | `docker compose restart nginx` |
| `compose.yaml` hoặc `.env` | `docker compose up -d` |
| Không chắc | `docker compose up -d --build` |

### Các lệnh khác

```
docker compose logs -f backend    # xem log backend
docker compose ps                 # trạng thái các service
docker compose down               # tắt hệ thống, giữ dữ liệu
docker compose down -v            # tắt hệ thống và XÓA toàn bộ dữ liệu
```

## Lỗi thường gặp

- **Backend khởi động bình thường nhưng lỗi xác thực khi gọi OpenAI**: chưa có `.env` ở thư mục gốc, hoặc `OPENAI_API_KEY` trong đó đang trống.
- **`Port 8080 was already in use`** khi chạy backend: đã có một backend khác đang chạy trên máy (ví dụ một lần chạy từ IDE chưa tắt).
- **Test backend báo không tìm thấy Docker**: Docker Desktop chưa chạy.
