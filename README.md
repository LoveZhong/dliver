# Express Station - 快递驿站管理系统

一套面向快递驿站的 **B/S 架构业务管理系统**，覆盖快递入库、取件、查询、数据统计、员工管理等完整业务流程。

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-green.svg)](https://spring.io/projects/spring-boot)
[![Vue 3](https://img.shields.io/badge/Vue-3.5-blue.svg)](https://vuejs.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-orange.svg)](https://www.mysql.com/)

---

## 功能特性

| 模块 | 功能 |
|------|------|
| 快递入库 | 批量录入快递信息，自动生成 6 位取件码，自动分配 ABC 区域货架 |
| 快递取件 | 取件码/手机号双方式取件，支持代取件登记与记录追溯 |
| 快递查询 | 多条件组合检索（单号/手机号/状态/时间），支持详情/编辑/退回/标记异常 |
| 数据统计 | ECharts 可视化图表（趋势图/占比图/柱状图），支持 Excel 导出 |
| 员工管理 | 三级角色体系（管理员/员工/取件人），增删改查 + 状态管理 |
| 系统运维 | 数据库备份恢复、数据完整性校验、密码重置审批工作流、操作日志审计 |

## 技术栈

```
后端：Spring Boot 2.7  +  MyBatis-Plus  +  MySQL 8.0  +  JWT  +  BCrypt  +  Apache POI
前端：Vue 3  +  Vite  +  Element Plus  +  ECharts  +  Axios  +  Vue Router
部署：Nginx 反向代理  +  云服务器（腾讯云/阿里云等）
```

## 项目结构

```
dliver/
├── express-backend/          # Spring Boot 后端
│   ├── src/main/java/com/express/
│   │   ├── controller/       # 控制器层（API 接口）
│   │   ├── service/          # 业务逻辑层
│   │   ├── mapper/           # MyBatis-Plus 数据访问层
│   │   ├── entity/           # 实体类
│   │   ├── dto/              # 数据传输对象
│   │   ├── config/           # 配置类（JWT/CORS/Web安全）
│   │   └── util/             # 工具类（JWT/BCrypt/响应封装）
│   └── src/main/resources/
│       ├── application.yml.example    # 配置文件模板（复制为 .yml 使用）
│       └── init.sql                   # 数据库初始化脚本
│
├── express-frontend/         # Vue 3 前端
│   ├── src/
│   │   ├── api/              # API 接口定义 & Axios 封装
│   │   ├── views/            # 页面组件（登录/入库/取件/查询/统计...）
│   │   ├── layout/           # 布局组件（管理端/取件人端）
│   │   ├── router/           # 路由配置（含权限守卫）
│   │   └── App.vue           # 根组件（含全局错误边界）
│   └── package.json
│
├── .gitignore                # Git 忽略规则（已排除敏感配置）
├── init.sql                  # 完整数据库初始化脚本
└── README.md                 # 本文档
```

## 快速开始

### 前置要求

- [JDK 17+](https://adoptium.net/)
- [Maven 3.6+](https://maven.apache.org/download.cgi)
- [Node.js 18+](https://nodejs.org/)
- [MySQL 8.0+](https://dev.mysql.com/downloads/)

### 第一步：初始化数据库

```bash
# 登录 MySQL 并执行初始化脚本
mysql -u root -p < init.sql
```

> 脚本会自动创建数据库 `express_db`、所有数据表、初始管理员账号和基础数据。

### 第二步：配置后端

```bash
cd express-backend/src/main/resources/

# 复制配置模板
cp application.yml.example application.yml

# 编辑配置，填入你的数据库信息
```

修改 `application.yml` 中的关键配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/express_db?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root              # 改成你的 MySQL 用户名
    password: your_password     # 改成你的 MySQL 密码

jwt:
  secret: change_this_to_a_long_random_string   # 改成一个随机长字符串
```

### 第三步：启动后端

```bash
cd express-backend
mvn clean package -DskipTests
java -jar target/express-backend-1.0.0.jar
```

后端启动成功后运行在 `http://localhost:8088`

### 第四步：启动前端

```bash
cd express-frontend
npm install
npm run dev
```

前端启动后访问 `http://localhost:5173`

### 默认账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | 123456 |

登录后可在系统中注册员工账号和取件人账号。

---

## 部署到云服务器

以 **腾讯云 CentOS 7** 为例：

```bash
# 1. 安装 JDK 11+
yum install -y java-11-openjdk-devel

# 2. 安装 MySQL 8.0
yum install -y https://dev.mysql.com/get/mysql80-community-release-el7-7.noarch.rpm
yum install -y mysql-server && systemctl start mysqld

# 3. 安装 Nginx
yum install -y nginx && systemctl start nginx

# 4. 上传项目并启动后端
nohup java -jar /opt/express/express-backend.jar --spring.profiles.active=prod > app.log 2>&1 &

# 5. Nginx 反向代理配置
# 前端静态文件 -> /opt/express/frontend/
# API 代理 -> http://127.0.0.1:8088/api

# 6. 开放防火墙端口 80/443
```

详细部署教程请参考项目 Wiki 或 Issues。

---

## 核心设计说明

### 多角色权限体系

```
ADMIN（管理员）  →  全部功能权限（员工管理、系统运维、数据统计）
STAFF（员工）    →  入库/取件/查询操作权限
PICKUP_USER（取件人）→ 查看自己的快递、取件操作
```

同一手机号可同时拥有**员工**和**取件人**两个身份，登录时弹出角色选择框。

### 安全机制

- **认证**：JWT Token 无状态认证，Token 过期时间 24 小时
- **加密**：BCrypt 单向哈希存储用户密码
- **鉴权**：后端拦截器校验 Token + 角色，前端路由守卫控制页面访问
- **脱敏**：敏感配置通过环境变量注入，不上传到代码仓库

### 数据库设计（10+ 表）

| 表名 | 说明 |
|------|------|
| employee | 员工表（管理员+驿站员工） |
| recipient | 取件人表 |
| shelf | 货架表（A/B/C 区域） |
| express_record | 快递记录表（核心业务表） |
| express_company | 快递公司字典表 |
| operation_log | 操作日志表 |
| system_config | 系统配置表 |
| password_reset_request | 密码重置请求表 |

---

## 截览预览

> （此处可替换为实际截图）

- 登录页面 — 左右分栏布局，支持角色选择
- 管理后台仪表盘 — 数据概览卡片 + ECharts 图表
- 快递入库 — 批量录入 + 自动分配货架
- 快递查询 — 多条件筛选 + 操作按钮
- 数据统计 — 可视化图表 + Excel 导出

---

## 开源协议

本项目基于 [MIT License](LICENSE) 开源，欢迎 Fork 和 Star！

---

## 贡献指南

欢迎提交 Issue 和 Pull Request：

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 提交 Pull Request
