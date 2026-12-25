# 24 — Postman Testing Guide

Set Postman collection variable `baseUrl = http://localhost:8080/api` and `token` after login.

1. **Register & Login Customer:**
   - `POST {{baseUrl}}/auth/register` → `201 Created`
   - `POST {{baseUrl}}/auth/login` → copy `data.token` into `{{token}}`
2. **Create Branch & Manager (`ADMIN` token):**
   - `POST {{baseUrl}}/branches` with valid `latitude`/`longitude` → `201 Created`
   - `POST {{baseUrl}}/branches/managers` with `branchId` → `201 Created`
3. **Create Technician & Start Duty (`BRANCH_MANAGER` then `TECHNICIAN`):**
   - `POST {{baseUrl}}/technicians` → copy `temporaryPassword`
   - Login as technician → `POST {{baseUrl}}/auth/change-password`
   - `POST {{baseUrl}}/technicians/duty/start` with `{ "latitude": 23.81, "longitude": 90.41 }`
4. **File Complaint & Verify Auto-Offer (`CUSTOMER`):**
   - `POST {{baseUrl}}/customer-portal/complaints` with nearby `latitude`/`longitude` → `201 Created`
   - As technician: `GET {{baseUrl}}/technicians/assignments/pending` → `POST {{baseUrl}}/technicians/assignments/{id}/accept`
5. **Repair & Feedback:**
   - Technician: `POST .../start` → `POST .../repair-records` → `POST .../parts` → `POST .../resolve`
   - Customer: `POST {{baseUrl}}/customer-portal/complaints/{id}/feedback` → `POST .../close`
