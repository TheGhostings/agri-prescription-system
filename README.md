# 基于大模型的农作物病虫害防治处方推荐系统

一个从零搭建的毕业设计原型，面向农户、农技员和管理员，提供文字/图片问诊、知识库检索、防治规则判定、结构化处方生成、人工复核和统计看板。

业务目标来自本仓库 `docs/` 目录中的开题报告与答辩 PPT。

---

## 1. 功能特性

- **三类角色**：农户、农技员、管理员，基于 Sa-Token 做登录校验与接口权限控制。
- **多模态症状采集**：支持文字描述、图片上传、病斑程度与病情轻重选择。
- **农户友好输入**：不要求农户直接填写病叶率、病情指数，可将“病斑多少 / 病情轻重”或自然语言描述换算为规则指标。
- **知识库 RAG**：内置 17 篇农作物病虫害防治资料，完成文本切分、Embedding、Milvus 存储、Top-K 检索和资料出处回带。
- **规则判定**：玉米病害使用数值阈值拦截；其他资料覆盖作物使用资料规则生成演示处方。
- **结构化处方**：输出病害名、启动条件、药剂、剂型、浓度、亩用量、施药窗口、注意事项 8 项字段。
- **留痕与复核**：保存咨询会话、请求响应、规则命中结果，支持农技员人工复核。
- **辅助工具**：天气窗口演示、专家预约、日程轨迹。
- **降级处理**：AI 或向量检索异常时返回明确提示，不中断主流程。
- **用户注册**：公开注册接口，注册账号默认为农户角色，注册后自动登录。
- **CSV 导出**：统计页可导出处方 CSV，包含 8 项核心字段与复核信息。
- **跨进程日历**：专家预约可调用独立日历服务，返回真实日程轨迹并检测时间冲突；未配置时降级为本地轨迹。
- **自动转人工**：资料未覆盖或规则拦截时自动创建 `ESCALATED` 人工咨询单，前端显示工单号并计入统计。
- **审计日志**：注册、处方复核、自动转人工、管理员改用户均写入 `audit_log`。
- **系统管理**：管理员可查看用户列表、修改角色与状态、查看权限矩阵和审计日志。

---

## 2. 技术栈

### 后端

- Java 17
- Spring Boot 4.2
- Spring AI 2.0.1
- Sa-Token 1.44.0
- MyBatis-Plus
- MySQL
- Milvus
- Maven

### 前端

- Vue 3
- Vite
- TypeScript
- Element Plus
- Pinia
- Vue Router
- Axios

### 部署

- Docker
- Docker Compose
- Nginx
- MySQL 8
- Milvus Standalone

---

## 3. 目录结构

```text
graduation-project/
├── deploy/                  Docker Compose 与 MySQL 初始化脚本
├── docs/                    开题材料、操作文档、权威资料清单
├── server/                  Spring Boot 后端
│   └── src/main/java/com/example/agri
│       ├── common/          统一响应、异常、链路追踪
│       ├── config/          Web、Milvus 配置
│       ├── controller/      登录、咨询、知识库、处方、工具、统计接口
│       ├── dto/             请求与响应对象
│       ├── entity/          数据库实体
│       ├── mapper/          MyBatis-Plus Mapper
│       ├── security/        Sa-Token 鉴权与权限码
│       ├── service/         业务服务
│       ├── store/           本地 / JDBC 数据存储
│       └── vector/          本地向量库、Milvus 适配器、Embedding
├── web/                     Vue 3 前端
│   └── src/
│       ├── api/             接口封装
│       ├── router/          路由与登录守卫
│       ├── stores/          Pinia 用户状态
│       ├── layouts/         主布局
│       └── views/           登录、咨询、知识库、处方、预约、统计页面
├── .env.example             AI 与向量库环境变量示例
└── README.md
```

---

## 4. 快速启动

### 4.1 本地模式（推荐演示）

本地模式使用内存数据和本地向量库，无需 MySQL、Milvus、Docker。

#### 启动后端

```powershell
cd server
mvn spring-boot:run
```

后端地址：

```text
http://localhost:8080
```

健康检查：

```powershell
curl.exe http://localhost:8080/api/v1/health
```

#### 启动前端

```powershell
cd web
npm install --include=dev
npm run dev
```

前端地址：

```text
http://localhost:5173
```

前端已配置 `/api` 代理，会自动转发到后端 `8080`。

本地模式未配置 `CALENDAR_SERVICE_URL` 时，专家预约会降级为本地轨迹并给出提示；如需真实跨进程日历，请按第 7 节启动日历服务。

---

## 5. 演示账号

| 账号 | 密码 | 角色 | 主要权限 |
|---|---|---|---|
| `farmer` | `123456` | 农户 | 咨询、知识检索、我的处方、专家预约 |
| `agronomist` | `123456` | 农技员 | 上述功能 + 处方复核 + 统计 |
| `admin` | `123456` | 管理员 | 全部功能 |

