# ShiXun 用户管理服务 API 文档

## 基础信息

| 项目 | 说明 |
|---|---|
| 基础地址 | `http://localhost:8080` |
| 认证方式 | JWT Bearer Token (24小时有效, 记住登录30天) |
| 默认管理员 | admin / admin123 |
| 数据格式 | JSON |

## 鉴权方式

所有受保护接口需要在请求头中携带 Token：

```
Authorization: Bearer <your_jwt_token>
Content-Type: application/json
```

---

## 1. 认证接口 (公开)

### 1.1 用户注册

```
POST /api/auth/register
```

**请求体：**

```json
{
  "username": "string (3-50字符, 必填)",
  "password": "string (6-100字符, 必填)",
  "email": "string (邮箱格式, 必填)",
  "nickname": "string (可选)"
}
```

**成功响应 (200)：**

```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "expiresIn": 86400000,
    "user": {
      "id": 1,
      "username": "testuser",
      "email": "test@example.com",
      "phone": "",
      "nickname": "testuser",
      "avatar": "https://ui-avatars.com/api/...",
      "role": "USER",
      "createdAt": "2025-01-01T00:00:00"
    }
  }
}
```

**错误响应 (400)：**

```json
{
  "code": 400,
  "message": "用户名已存在",
  "data": null
}
```

### 1.2 用户登录

```
POST /api/auth/login
```

**请求体：**

```json
{
  "username": "string (必填)",
  "password": "string (必填)",
  "rememberMe": "boolean (可选, 默认false)"
}
```

**成功响应 (200)：** 同注册响应格式

---

## 2. 个人信息接口 (需登录)

### 2.1 获取个人信息

```
GET /api/profile
```

**成功响应 (200)：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "testuser",
    "email": "test@example.com",
    "phone": "",
    "nickname": "testuser",
    "avatar": "https://ui-avatars.com/api/...",
    "role": "USER",
    "createdAt": "2025-01-01T00:00:00"
  }
}
```

### 2.2 更新个人信息

```
PUT /api/profile
```

**请求体：**

```json
{
  "nickname": "新昵称",
  "email": "new@example.com",
  "phone": "13800138000"
}
```

---

## 3. 管理员接口 (需 ADMIN 角色)

### 3.1 用户列表

```
GET /api/admin/users?page=0&size=20
```

**成功响应 (200)：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "content": [ { "用户对象" } ],
    "totalElements": 10,
    "totalPages": 1,
    "page": 0,
    "size": 20
  }
}
```

### 3.2 修改用户

```
PUT /api/admin/users/{id}
```

**请求体：**

```json
{
  "nickname": "新昵称",
  "email": "new@example.com",
  "phone": "13800138000",
  "role": "USER | ADMIN",
  "status": "ACTIVE | DISABLED"
}
```

### 3.3 删除用户

```
DELETE /api/admin/users/{id}
```

**成功响应：**

```json
{ "code": 200, "message": "删除成功", "data": null }
```

### 3.4 审计日志

```
GET /api/admin/audit-logs?page=0&size=20
```

**成功响应：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "content": [
      {
        "id": 1,
        "operator": "admin",
        "action": "CREATE | UPDATE | DELETE | LOGIN",
        "targetType": "USER",
        "targetId": 1,
        "detail": "用户注册：testuser / test@example.com",
        "ipAddress": "127.0.0.1",
        "createdAt": "2025-01-01T00:00:00"
      }
    ],
    "totalElements": 5,
    "totalPages": 1,
    "page": 0,
    "size": 20
  }
}
```

### 3.5 健康检查

```
GET /api/health
```

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "status": "UP",
    "time": "2025-01-01T00:00:00",
    "version": "1.0.0",
    "service": "ShiXun User Server"
  }
}
```

---

## 4. 错误码说明

| 状态码 | 含义 |
|---|---|
| 200 | 成功 |
| 400 | 请求参数错误 / 业务错误 |
| 401 | 未登录 / Token 无效 |
| 403 | 没有权限（非管理员访问管理员接口） |
| 500 | 服务器内部错误 |

---

## 5. 启动方式

```bash
cd user-server
./gradlew bootRun
```

服务默认在 `http://localhost:8080` 启动。H2 控制台在 `http://localhost:8080/h2-console`。

**Android 真机调试：** 修改 `RetrofitClient.kt` 中的默认地址为电脑局域网 IP。
