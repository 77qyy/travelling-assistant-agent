# 途问前端

React 聊天界面，对接后端 `/chat/stream` 与 `/chat/sync`。

## 启动

先启动 Spring Boot 后端（默认 `http://localhost:8080`），再启动前端：

```bash
cd frontend
npm install
npm run dev
```

浏览器打开 `http://localhost:5173`。开发环境下 Vite 会把 `/chat` 代理到后端。

## 构建

```bash
npm run build
```