---

## 6. 环境变量

复制 `.env.example` 中的变量到运行环境中。常用变量如下：

```text
APP_PROFILE=local
STORAGE_MODE=local
VECTOR_BACKEND=milvus
MILVUS_HOST=127.0.0.1
MILVUS_PORT=19530
MILVUS_COLLECTION=agri_prescription_kb_official_20261207

AI_EMBEDDING_BASE_URL=
AI_EMBEDDING_API_KEY=
AI_EMBEDDING_MODEL=
DEEPSEEK_API_KEY=
DEEPSEEK_MODEL=
AI_VISION_BASE_URL=
AI_VISION_API_KEY=
AI_VISION_MODEL=
CALENDAR_SERVICE_URL=
```

说明：

- 不配置 AI 变量时，系统使用本地哈希 Embedding，处方解释和图片识别进入降级逻辑。
- 配置 Embedding 变量后，知识库使用真实向量化模型。
- 配置视觉模型后，图片上传可调用视觉模型识别病害。
- 文本解释、多模态识别、Embedding 可以分别配置不同平台和 Key。

---

## 7. Docker Compose

`deploy/docker-compose.yml` 包含 MySQL、etcd、MinIO、日历服务、Milvus、后端和前端服务。

```powershell
cd deploy
docker compose up -d --build
```

端口：

| 服务 | 端口 |
|---|---:|
| 前端 | 5173 |
| 后端 | 8080 |
| MySQL | 3306 |
| Milvus | 19530 |
| 日历服务 | 8091 |

访问：

```text
http://localhost:5173
```

说明：

- 后端容器中 `APP_PROFILE=prod`、`STORAGE_MODE=jdbc`。
- 后端已切换为 `VECTOR_BACKEND=milvus`，并设置 `MILVUS_HOST=milvus-standalone`。
- MySQL 初始化会按顺序导入 `init.sql` 和 `kb-official.sql`，生产模式下也有 17 篇知识资料。
- 上传目录通过 `upload-data` 卷持久化到 `/app/data/uploads`。
- 日历服务已通过 `CALENDAR_SERVICE_URL=http://calendar:8091/api/calendar/events` 启用，支持真实写入与冲突提示。
- 未配置 AI Key 时，Milvus Embedding 自动回退本地哈希向量，系统仍可启动和检索。
- 真实 AI 能力需要通过环境变量传入 Key，key 不应写进仓库。

---

## 8. 主要接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/auth/login` | 登录 |
| POST | `/api/v1/auth/register` | 注册农户账号 |
| GET | `/api/v1/auth/current` | 当前用户 |
| GET | `/api/v1/health` | 健康检查 |
| POST | `/api/v1/consult` | 症状咨询 |
| GET | `/api/v1/knowledge/search` | 知识检索 |
| GET | `/api/v1/prescriptions/mine` | 我的处方 |
| GET | `/api/v1/prescriptions/{id}` | 处方详情 |
| POST | `/api/v1/prescriptions/{id}/review` | 处方复核 |
| GET | `/api/v1/tools/weather` | 天气窗口 |
| POST | `/api/v1/tools/appointments` | 创建专家预约 |
| GET | `/api/v1/tools/appointments` | 我的预约 |
| GET | `/api/v1/stats/overview` | 统计概览 |
| GET | `/api/v1/stats/export` | 导出处方 CSV |
| GET | `/api/v1/admin/users` | 用户列表 |
| PUT | `/api/v1/admin/users/{id}` | 修改用户角色与状态 |
| GET | `/api/v1/admin/permissions` | 权限矩阵 |
| GET | `/api/v1/admin/audit-logs` | 审计日志 |

---

## 9. 演示流程

1. 使用 `farmer / 123456` 登录。
2. 进入“症状咨询”。
3. 选择作物和病害，填写症状描述。
4. 选择“病斑多少”和“病情轻重”，或上传病害图片。
5. 点击“开始咨询”。
6. 查看处方、知识出处和 AI 解释。
7. 进入“我的处方”查看历史处方。
8. 使用 `agronomist / 123456` 登录后可在处方详情中进行复核。
9. 使用 `admin / 123456` 登录可查看后台统计。

---

## 10. 数据与免责声明

- 当前知识库为演示资料，来自公开农作物病虫害防控资料整理。
- 当前阈值为毕业设计演示数据，不代表权威田间防治标准。
- 系统输出仅供农技参考，实际用药请以当地农业农村部门、农技推广机构和农药标签为准。

---

## 11. 后续优化

1. 将演示资料替换为权威测报与防治技术文档。
2. 将演示阈值替换为经核实的防治指标。
3. 完善 Milvus Docker 模式下的真实 Embedding 验证。
4. 增加更完整的视觉识别评测与人工复核流程。
5. 扩展管理员用户管理、权限管理与审计日志页面。
