# 私人云盘前端

Vue 3 + Vite + Element Plus + Axios + Vue Router 4 + Pinia，纯 JavaScript（无 TypeScript）。

## 运行

```bash
npm install
npm run dev    # http://localhost:5173，/api 代理到 http://localhost:8080
npm run build  # 构建到 dist/
```

## 结构

- `src/api/` 接口层：`request.js` 统一 axios 实例（带 token、解包 `{code,message,data}`、401 跳登录），`auth.js` / `drive.js` / `share.js` 按模块拆分
- `src/components/` 组件：`AppLayout` 侧边栏布局、`FileToolbar` 工具栏、`FileBrowser` 网格/列表、`UploadPanel` 上传队列、`PreviewDialog` 预览、`ShareDialog` 分享
- `src/views/` 页面：登录、云盘主页、回收站、我的分享、公开分享（`/share/:token` 免登录）
- `src/stores/auth.js` 登录状态（token 存 localStorage）
- `src/router/index.js` 路由与登录守卫
- `src/utils/` 大小/时间格式化、预览类型判断、blob 下载等工具

## 约定

- 分享有效期 `expireDays` 传 `0` 表示永久，提取码为空字符串表示无提取码
- 下载/预览统一走 axios blob（带 `Authorization` 或 `X-Extract-Code` 头），不用裸链接
- 公开分享单文件下载需要 itemId：前端优先用公开信息接口返回的 `itemId`（若有），否则传 `0`，请后端二选一支持
