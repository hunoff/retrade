# Retrade · 二手交易平台（企业级 Java 全栈）

品牌名：闲转
技术栈：Java 17 + Spring Boot 3.x + Spring Security 6(JWT) + MyBatis-Plus + MySQL 8 + Redis 7 + RabbitMQ + MinIO；前端 Vue3 + TS + Vite + Element Plus
架构：模块化单体（Maven 9 子模块，预留微服务拆分）
业务：C2C 个人交易；支付采用沙箱/模拟（PaymentGateway 适配层）

## 分支策略
- `main`：稳定、可发布分支
- `develop`：日常集成分支，M0–M5 的功能在此汇总
- `feature/*`：从 develop 切出的功能分支，完成后合回 develop（如 feature/m1-user）

## 目录约定（规划）
- `docs/`：需求/设计文档（SRS、PRD、数据库设计、接口契约、概要设计、UI 标注）
- 各 Maven 子模块（M0 脚手架阶段创建）

> 当前为 M0 初始化：仅建仓库骨架，后续内容逐步落地。
