# 私人云盘（personal_cloud_drive）

单用户私人云盘：Vue 3 前端（纯 JavaScript）+ Java 后端（Spring Boot）+ MySQL。
文件存本地磁盘，存储层抽象成接口，以后可换 OSS / MinIO。

## 功能

- 登录鉴权（JWT），除登录和分享公开页外都要登录
- 多文件上传（选择 / 拖拽，队列进度，可取消单个，单文件上限 5GB）、下载
- 文件夹多级新建、面包屑导航、重命名
- 删除进回收站（30 天内可还原，彻底删除，清空，超期自动清理）
- 批量选择、批量删除、批量还原
- 按文件名搜索、分类筛选（全部 / 图片 / 文档 / 视频 / 音频 / 其他）
- 排序（时间 / 名称 / 大小，升降序）、网格 / 列表视图切换
- 在线预览：图片、PDF、视频、音频、文本；视频/音频走 Range 分段流式播放，边下边播、可拖进度，大文件不用下载完（分享页免登录同样可播，提取码走查询参数）
- 存储用量展示
- 分享链接：`/share/:token` 公开页，可设提取码和有效期（永久 / 1 / 7 / 30 天），可取消，统计下载次数

## 技术栈

| 部分 | 技术 |
| --- | --- |
| 前端 | Vue 3 + Vite + Element Plus + Axios + Vue Router + Pinia（纯 JavaScript，无 TypeScript） |
| 后端 | Java 17 + Spring Boot 3.3 + MyBatis-Plus + Maven |
| 数据库 | MySQL 8 |
| 鉴权 | JWT（HS256）+ BCrypt 密码哈希 |
| 文件存储 | 本地磁盘（`StorageService` 接口 + `LocalStorageService` 实现） |

## 目录结构

```
personal_cloud_drive/
├── backend/                  # Java 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/ouwen/cloudrive/
│       │   ├── controller/   # 接口层：Auth / Drive / Share / PublicShare
│       │   ├── service/      # 业务层接口，impl/ 为实现
│       │   ├── mapper/       # MyBatis-Plus Mapper
│       │   ├── entity/       # 数据库实体
│       │   ├── dto/          # 请求参数（带校验注解）
│       │   ├── vo/           # 返回对象
│       │   ├── common/       # 统一返回体 R、全局异常处理、用户上下文
│       │   ├── config/       # MyBatis-Plus、Web 拦截器、管理员初始化等配置
│       │   ├── security/     # JWT 工具、登录拦截器
│       │   ├── storage/      # 文件存储抽象（接口 + 本地磁盘实现）
│       │   ├── task/         # 定时任务（回收站超期清理）
│       │   └── util/         # 分类、名称校验、时间格式化
│       └── resources/application.yml
├── frontend/                 # Vue 前端
│   ├── index.html
│   ├── vite.config.js        # 开发端口 5173，/api 代理到后端 8080
│   └── src/
│       ├── api/              # 按模块拆的接口：request / auth / drive / share
│       ├── components/       # 布局、工具栏、文件浏览、上传队列、预览、分享弹窗
│       ├── views/            # 登录、云盘、回收站、我的分享、公开分享页
│       ├── stores/           # Pinia 状态（登录态）
│       ├── router/           # 路由与登录守卫
│       └── utils/            # 格式化等工具
└── sql/
    └── schema.sql            # 建库建表语句（MySQL 8，带中文注释）
```

## 本地启动

环境要求：JDK 17、Maven 3.8+、MySQL 8、Node 18+。

### 1. 建库建表

```bash
mysql -u root -p < sql/schema.sql
```

脚本会创建数据库 `personal_cloud_drive` 和三张表：`sys_user`（用户）、`drive_item`（文件/文件夹，含回收站字段）、`share`（分享）。

### 2. 启动后端（端口 8080）

数据库账号密码、JWT 密钥、管理员初始密码都通过环境变量注入，`application.yml` 里只有本地开发默认值。本地开发可直接改默认值或设置环境变量：

```bash
cd backend
export DB_USERNAME=root
export DB_PASSWORD=你的数据库密码
# 可选：export DB_URL='jdbc:mysql://localhost:3306/personal_cloud_drive?...'
# 可选：export DRIVE_JWT_SECRET=足够长的随机串
# 可选：export DRIVE_ADMIN_USERNAME=admin DRIVE_ADMIN_PASSWORD=你的管理员密码
# 可选：export DRIVE_STORAGE_DIR=./data/files   # 上传文件存放目录
mvn spring-boot:run
# 或打包后运行：mvn -DskipTests package && java -jar target/*.jar
```

