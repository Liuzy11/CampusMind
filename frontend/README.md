# CampusMind 前端（Vue 3）

CampusMind 校园智能生活服务平台前端工程。技术栈：Vite 5 + Vue 3.4 + Element Plus 2.7 + ECharts 5.5 + Pinia 2 + vue-router 4 + axios 1。

## 目录结构

```
frontend/
├─ index.html                # 标题「CampusMind 校园智能生活服务平台」
├─ vite.config.js            # 端口 5173；/api 代理到 http://localhost:8080；outDir dist
├─ package.json
└─ src/
   ├─ main.js                # 入口：Element Plus(zh-cn) + 全量图标注册
   ├─ App.vue                # 根组件（页面过渡）
   ├─ api/
   │  ├─ request.js          # axios 实例：baseURL '/api'，请求拦截加 Bearer token，
   │  │                      #   响应拦截解包 {code,msg,data}，code!=0 弹错，401 清 token 跳登录
   │  └─ index.js            # 全部接口函数（按 DESIGN.md 第 3 节契约）
   ├─ store/auth.js          # Pinia：token/user 持久化 localStorage('cm_token'/'cm_user')
   ├─ router/index.js        # 路由 + 全局守卫（未登录跳 /login）
   ├─ layout/MainLayout.vue  # 深色渐变侧边栏（按角色过滤菜单）+ 顶栏（面包屑/用户下拉）
   ├─ styles/main.css        # 全局样式：#F5F7FB 背景、14px 圆角卡片、蓝靛渐变主色
   ├─ utils/
   │  ├─ index.js            # 时间/拥挤度/角色/周次等工具
   │  └─ chart.js            # ECharts 初始化封装（自动 resize/销毁）
   └─ views/                 # 15 个页面（见下）
```

## 页面清单（对应 DESIGN.md 第 4 节）

| 路由 | 页面 | 说明 |
| --- | --- | --- |
| /login | 登录 | 渐变背景卡片，三个演示账号一键填充（学生 20240001 / 教师 T2024001 / 管理员 admin，密码 123456） |
| /register | 注册 | 注册成功后自动登录 |
| / | 工作台 | 欢迎横幅、统计小卡、今日课程、食堂拥挤、公告、推荐活动轮播、8 宫格快捷入口 |
| /schedule | 智能课表 | 7 列 × 8 节周网格、课程色块、图例、admin 可切班级 |
| /canteen | 智慧食堂 | 食堂卡片（拥挤徽章）、拥挤热力表、菜品浏览（窗口/口味筛选）、点赞、为你推荐 |
| /activities | 校园活动 | 分类 tabs、活动卡片（报名进度）、详情弹窗（报名/取消/签到码）、我的活动、发起活动（teacher/cadre/admin） |
| /study | 自习管理 | 教学楼/日期/时段筛选、教室卡（占用率）、选座弹窗（绿可选/灰已占/蓝我的）、我的预约（签到/取消）、热门时段预测热力图 |
| /help | 校园互助 | 失物招领/二手交易/学习互助 tabs、瀑布卡片、收藏、发布、我的发布（标记已解决/删除） |
| /affairs | 学生事务 | 宿舍报修（自动分类结果弹窗 + 工单时间线）、意见反馈（官方回复） |
| /assistant | AI 校园助手 | 聊天界面、快捷问题、打字机效果、历史记录 |
| /admin-dashboard | 管理驾驶舱 | 6 统计卡 + 6 类 ECharts 图表 + 实时动态时间线（admin/cadre） |
| /admin/users | 用户管理 | 搜索/角色筛选/启用禁用开关（admin） |
| /admin/notices | 公告管理 | 发布/删除（admin） |
| /admin/data | 基础数据 | 食堂/菜品(含窗口)/教室/课程 CRUD（admin） |
| /profile | 个人中心 | 资料编辑、修改密码 |

## 启动方式

```bash
# 1. 安装依赖（npmmirror 源，见 .npmrc）
npm install

# 2. 开发模式（http://localhost:5173，/api 代理到 http://localhost:8080）
npm run dev

# 3. 生产构建（产物 dist/，由 nginx 服务并反代 /api 到 backend:8080）
npm run build
# 沙箱环境若 esbuild 子进程被拦截（EPERM），可改用：
npm run build:nominify   # 即 vite build --minify false
npm run build:safe       # 完全绕过 esbuild 的沙箱构建（scripts/sandbox-build.mjs）
```

> 沙箱提示：若 npm 缓存目录不可写，先设置
> `$env:NPM_CONFIG_CACHE="C:\Users\11607\Documents\deepseek-harness\default-workspace\npm-cache"`
> 再执行 `npm install`（可用 `--ignore-scripts`，esbuild 二进制由 @esbuild/win32-x64 可选依赖提供）。

### 沙箱构建说明（scripts/sandbox-build.mjs）

沙箱会阻止任何通过命名管道通信的子进程（`spawn EPERM`），而 vite 构建会 spawn esbuild（打包配置、define 替换、压缩）。该脚本在**不改动任何源码/锁文件**的前提下完成构建：

1. `configFile:false` 绕过 esbuild 打包 vite.config.js；
2. `target:'esnext' + minify:false + cssMinify:false` 使 `vite:esbuild(-transpile)` 全部跳过（Vite 5.4 逐文件 esbuild 转译仅针对 .ts/.tsx/.jsx，本项目无此类文件；Rollup + @vue/compiler-sfc 均为进程内纯 JS）；
3. 对 `node_modules/vite` 的 dist 做**两个幂等本地补丁**（仅 node_modules，`npm install` 重装即恢复）：
   - `optimizeSafeRealPathSync` 短路：避免 `net use` spawn；
   - `vite:define` 的 `replaceDefine` 改为按键长降序的正则替换（长键优先，正确处理 `process.env`/`process.env.NODE_ENV` 嵌套键）。

> 注意：`build:safe` 产物未压缩（体积较大，chunk 结构与功能一致）。正常环境下请直接用 `npm run build`。

## 与契约的偏差/假设

1. **教室管理接口路径**：契约第 3 节仅写「管理: classrooms CRUD (admin)」未给路径，前端按 REST 惯例使用 `GET/POST/PUT/DELETE /api/classrooms`；列表加载失败时自动回退到 `GET /api/study/classrooms`（见 `src/api/index.js` 注释与 `AdminData.vue`）。
2. **课程管理端列表**：`GET /api/courses`（admin）契约未列字段，前端按 `/courses/mine` 同构字段渲染（`teacherName/classroomName` 等）；课程表单提交 `teacherId/classroomId/className` 等字段。
3. **`GET /api/study/classrooms`** 额外附带 `buildingId` 查询参数（后端忽略即可），用于前端按楼筛选。
4. 后端时间戳均按字符串直接截断格式化（兼容 `T` 与空格分隔）。
