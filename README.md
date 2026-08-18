# 校园论坛吐槽系统

## 项目简介

本项目是一套基于 **Spring Boot + UniApp** 开发的高性能校园论坛吐槽系统。项目涵盖了社区内容发布、双轨审核、好友社交以及基于 WebSocket 实时通信的私聊/群聊功能。

---

## 核心功能亮点

### 1. 即时通讯 (IM) 模块
- **WebSocket 实时通信**：支持单聊（私聊）与多人群聊，实现高并发、低延迟的消息收发。
- **多样化消息类型**：支持文本、图片预览、PDF 文件传输/预览与下载。
- **会话管理**：支持会话置顶、消息免打扰（红点/数字角标智能切换）、历史消息云端搜索与一键清空。
- **群聊与邀请机制**：支持组建多人群聊、好友入群邀请弹窗以及发起建群确认机制。
- **高可用保障**：前端集成 WebSocket 心跳检测、断线自动重连机制。

### 2. 社区论坛与内容审核
- **吐槽/论坛板块**：用户可发布社区动态、查看帖子详情并参与互动。
- **管理员双轨审核机制**：包含“未审核”与“已审核”双轨视图，管理员可进行审核通过或填写驳回原因（如违规内容拦截）。

### 3. 社交与好友系统
- **好友申请与管理**：支持发送带附言的好友申请、同意/拒绝申请、一键删除好友。
- **用户空间跳转**：点击头像可直接跳转至对方个人主页，提高社区社交粘性。

### 4. 权限控制与游客模式
- **JWT 无状态鉴权**：保护系统接口安全，区分普通用户与管理员角色。
- **无感游客体验**：未登录状态下支持浏览社区内容，关键操作（如发消息、发起群聊）触发登录引导弹窗。

---

## 技术选型

### 后端技术栈 (Backend)
- **核心框架**：Spring Boot 2.7+
- **持久层框架**：MyBatis-Plus
- **实时通信**：Spring WebSocket
- **缓存/削峰**：Redis
- **安全/鉴权**：JWT (JSON Web Token)
- **数据库**：MySQL 8.0+

### 前端技术栈 (Frontend)
- **开发框架**：UniApp ( Vue / JavaScript / SCSS )
- **跨平台支持**：微信小程序 / H5 / Android / iOS
- **网络请求**：封装 uni.request / WebSocket Task

---

## 目录结构

```text
Forum/
├── forum/                    # 后端 Spring Boot 工程
│   ├── src/
│   │   ├── main/java/        # Java 源码 (Controller, Service, Mapper, WebSocket...)
│   │   └── resources/     # 配置文件 (application.yml, mapper SQL...)
│   └── pom.xml               # Maven 依赖配置
└── forum-frontend/           # 前端 UniApp 工程
    ├── pages/                # 页面组件 (chat, audit, my-friends 等)
    ├── static/               # 静态资源 (默认头像、图标)
    ├── manifest.json         # 应用配置文件
    └── pages.json            # 路由与导航栏配置
```
---
## 📷 页面展示

| 首页展示 | 消息 / 即时通讯 | 社区板块 |
| :---: | :---: | :---: |
| <img src="./assets/首页/首页.png" width="260" /> | <img src="./assets/消息/消息.png" width="260" /> | <img src="./assets/板块/板块.png" width="260" /> |

| 内容发布 | 我的 / 个人中心 |
| :---: | :---: |
| <img src="./assets/发布/发布.png" width="260" /> | <img src="./assets/我的/个人中心.png" width="260" /> |
---

##  快速启动指南

### 1. 环境准备
JDK：1.8 或 11+
Node.js：16.x+
数据库：MySQL 8.0+，Redis 6.0+
开发工具：IDEA / Eclipse (后端)、HBuilderX (前端)

### 2. 后端部署 (forum)
创建 MySQL 数据库 campus_forum 并导入 schema.sql 数据表结构。
修改 forum/src/main/resources/application.yml 中的数据库配置与 Redis 密码：
在 IDEA 中运行 ForumApplication.java 启动后端服务（默认端口 8080）。

### 3. 前端部署 (forum-frontend)
使用 HBuilderX 打开 forum-frontend 目录。
检查全局网络请求基地址配置（如 config.js 中的 http://localhost:8080）。
在 HBuilderX 中点击 运行 -> 运行到内置浏览器 即可体验。

测试用户 admin1 密码 123
---