### 3. 启动前端（端口 5173）

```bash
cd frontend
npm install
npm run dev
```

浏览器打开 http://localhost:5173 。开发模式下 `/api` 请求由 Vite 代理到后端 8080，无需处理跨域。

生产部署：`npm run build` 生成 `frontend/dist/`，用 Nginx 托管静态文件并把 `/api` 反向代理到后端 8080；注意 SPA 路由要配 `try_files $uri /index.html`，否则刷新 `/share/:token` 会 404。

## 默认账号

首次启动时若 `sys_user` 表为空，后端自动创建管理员账号：

- 用户名：`admin`（环境变量 `DRIVE_ADMIN_USERNAME` 可改）
- 密码：`admin123`（环境变量 `DRIVE_ADMIN_PASSWORD` 可改）

**正式使用前务必通过环境变量改掉默认密码，并设置 `DRIVE_JWT_SECRET`。** 密码在库里是 BCrypt 哈希，不存明文。登录后也可以在右上角用户菜单里修改密码（改后需用新密码重新登录；注意改密码不会让已签发的旧 token 立即失效，旧 token 到期前仍可用）。

## 接口清单

统一返回体：`{code: 0, message: "ok", data: ...}`，`code` 非 0 为失败，`message` 为中文提示。除登录和公开分享接口外，请求头需带 `Authorization: Bearer <token>`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，返回 token |
| GET | `/api/auth/me` | 当前登录用户 |
| POST | `/api/auth/change-password` | 修改密码（需登录，参数 oldPassword、newPassword，新密码至少 8 位；改后退出登录用新密码重新登录） |
| GET | `/api/drive/list` | 文件列表 / 搜索 / 分类筛选（参数 parentId、category、keyword、sortBy、sortDir） |
| POST | `/api/drive/folders` | 新建文件夹 |
| PUT | `/api/drive/items/{id}/rename` | 重命名 |
| POST | `/api/drive/upload` | 上传单个文件（multipart：file、parentId，上限 5GB） |
| GET | `/api/drive/items/{id}/download` | 下载文件 |
| GET | `/api/drive/items/{id}/preview` | 在线预览文件流 |
| GET | `/api/drive/items/{id}/stream` | 视频/音频流式播放（Range 分段；`<video>` 无法带请求头，token 可走 `?access_token=`，仅此接口） |
| POST | `/api/drive/items/batch-delete` | 批量删除（移入回收站） |
| GET | `/api/drive/trash` | 回收站列表 |
| POST | `/api/drive/trash/restore` | 批量还原 |
| POST | `/api/drive/trash/delete` | 批量彻底删除 |
| POST | `/api/drive/trash/empty` | 清空回收站 |
| GET | `/api/drive/usage` | 存储用量 |
| POST | `/api/shares` | 创建分享（itemId、extractCode、expireDays） |
| GET | `/api/shares` | 我的分享列表 |
| DELETE | `/api/shares/{id}` | 取消分享 |
| GET | `/api/public/shares/{token}` | 公开：分享信息（免登录） |
| GET | `/api/public/shares/{token}/list` | 公开：浏览分享内容（提取码放请求头 `X-Extract-Code`） |
| GET | `/api/public/shares/{token}/download/{itemId}` | 公开：下载 / 预览分享文件（`?inline=true` 为预览） |
| GET | `/api/public/shares/{token}/stream/{itemId}` | 公开：分享视频/音频流式播放（Range 分段，提取码可走 `?extractCode=`） |

分享链接形式：`http://你的域名/share/<token>`，对方打开即可查看/下载被分享的文件或文件夹，看不到云盘其他内容。

## 设计说明

- **低耦合**：后端严格分层 controller → service（接口+impl）→ mapper；文件存储走 `StorageService` 接口，换 OSS/MinIO 只需新增实现类。前端 api / components / views / stores 分开，`App.vue` 只放路由出口。
- **回收站**：删除时整棵子树标记 `deleted` + `trash_root_id`，还原/彻底删除按批次整批处理；每天凌晨定时清理超过 30 天的回收站项（含物理文件）。
- **重名处理**：同目录重名自动加 `(1)(2)` 后缀，不覆盖。
- **安全**：密码与分享提取码均 BCrypt 哈希存储；分享 token 为随机串，公开接口校验访问范围只能在分享子树内；配置中的密码/密钥全部环境变量占位，仓库里没有真实密码。
