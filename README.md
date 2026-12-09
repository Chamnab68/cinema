# CinemaGo – Spring Boot movie ticket booking + Admin dashboard

Stack: Java 17, Spring Boot 3.3, Thymeleaf (**Fragments**), Spring Security, Spring Data JPA, PostgreSQL / MySQL, ZXing (QR), Docker.

## Run with Docker (easiest)
    docker compose up --build                              # PostgreSQL
    docker compose -f docker-compose.mysql.yml up --build  # MySQL
Open http://localhost:8080

## Run in IntelliJ
1. File > Open > select this folder (pom.xml). Wait for Maven import. Enable Lombok annotation processing if asked.
2. Start only the database:  `docker compose up db`
3. Run `CinemaGoApplication`.
   - MySQL instead: `docker compose -f docker-compose.mysql.yml up db`, then add VM/program arg `--spring.profiles.active=mysql`.
   - Custom DB: env vars DB_URL, DB_USER, DB_PASSWORD.

## Demo accounts (seeded on first run)
| Role  | Email               | Password |
|-------|---------------------|----------|
| Admin | admin@cinemago.com  | admin123 |
| User  | user@cinemago.com   | user123  |

Admin dashboard: http://localhost:8080/admin (manage movies, cinemas, showtimes, bookings, users).
Change the demo passwords before deploying anywhere public.

## Fragments
- `templates/fragments/layout.html`: head, navbar, footer, flash, movieCard, statusBadge
- `templates/admin/fragments.html`: sidebar, pageHeader

## Flow
Home → Movie detail → Showtime → Select seats → Payment (ABA / ACLEDA / Card) → Scan to pay (KHQR QR) → Confirm → Ticket (QR).
Note: the QR/Confirm step is a demo. Real payments need the bank's API/webhook (ABA PayWay, Bakong KHQR).
