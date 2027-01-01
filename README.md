# 食迹 · 本地特色美食探店平台

一个基于 **Spring Boot 3 + MyBatis-Plus + Vue 3 + Element Plus** 的前后端分离 Web 应用，面向本地特色餐饮的探店场景：游客找店、看真实探店笔记与评价；注册用户均可发布图文/短视频探店内容（创作者认证用于标识身份与优先审核）；平台管理员完成内容审核、店铺维护与运营统计。

> 毕业设计项目：当前仓库包含完整的系统设计、数据库脚本、后端接口、前端页面与测试文档。

## 一、功能概览

| 角色 | 主要能力 |
| --- | --- |
| 游客 USER | 注册登录、浏览店铺（菜系/区域/人均/营业时间）、关键词搜索、查看探店笔记与评价、发布/编辑图文与短视频探店笔记（视频不限大小）、收藏店铺/笔记、点赞与分享、发表店铺评分与评论、回复留言、申请创作者认证、维护个人资料与收藏夹 |
| 探店创作者 CREATOR | 游客全部能力 + 创作者身份标识、内容优先展示 |
| 平台管理员 ADMIN | 数据概览与趋势统计（含分享量）、用户管理（禁用/重置密码）、店铺与菜品管理、内容审核（探店笔记与评论分类，通过/驳回/下架/重新上架/恢复/隐藏）、探店笔记与评论的查看删除、创作者资质审核、菜系与筛选项管理、违规词库维护 |

核心业务闭环：**注册（可同时申请创作者）→ 发布笔记（待审）→ 管理员审核发布 → 用户浏览/点赞/收藏/分享/评论 → 作者回复 → 后台统计**。

## 二、技术栈

- 后端：Java 21、Spring Boot 3.3.5、Spring Security（JWT 无状态认证）、MyBatis-Plus 3.5.7、MySQL 9、Lombok、Bean Validation
- 前端：Vue 3.5、Vue Router 4、Pinia 2、Element Plus 2.8、Axios、ECharts 5、Vite 5
- 鉴权：JWT（HS256）放在 `Authorization: Bearer <token>`，密码使用 BCrypt 存储

## 三、目录结构

```
food-explorer/
├─ backend/                 Spring Boot 后端
│  ├─ src/main/java/com/foodie/explore/
│  │  ├─ common/            统一响应 R、分页 PageResult、业务异常、全局异常处理
│  │  ├─ config/            Jackson、MyBatis-Plus 分页、静态资源、Security/CORS
│  │  ├─ controller/        REST 接口（前台 + /api/admin 后台）
│  │  ├─ dto/ vo/           请求参数与视图对象
│  │  ├─ entity/ mapper/    14 张表的实体与 Mapper
│  │  ├─ security/          JWT 工具、过滤器、登录用户上下文
│  │  ├─ service/           业务服务与 VO 装配器
│  │  └─ util/              文本工具
│  └─ src/main/resources/application.yml
├─ frontend/                Vue 3 前端
│  ├─ public/images/        店铺/菜品/笔记真实照片（JPG）+ 头像 SVG 插画
│  └─ src/
│     ├─ api/               Axios 封装与全部接口
│     ├─ components/        ShopCard、NoteCard、ImageUpload
│     ├─ layouts/           MainLayout（前台）、AdminLayout（后台）
│     ├─ router/            路由与登录/管理员守卫
│     ├─ stores/            Pinia 登录态
│     ├─ styles/            全局设计变量与通用样式
│     └─ views/             前台页面 + admin/ 后台页面
├─ sql/schema.sql           建库建表 + 重庆主题演示种子数据
├─ scripts/fetch-chongqing-images.mjs  抓取店铺/菜品/笔记/头像真实照片并落盘
├─ scripts/Hash.java        生成演示账号的 BCrypt 密码哈希
└─ docs/                    系统设计、数据库设计、接口文档、测试用例
```

## 四、快速启动

### 1. 准备数据库

要求 MySQL 8.0+。执行：

```bash
mysql -uroot -p < sql/schema.sql
```

脚本会重建 `food_explore` 库、创建 14 张表（含角色变更通知表 `role_notice`、筛选项配置表 `filter_option`、违规词表 `audit_word`）并写入演示数据（12 个用户、12 家店铺、21 道菜品、88 篇笔记、669 条留言、646 条点赞、368 条笔记收藏、40 条店铺收藏、776 条分享记录、30 条违规词）。数据库连接配置见 `backend/src/main/resources/application.yml`，默认 `root/123456`，请按本机修改。

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

默认端口 `8080`，上传文件保存在 `backend/uploads/`（可通过 `app.upload-dir` 修改），并映射为 `/uploads/**`。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`。Vite 已将 `/api` 与 `/uploads` 代理到 `http://localhost:8080`。

### 4. 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 平台管理员 | `admin` | `123456` |
| 探店创作者 | `arong` / `xiaopang` / `tiantong` / `shancheng` / `yuweixiaochu` | `123456` |
| 美食爱好者 | `linxiaoman` / `chenchihuo` / `zhouzhou` / `xiaoyu` / `jialing` / `jiangbei` | `123456` |

## 五、接口约定

- 统一响应：`{ "code": 200, "message": "success", "data": ... }`；业务失败时 HTTP 仍为 200，`code` 为 4xx/5xx 业务码，前端拦截器统一提示。
- 分页数据：`{ "records": [], "total": 0, "current": 1, "size": 10, "pages": 0 }`。
- 时间格式：`yyyy-MM-dd HH:mm:ss`。
- 公开接口：店铺/笔记/菜系/评论/搜索/统计的 GET；登录用户（美食爱好者 / 探店创作者 / 平台管理员）均可发布探店笔记，创作者认证用于身份展示；`/api/admin/**` 仅 ADMIN。

完整接口见 [docs/接口文档.md](docs/接口文档.md)。

## 六、设计文档

- [系统设计说明](docs/系统设计.md)：需求、角色用例、总体架构、模块划分、关键流程与安全设计
- [数据库设计](docs/数据库设计.md)：E-R 关系、14 张表结构、索引与约束、评分/计数一致性策略
- [接口文档](docs/接口文档.md)：按模块列出全部 REST 接口
- [测试用例与结果](docs/测试用例.md)：功能、权限、异常场景用例及实测记录

## 七、说明

- 演示数据以重庆为背景：12 家本地店铺（火锅、小面、江湖菜、豆花饭、甜品等）、21 道菜品与 88 篇探店笔记（含 10 篇短视频笔记、3 篇待审、3 篇驳回），覆盖渝中、南岸、沙坪坝、九龙坡等区域；店铺封面/菜品图/笔记配图、用户头像与首页 Hero 均为真实照片（来源清单见 `frontend/public/images/_credits.json`），已压缩为 JPG 放在 `frontend/public/images/` 下。
- 重新抓取图片：`node scripts/fetch-chongqing-images.mjs`（可加 `shops/shop-1.jpg avatars/avatar-2.jpg` 等参数只重抓指定项）；脚本按清单从 Commons 下载并写入 JPG，数据库中的路径无需再改。
- 短视频笔记素材随仓库提供于 `frontend/public/videos/`：`chongqing-hotpot.webm`（鸳鸯锅清汤半边）、`chongqing-wok.mp4`（后厨炒河粉）、`chongqing-dining.mp4`（好吃街堂食探店），均为真实拍摄素材（来源与许可见 `scripts/video-sources.md`），可直接在笔记详情页播放。
- 前端生产构建：`npm run build`，产物在 `frontend/dist/`；可用 `npm run preview` 本地预览。
