# 🏘️ ApnaArea — Hyperlocal Community Platform

> Connecting real neighbors. Building trusted communities.

**ApnaArea** is a hyperlocal neighborhood platform built for India,
inspired by Nextdoor. Residents join their locality, interact with
real verified neighbors, discover local events, buy/sell in the
neighborhood marketplace, and participate in community governance
— all tied to real identity (name + mobile number).

🔗 **Live Demo:** [apna-area-hyper-local.vercel.app](https://apna-area-hyper-local.vercel.app)

---

## ✨ Features

- 🔐 **Auth** — Register/Login with JWT (access + refresh tokens)
- 🏙️ **Neighborhoods** — Create or join localities by pincode
- 📰 **Community Feed** — Post, comment, like within your neighborhood
- 🛒 **Local Marketplace** — Buy/sell with verified neighbors
- 📅 **Neighborhood Events** — Create events, RSVP, attend
- 👤 **Public Profiles** — Real name, real identity, no anonymity
- 👥 **Follow System** — Follow neighbors, see their activity
- 💬 **Direct Messages** — DM any member (block feature included)
- 🚨 **Report System** — Report posts/comments, auto-hide on threshold
- 🛡️ **Role-Based Moderation** — Neighborhood creator becomes Moderator
  (Reddit-style), can promote Residents

---

## 🛠️ Tech Stack

### Frontend
| Tech | Purpose |
|---|---|
| React 18 + TypeScript | UI framework |
| Tailwind CSS | Styling |
| React Router v6 | Client-side routing |
| Axios | HTTP client |
| Vite | Build tool |

### Backend
| Tech | Purpose |
|---|---|
| Java 21 | Language |
| Spring Boot 3.3 | Framework |
| Spring Security + JWT | Authentication & Authorization |
| Spring Data JPA + Hibernate | ORM |
| PostgreSQL | Primary database |
| Flyway | Database migrations |
| MapStruct | DTO mapping |
| Redis | Caching |
| Lombok | Boilerplate reduction |
| SpringDoc OpenAPI | Swagger UI |

### Infrastructure
| Tech | Purpose |
|---|---|
| Docker + Docker Compose | Containerization |
| AWS EC2 + Nginx | Hosting & reverse proxy |
| GitHub Actions | CI/CD |
| Cloudinary | Image storage |
| Vercel | Frontend deployment |

---

## 🚀 Getting Started

### Prerequisites
- Node.js 18+
- Java 21
- PostgreSQL
- Redis

### Frontend Setup

```bash
# Clone the repo
git clone https://github.com/codes4shiva/ApnaArea_HyperLocal.git
cd ApnaArea_HyperLocal

# Install dependencies
npm install

# Setup environment variables
cp .env.example .env.local
# Add your GEMINI_API_KEY in .env.local

# Run development server
npm run dev
```

### Backend Setup

```bash
cd java-backend

# Configure your DB credentials in
# src/main/resources/application-local.yml

# Run with Maven
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

---

## 🔑 Environment Variables

Copy `.env.example` to `.env.local` and fill in the values:

```env
# Gemini AI (required)
VITE_GEMINI_API_KEY=your_gemini_api_key_here

# Backend API
VITE_API_BASE_URL=http://localhost:8080/api/v1

# Cloudinary (image uploads)
VITE_CLOUDINARY_CLOUD_NAME=your_cloud_name
VITE_CLOUDINARY_UPLOAD_PRESET=your_upload_preset
```




---

## 🔒 Security

This section outlines the security measures implemented to protect user data and prevent abuse.

### Authentication & Token Management

- **JWT (JSON Web Tokens):** Stateless authentication using HS256 symmetric signing
  - Access Token: 15-minute expiry
  - Refresh Token: 7-day expiry with automatic rotation on use
  - Tokens stored in httpOnly cookies (SameSite=Lax) scoped to `/api/v1/auth`
- **Password Hashing:** BCrypt with cost factor 12 (adaptive, slow by design)
- **OTP Verification:**
  - SHA-256 hashing for OTP storage (never plain text)
  - 10-minute expiration per OTP
  - 5 failed attempts before cooldown
  - 60-second rate limit between resends to prevent brute-force

### Abuse Protection

- **Rate Limiting:** Per-email and per-IP limits (Bucket4j + Caffeine cache)
  - Register/Forgot-password/Resend-OTP: 3 per 10min per email, 10 per hour per IP
  - Verify-OTP: 5 per 10min per email
  - Login: 5 failed attempts per 15min per email+IP
  - General API: 120 requests per minute per IP
  - 429 responses include `Retry-After` header (seconds)
- **User Enumeration Prevention:**
  - Already-verified emails receive no OTP on registration (prevents spam/enumeration)
  - Non-existent emails on resend/forgot-password return success without error details

### Database & Access Control

- **Row-Level Security (RLS):** PostgreSQL enforces user isolation
  - Users can only view/edit their own posts, comments, messages, followers
  - Neighborhood creators see moderation data for their locality
- **Secrets Management:**
  - No secrets hardcoded (`.env` is `.gitignored`)
  - All secrets from environment variables at runtime
  - `application-local.yml` committed as `application-local.example.yml` with placeholders

### HTTP Security Headers

- **X-Content-Type-Options: nosniff** — Prevent MIME-sniffing attacks
- **X-Frame-Options: SAMEORIGIN** — Prevent clickjacking
- **Referrer-Policy: strict-origin-when-cross-origin** — Limit referrer leakage
- **Strict-Transport-Security: max-age=31536000** — Force HTTPS (1 year)
- **CSP: default-src 'self'** — Restrict content sources

### Request & Response Security

- **Request Size Limits:** 10MB max (multipart and regular requests)
- **Stack Trace Masking:** Internal exceptions don't leak to clients (generic "Internal Server Error")
- **CORS:** Whitelist allowed origins; credentials only for trusted origins
- **Error Messages:** Generic responses for auth failures (no "user not found" hints)
- **No Logging:** Passwords, OTPs, and tokens never logged (all @Transient in domain models)

### Deployment & Infrastructure

- **HTTPOnly Cookies:** Refresh tokens in httpOnly cookies (safe from XSS)
- **SameSite=Lax:** Cookies only sent to same-site requests (CSRF mitigation)
- **HTTPS Only:** Secure flag on all cookies; TLS enforced on production
- **Stateless Architecture:** No server-side session state; scaling-friendly

### Future Hardening (Post-MVP)

- Redis for distributed rate limiting (single-instance Caffeine is documented as MVP)
- 2FA (TOTP) for account security
- Email verification on login from new device
- IP whitelisting for sensitive operations
- Real-time abuse dashboard for moderators
