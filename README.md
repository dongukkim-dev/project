# SpringBoot + Jpa 를 사용한 배달 주문 웹 구현

일반 사용자, 음식점의 상호작용을 통한 배달 및 주문 시스템을 웹으로 구현한 프로젝트입니다.

Java 17과 Spring Boot 3.1.5로 만든 REST API 서버이며, 회원, 가게, 메뉴, 장바구니, 주문, 리뷰, 찜, 매출 기능을 제공합니다.

## 사용한 기술 스택

| 구분 | 사용 기술 |
|---|---|
| 프런트엔드 | React |
| 데이터 | Spring Data JPA, QueryDSL 5, MySQL, H2, p6spy |
| 인증 | Spring Security, JWT (jjwt 0.9.1), Google OAuth2 |
| 실시간 알림 | SSE (`SseEmitter`) |
| 파일 | 로컬 디스크 저장 |
| API 문서 | springdoc Swagger UI |

## 시스템 구성도
<img width="900" height="600" alt="시스템 구성도" src="https://github.com/user-attachments/assets/1eef5154-ab83-4760-962e-423aebc7602f" />


## 프로젝트 구조

```
src/main/java/com/example/project
├── config       # 보안, JWT, OAuth2, 파일 업로드, Swagger
├── controller   # REST API, SSE
├── service      # 비즈니스 로직
├── repository   # JPA, QueryDSL
├── domain       # 엔티티
├── dto          # 요청·응답 객체
├── util         # 쿠키, 인증 정보
└── InitDb.java  # 테스트 데이터
```

## 주요 API

| 기능 | 메서드와 경로 |
|---|---|
| 회원 | `POST·GET /api/users`, `GET·PUT·DELETE /api/user` |
| 인증 | `POST /api/login`, `POST /api/token` |
| 가게 | `POST /api/store`, `GET /api/stores`, `GET·PUT·DELETE /api/store/{id}` |
| 메뉴 | `GET /api/items`, `GET·POST·PUT·DELETE /api/items/{id}`, `GET /api/item/{itemId}` |
| 장바구니 | `POST /api/cart` |
| 주문 | `POST·GET /api/orders`, `GET·DELETE /api/orders/{id}`, `PATCH /api/orders/{id}/{status}` |
| 알림 | `GET /api/connect` (SSE) |
| 리뷰 | `POST /api/review/{orderId}`, `GET /api/review/{storeId}`, `PUT·DELETE /api/review/{id}` |
| 찜 | `GET /api/bookmark`, `GET·POST·DELETE /api/bookmark/{id}` |
| 매출 | `GET /api/sales`, `GET /api/sales/{storeId}` |
| 블로그 | `POST·GET /api/articles`, `GET·PUT·DELETE /api/articles/{id}` |

`{id}`의 의미는 경로마다 다릅니다. `GET·POST /api/items/{id}`와 `GET /api/orders/{id}`는 가게 ID이고, `PUT·DELETE /api/items/{id}`는 메뉴 ID입니다.
