# Admin Service – API & How to Run

## How to run (step by step)

### 1. Start PostgreSQL

- Ensure PostgreSQL is running.
- Create database **webtrak** (if not exists).
- Use the same user/password as in `admin-service/src/main/resources/application.yml` (e.g. `username: postgres`, `password: 12345`).

### 2. Run authorization-service first (to get a JWT)

```powershell
cd authorization-service
mvn spring-boot:run
```

- **Login:** `POST http://localhost:8081/auth/login`  
  Body: `{ "email": "admin@webtrak.com", "password": "admin123" }`
- Copy the **accessToken** from the response. You will use it for all admin-service requests.

### 3. Run admin-service

In a **new terminal**:

```powershell
cd admin-service
mvn spring-boot:run
```

- Base URL: **http://localhost:8083**
- Check it’s up: open **http://localhost:8083** in browser (no auth).

### 4. Call admin APIs (Postman / Insomnia / curl)

- **Header for every request:**  
  `Authorization: Bearer <paste your accessToken here>`
- Base URL: **http://localhost:8083**

---

## Admin responsibilities & endpoints

| Responsibility        | Endpoints |
|------------------------|-----------|
| **Project management** | Create, get, list, update projects (one manager per project). |
| **Allocation management** | Create, get, list by project/user, update allocations (history preserved). |
| **Bench (read-only)**  | List bench entries by user or all (system-managed). |

---

## 1. Projects

**Base path:** `/api/projects`

### Create project

- **Method:** `POST`
- **URL:** `http://localhost:8083/api/projects`
- **Headers:** `Authorization: Bearer <token>`, `Content-Type: application/json`

**Request body:**

```json
{
  "name": "WEBTRAK Portal",
  "managerUserId": 1
}
```

- `name` (required): project name  
- `managerUserId` (optional): user ID of the manager (from auth DB)

**Response (200):**

```json
{
  "id": 1,
  "name": "WEBTRAK Portal",
  "managerUserId": 1
}
```

---

### Get project by ID

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/projects/1`

**Response (200):**

```json
{
  "id": 1,
  "name": "WEBTRAK Portal",
  "managerUserId": 1
}
```

---

### Get all projects

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/projects`

**Response (200):**

```json
[
  {
    "id": 1,
    "name": "WEBTRAK Portal",
    "managerUserId": 1
  },
  {
    "id": 2,
    "name": "Mobile App",
    "managerUserId": null
  }
]
```

---

### Update project

- **Method:** `PUT`
- **URL:** `http://localhost:8083/api/projects/1`
- **Headers:** `Authorization: Bearer <token>`, `Content-Type: application/json`

**Request body:**

```json
{
  "name": "WEBTRAK Portal v2",
  "managerUserId": 2
}
```

**Response (200):** same shape as “Get project by ID”.

---

## 2. Allocations

**Base path:** `/api/allocations`

### Create allocation

- **Method:** `POST`
- **URL:** `http://localhost:8083/api/allocations`
- **Headers:** `Authorization: Bearer <token>`, `Content-Type: application/json`

**Request body:**

```json
{
  "projectId": 1,
  "userId": 2,
  "role": "MANAGER",
  "startDate": "2026-02-01",
  "endDate": null
}
```

- `projectId` (required): project ID  
- `userId` (required): user ID (from auth)  
- `role` (optional): e.g. MANAGER, EMPLOYEE  
- `startDate` (required): `yyyy-MM-dd`  
- `endDate` (optional): `yyyy-MM-dd` or null

**Response (200):**

```json
{
  "id": 1,
  "projectId": 1,
  "userId": 2,
  "role": "MANAGER",
  "startDate": "2026-02-01",
  "endDate": null
}
```

---

### Get allocation by ID

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/allocations/1`

**Response (200):** same shape as create response.

---

### Get allocations by project

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/allocations/project/1`

**Response (200):** array of allocation objects.

---

### Get allocations by user

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/allocations/user/1`

**Response (200):** array of allocation objects.

---

### Update allocation

- **Method:** `PUT`
- **URL:** `http://localhost:8083/api/allocations/1`
- **Headers:** `Authorization: Bearer <token>`, `Content-Type: application/json`

**Request body (all fields optional):**

```json
{
  "projectId": 1,
  "userId": 2,
  "role": "EMPLOYEE",
  "startDate": "2026-02-01",
  "endDate": "2026-12-31"
}
```

**Response (200):** same shape as create response.

---

## 3. Bench (read-only)

**Base path:** `/api/bench`  
Bench is system-managed; these endpoints only return data (no create/update from API).

### Get bench entries by user

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/bench/user/1`

**Response (200):**

```json
[
  {
    "id": 1,
    "userId": 1,
    "startDate": "2026-01-01",
    "endDate": null
  }
]
```

---

### Get all bench entries

- **Method:** `GET`
- **URL:** `http://localhost:8083/api/bench`

**Response (200):** array of bench entry objects (same shape as above).

---

## Quick test order

1. **Login** → get `accessToken` from authorization-service.
2. **Create project** → `POST /api/projects` with `{ "name": "Test Project", "managerUserId": 1 }`.
3. **Get all projects** → `GET /api/projects`.
4. **Create allocation** → `POST /api/allocations` with `projectId`, `userId`, `startDate`.
5. **Get allocations by project** → `GET /api/allocations/project/1`.
6. **Get bench** → `GET /api/bench` (may be empty until system creates bench entries).

Always send **Authorization: Bearer &lt;accessToken&gt;** for `/api/**` requests.
