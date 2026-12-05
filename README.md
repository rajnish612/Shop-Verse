# Shop-Verse

## 🎥 Project Demo

[Watch Shop-Verse Demo on YouTube](https://youtu.be/w4P-esdk18Y)

Shop-Verse is a single-vendor e-commerce application with a customer storefront and an administrator workspace. The frontend is a React and TypeScript single-page application; the backend is a Spring Boot REST API backed by PostgreSQL and Redis.

## Features

### Storefront

- Browse, search, and filter products by category, price, rating, stock, and product attributes.
- View product details, deals, ratings, and customer reviews.
- Create an account, verify an email address, sign in with email/password or Google, and recover a password.
- Manage a cart, saved addresses, and account profile.
- Apply coupons and place orders using Razorpay.
- Review order history and order status.
- Use the AI shopping assistant and product summaries.

### Administration

- View dashboard and revenue information.
- Manage products, product images, categories, attributes, coupons, users, and orders.
- Update order status and manage user roles and account status.

## Technology

| Area | Technologies |
| --- | --- |
| Frontend | React, TypeScript, Vite, React Router, Tailwind CSS, Axios |
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA, Spring AI |
| Database | PostgreSQL |
| Cache | Redis |
| Integrations | Google OAuth, SMTP email, Razorpay, Groq API, Cloudinary |
| Deployment | Dockerfiles for the frontend and backend |

## Repository layout

```text
.
├── frontend/
│   ├── src/
│   │   ├── app/          # Routes, layouts, and authentication provider
│   │   ├── features/     # Storefront, account, checkout, and admin screens
│   │   └── shared/       # API clients, types, UI, and utilities
│   ├── Dockerfile
│   └── package.json
└── server/
    ├── src/main/java/com/server/server/
    │   ├── config/       # Security, integrations, and startup data seeding
    │   ├── controller/  # REST API endpoints
    │   ├── dto/          # API request and response types
    │   ├── entity/       # JPA entities
    │   ├── repository/   # Persistence layer
    │   └── service/      # Business logic
    ├── src/main/resources/application.yaml
    ├── Dockerfile
    └── pom.xml
```

## Prerequisites

- Node.js 22 or later and npm.
- Java 21.
- PostgreSQL.
- Redis.
- API credentials for the integrations you plan to use (see [Configuration](#configuration)).

The backend defaults to PostgreSQL at `localhost:5432`, database `e-commerce`, username `postgres`, and password `user`; Redis defaults to `localhost:6379`. Create the database before starting the API, or override the connection settings with environment variables.

## Configuration

### Frontend

Create `frontend/.env.local`:

```dotenv
VITE_API_URL=http://localhost:8000
VITE_CLOUDINARY_CLOUD_NAME=your-cloud-name
VITE_CLOUDINARY_UPLOAD_PRESET=your-unsigned-upload-preset
```

`VITE_API_URL` is the backend origin; the frontend appends `/api` to it. The Cloudinary settings are needed for product and profile image uploads. Vite embeds `VITE_*` values into the client bundle, so do not put private credentials in these variables.

### Backend

Set these environment variables for the backend process:

| Variable | Required | Purpose |
| --- | --- | --- |
| `EMAIL_USERNAME` | Yes | SMTP account used to send verification and password recovery email |
| `EMAIL_PASSWORD` | Yes | SMTP password or provider app password |
| `GROQ_API_KEY` | Yes | API key for the AI assistant and product summaries |
| `GOOGLE_CLIENT_ID` | Yes | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | Yes | Google OAuth client secret |
| `JWT_SECRET` | Yes | Secret used to sign and verify JWTs; use a strong secret of at least 32 bytes |
| `RAZORPAY_KEY_ID` | Yes | Razorpay API key ID |
| `RAZORPAY_KEY_SECRET` | Yes | Razorpay API key secret |
| `SPRING_DATASOURCE_URL` | No | JDBC URL; defaults to `jdbc:postgresql://localhost:5432/e-commerce` |
| `SPRING_DATASOURCE_USERNAME` | No | PostgreSQL username; defaults to `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | No | PostgreSQL password; defaults to `user` |
| `SPRING_DATA_REDIS_HOST` | No | Redis host; defaults to `localhost` |
| `SPRING_DATA_REDIS_PORT` | No | Redis port; defaults to `6379` |
| `SPRING_DATA_REDIS_PASSWORD` | No | Redis password; defaults to empty |
| `SPRING_DATA_REDIS_SSL_ENABLED` | No | Enable Redis TLS; defaults to `false` |
| `PORT` | No | Backend HTTP port; defaults to `8000` |
| `FRONTEND_URL` | No | Frontend origin for CORS and OAuth redirects; defaults to `http://localhost:5173` |
| `GOOGLE_REDIRECT_URI` | No | Google OAuth callback; defaults to `http://localhost:8000/login/oauth2/code/google` |
| `MAIL_HOST` | No | SMTP host; defaults to `smtp.gmail.com` |
| `MAIL_PORT` | No | SMTP port; defaults to `587` |
| `JWT_COOKIE_SECURE` | No | Cookie secure setting used by the logout response; defaults to `false` |
| `JWT_COOKIE_SAME_SITE` | No | Cookie SameSite setting used by the logout response; defaults to `Lax` |

The required integration credentials have no application defaults. Configure them as environment variables in your shell, IDE, container, or hosting provider's secret manager. Do not commit credentials or place server secrets in frontend variables.

For Google sign-in, register the backend callback URL with the Google OAuth client. For local development, the redirect URI is `http://localhost:8000/login/oauth2/code/google`. Set `FRONTEND_URL` to the exact origin serving the frontend so CORS and post-login redirects point to the right application.

## Run locally

Start PostgreSQL and Redis, create the `e-commerce` database, and configure the required backend variables first.

### 1. Start the backend

From the repository root, in PowerShell:

```powershell
Set-Location .\server
$env:EMAIL_USERNAME = "your-smtp-account"
$env:EMAIL_PASSWORD = "your-smtp-password"
$env:GROQ_API_KEY = "your-groq-api-key"
$env:GOOGLE_CLIENT_ID = "your-google-client-id"
$env:GOOGLE_CLIENT_SECRET = "your-google-client-secret"
$env:JWT_SECRET = "replace-with-a-strong-secret-at-least-32-bytes"
$env:RAZORPAY_KEY_ID = "your-razorpay-key-id"
$env:RAZORPAY_KEY_SECRET = "your-razorpay-key-secret"
.\mvnw.cmd spring-boot:run
```

Override the database and Redis variables in the same shell if your local services use different credentials or addresses. The backend listens on `http://localhost:8000` by default.

The backend seeds initial categories, product attributes, and products when it starts. The application uses JPA schema updates and configures SQL initialization in `application.yaml`; use a disposable database for local experimentation.

### 2. Start the frontend

In another terminal:

```powershell
Set-Location .\frontend
npm ci
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). Ensure `frontend/.env.local` is configured before starting Vite.

## API overview

The backend serves JSON endpoints under `/api`:

| Prefix | Purpose |
| --- | --- |
| `/api/auth` | Registration, login, email verification, password recovery, current user, logout |
| `/api/product` | Product listing/search, product details, and deals |
| `/api/category` | Category listing and administration |
| `/api/attributes` | Product attribute listing and administration |
| `/api/cart` | Cart items and quantity changes |
| `/api/address` | Customer addresses |
| `/api/order` | Order creation, history, status, cancellation, and payment |
| `/api/coupon` | Coupon lookup, management, and used coupons |
| `/api/review` | Product reviews |
| `/api/user` | User management, profile, email change, and avatar |
| `/api/dashboard` | Admin dashboard and revenue data |
| `/api/ai` | AI chat and product summaries |

Most customer-specific operations require authentication. Administrative operations are protected by role-based authorization.

## Useful commands

### Frontend

Run these from `frontend/`:

```bash
npm run dev       # Start the Vite development server
npm run build     # Type-check and create the production bundle
npm run lint      # Run ESLint
npm run preview   # Serve the production bundle locally
```

### Backend

Run these from `server/`:

```bash
./mvnw spring-boot:run   # Start the API (Linux/macOS)
./mvnw test              # Run backend tests
./mvnw package           # Package the backend
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Docker

The repository provides separate Dockerfiles; there is no Compose configuration.

Build the backend image from the repository root:

```bash
docker build -t shop-verse-server ./server
```

Run it with the backend environment variables configured in the container. The PostgreSQL and Redis hosts must be reachable from the container; `localhost` inside a container refers to that container, not the host machine.

Build the frontend image with its Vite values (these are build-time values):

```bash
docker build -t shop-verse-frontend \
  --build-arg VITE_API_URL=https://api.example.com \
  --build-arg VITE_CLOUDINARY_CLOUD_NAME=your-cloud-name \
  --build-arg VITE_CLOUDINARY_UPLOAD_PRESET=your-unsigned-upload-preset \
  ./frontend
```

The frontend image serves the static application through Nginx on port `80`. Configure `VITE_API_URL` as a URL reachable by the user's browser, not merely by the frontend container.

## Production notes

- Use strong, unique secrets and managed secret storage for all backend credentials.
- Use HTTPS and verify cookie security, CORS origins, OAuth callback URLs, and payment provider settings before deployment. Login and Google OAuth currently set cookie attributes directly, so review cookie issuance as well as the logout settings before production.
- Configure production database and Redis connection values explicitly; do not rely on the local defaults.
- Cloudinary's upload preset is exposed in the client bundle; configure it as an unsigned preset with appropriate upload restrictions.
- The frontend is a client-rendered SPA; the included Nginx configuration serves `index.html` for client-side routes.
