# nhanTech — SmartTech AI Store

Website thương mại điện tử bán điện thoại và phụ kiện công nghệ tích hợp Spring AI và khai phá dữ liệu SPMF, xây dựng theo kiến trúc **Modular Monolith**.

## Cấu trúc thư mục
- `backend/` — Spring Boot 3.4 (Java 21, Spring Modulith, Spring Security + HTTP-only Session, Flyway, PostgreSQL)
- `frontend/` — React + TypeScript + Vite + Tailwind CSS (Storefront & Admin UI tiếng Việt)
- `docs/` — Quyết định Phase 0 ([`PHASE0_DECISIONS.md`](docs/PHASE0_DECISIONS.md)), đặc tả API ([`API_SPEC_MVP.md`](docs/API_SPEC_MVP.md)), hướng dẫn vận hành & demo MVP ([`RUNBOOK_MVP.md`](docs/RUNBOOK_MVP.md))
- `docker-compose.yml` — PostgreSQL (`pgvector:pg16`) + Mailpit (xem OTP email local)

## Chạy môi trường phát triển (Local Dev)

### 1. Khởi động Database & Mailpit (Docker Desktop)
```bash
copy .env.example .env
docker compose up -d
```
- **PostgreSQL:** `localhost:5432` (db: `nhantech`)
- **Mailpit Web UI (xem mã OTP email):** http://localhost:8025

### 2. Chạy Backend (Spring Boot)
```bash
cd backend
mvn spring-boot:run
```
- **API:** http://localhost:8080
- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **Tài khoản Admin seed mặc định:** xem `ADMIN_SEED_EMAIL` / `ADMIN_SEED_PASSWORD` trong `.env.example`

### 3. Chạy Frontend (React)
```bash
cd frontend
pnpm install
pnpm dev
```
- **Web App:** http://localhost:5173
