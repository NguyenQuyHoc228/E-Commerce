# 🛒 E-Commerce Web Application

A full-stack **MVC e-commerce platform** built with **Spring Boot 2** and **Thymeleaf**, supporting 3 user roles with complete shopping flow and VNPay payment integration.

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 11 |
| Framework | Spring Boot 2.6.7 |
| Template Engine | Thymeleaf + Thymeleaf Security Extras |
| Security | Spring Security (Session-based Auth) |
| ORM | JPA / Hibernate |
| Database | MySQL 8.0 |
| Payment | VNPay Payment Gateway |
| Infrastructure | Docker (MySQL container) |
| Build Tool | Maven |

---

## ✨ Features

✅ **3 User Roles** — Customer, Seller, Admin with role-based access control

✅ **Shopping Cart** — Add/remove products, cart persisted via `Bill` entity (status `-1`)

✅ **Order Management** — Complete order flow from cart → checkout → confirmed (status `1`)

✅ **VNPay Integration** — Real payment gateway with HMAC-SHA512 signature verification

✅ **Seller Dashboard** — Product CRUD, category management, order tracking

✅ **Admin Dashboard** — Revenue statistics, user management, system overview

✅ **Product Management** — Product images, product details, category filtering

✅ **User Profile** — Manage personal info, shipping addresses, payment cards

✅ **Session-based Authentication** — Login, logout, register with Spring Security

---

## 👥 User Roles

| Role | Access |
|---|---|
| **Customer** (role = 1) | Browse products, manage cart, checkout, view orders |
| **Seller** (role = 2) | Manage own products, categories, view orders |
| **Admin** (role = 3) | Manage all users, view revenue statistics, system management |

---

## 🗄 Database Schema

```
User ──────── CustomerInfo    (1-1: personal details)
User ──────── Address         (1-N: shipping addresses)
User ──────── Card            (1-N: payment cards)
User ──────── Bill            (1-N: orders)
Bill ─────── BillDetail       (1-N: order line items — composite key: bill_id + product_id)
BillDetail ── Product         (N-1)
Product ───── Category        (N-1)
Product ───── ProductDetail   (1-1: description, material)
Product ───── ProductImage    (1-N: product images)
```

**Bill Status:**
```
status = -1 → In cart (not yet paid)
status =  1 → Paid successfully
```

---

## 💳 VNPay Payment Flow

```
User clicks "Pay with VNPay"
        ↓
Server builds payment URL + signs with HMAC-SHA512
        ↓
Redirect to VNPay sandbox
        ↓
User completes payment
        ↓
VNPay callbacks to /vnpay-payment-return
        ↓
Server verifies signature
        ↓
responseCode == "00" → Update Bill status -1 → 1 ✅
```

---

## 🌐 Main Endpoints

| Method | URL | Description | Role |
|---|---|---|---|
| GET | `/` | Homepage, product listing | Public |
| GET | `/products/{id}` | Product detail | Public |
| GET | `/search` | Search products | Public |
| POST | `/login` | Login | Public |
| POST | `/register` | Register | Public |
| POST | `/add-to-cart` | Add to cart | Customer |
| POST | `/remove-cart` | Remove from cart | Customer |
| GET | `/payment` | Checkout page | Customer |
| POST | `/submit-vnpay-payment` | Initiate VNPay payment | Customer |
| GET | `/vnpay-payment-return` | VNPay callback | System |
| GET | `/seller/dashboard` | Seller dashboard | Seller |
| GET | `/seller/products` | Manage products | Seller |
| GET | `/admin/dashboard` | Admin dashboard | Admin |
| GET | `/admin/users` | Manage users | Admin |

---

## 🚀 How to Run

### Prerequisites
- Java 11+
- MySQL 8.0
- Docker (optional, for MySQL container)
- Maven

### 1. Run MySQL with Docker
```bash
docker run --name mysql-ecommerce \
  -e MYSQL_ROOT_PASSWORD=12345 \
  -e MYSQL_DATABASE=project_final_oop \
  -p 3306:3306 \
  -d mysql:8.0
```

### 2. Or create database manually
```sql
CREATE DATABASE project_final_oop
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```

### 3. Configure application.properties
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/project_final_oop
spring.datasource.username=root
spring.datasource.password=your_password
spring.jpa.hibernate.ddl-auto=update

# VNPay config (sandbox)
vnpay.tmnCode=YOUR_TMN_CODE
vnpay.hashSecret=YOUR_HASH_SECRET
vnpay.payUrl=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
vnpay.returnUrl=http://localhost:8080/vnpay-payment-return
```

### 4. Run project
```bash
mvn spring-boot:run
```

App runs at: **http://localhost:8080**

---

## 🔐 Security Note

> ⚠️ This project stores passwords as plain text — intended for learning purposes only.  
> In production, always hash passwords using **BCrypt** or similar algorithms.  
> See [identity-service](https://github.com/NguyenQuyHoc228/identity-service) for a secure implementation.

---

## 📁 Project Structure

```
src/main/java/
└── projectFile/webapp/FinalProjectOOP/
    ├── controllers/          # MVC Controllers (Web, Cart, Payment, Seller, Admin)
    ├── models/               # JPA Entities (User, Product, Bill, BillDetail...)
    ├── models/keys/          # Composite Keys (BillDetailKey)
    ├── repository/           # Spring Data JPA Repositories
    ├── services/             # Business Logic Interfaces
    ├── services/implement/   # Service Implementations
    └── config/               # Spring Security Config, Web Config
```

---

## 👨‍💻 Author

**Nguyen Quy Hoc**  
GitHub: [NguyenQuyHoc228](https://github.com/NguyenQuyHoc228)
