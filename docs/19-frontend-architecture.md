# 19 — Frontend Architecture

The frontend (`crm-frontend`) is a React 19 + Vite 8 Single Page Application using React Router v7, Axios, Tailwind CSS v4, and Leaflet (`react-leaflet`).

## Core Infrastructure
- **Authentication State (`src/context/AuthContext.tsx`):** Stores `token` and normalized `user` (`email`, `role`, `mustChangePassword`) in `localStorage`/`sessionStorage`. On boot, if a token exists, it calls `GET /api/test/roles/whoami` (`authApi.whoami`) to verify the session and sync role authorities.
- **HTTP Client (`src/api/axiosClient.ts`):**
  - Base URL: `VITE_API_BASE_URL ? ${VITE_API_BASE_URL}/api : '/api'`.
  - Request interceptor attaches `Authorization: Bearer <token>`.
  - Response interceptor clears auth storage and redirects to `/login?expired=true` on `401`, and redirects to `/change-password` on `403` `"Password Change Required"`.
  - Exports `getApiErrorMessage`, `getFieldErrors`, and `getLocationTrackingErrorMessage` (distinct `401`/`403`/network messages).
- **Route Protection (`src/components/layout/ProtectedRoute.tsx`):** Enforces authentication, `mustChangePassword` lock, and `allowedRoles` matching, redirecting unauthorized users to `/not-authorized`.
- **Navigation (`src/components/layout/Sidebar.tsx`):** Dynamically builds sidebar navigation items based on `ADMIN`, `BRANCH_MANAGER`, `TECHNICIAN`, or `CUSTOMER`.
