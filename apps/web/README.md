# FitMix Web

当前 Web 端采用 Photography Darkroom 方向：冷蓝暗房背景、左侧工具轨、中央图片工作区和右侧任务检查器。

## 本地开发

```bash
npm install
npm run dev
```

开发服务器默认将 `/api` 代理到 `http://localhost:8080`。如需修改后端地址，可设置 `VITE_BACKEND_URL`；部署到独立域名时使用 `VITE_API_BASE_URL`。

## 已接入接口

- 邮箱验证码登录：`/api/v1/auth/email/code`、`/api/v1/auth/email/verify`
- Access Token 刷新与退出：`/api/v1/auth/token/refresh`、`/api/v1/auth/logout`
- 衣橱上传与列表：`/api/v1/wardrobe/items`
- 图片解析创建、轮询与结果图：`/api/v1/analysis-tasks`
- 造型生成与作品管理：`/api/v1/works`
- 默认图库目录：`/api/v1/material-catalogs/{slot}`

左侧工作台提供人脸、服装、姿势、背景四个素材槽位；人脸、服装、姿势会在应用内实时展示图库缩略图和分类，点击后直接选择；背景支持本地上传，生成结果会进入作品页。左侧“来源”入口提供 Mirra 默认图库的外部说明链接与条款摘要。前端不批量抓取或打包图库图片。

图片解析使用异步任务轮询，完成后在右侧检查器展示服装、背景和姿势结果。Web 端只持久化短时 Access Token，Refresh Token 由后端通过 `HttpOnly` Cookie 管理。
