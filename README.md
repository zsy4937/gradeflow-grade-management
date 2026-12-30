# 大学生成绩管理系统

> Java Web 课程设计 · Spring Boot 4.1.4 + Vue 3.5 + MyBatis 3.5 + H2 / MySQL

本项目已整理为可直接用 **IntelliJ IDEA 2025.3.3** 打开和启动的工程。后端为 Spring Boot，前端为 Vite + Vue 3 单页应用。**推荐在 IDEA 中运行 `GradeFlow Docker` 一键配置**：由启动脚本在后台启动 Docker Desktop、构建并拉起 MySQL 8.4 + 后端 + Nginx 前端三容器，等待真实接口健康后自动打开网站。也保留了不依赖 Docker 的本地 H2 开发模式。

## 一、用 IDEA 一键启动 Docker 版（推荐，无需打开 Docker Desktop 点按钮）

在 IDEA 中打开工程 `D:\java\java_projects\java_web\grademanage`。右上角运行配置已默认选中 **GradeFlow Docker**（终端样式图标）。**只点它右侧的绿色运行三角形 ▶ 一次**，或按 `Shift+F10`（焦点在编辑器时），然后等待 IDEA 底部 `Terminal` 输出：

```text
[1/4] Docker Engine 已就绪...
[2/4] 正在构建并启动大学生成绩管理系统三容器...
[3/4] 等待 Web 入口、数据库与后端健康检查通过...
[4/4] 服务健康，容器状态：
启动成功！请使用浏览器访问: http://localhost
```

启动成功后脚本会自动用默认浏览器打开 **http://localhost**，直接登录即可。下一次只需要打开 IDEA、点一次 `GradeFlow Docker` 的运行按钮，不需要在 Docker Desktop 里找容器、点端口或手工打开地址。

该配置是项目共享的 `.run/GradeFlow Docker.run.xml`（IDEA 的 Shell Script 运行类型），实际调用随项目提供的 `scripts/idea-docker-up.ps1`。脚本自动完成：

1. 检查 Docker Engine。若 Docker Desktop 没有运行（包括界面关闭或引擎停止），调用 `docker desktop start` 启动；不支持该命令的旧版回退为启动安装的 Docker Desktop。最多等待 180 秒。
2. 在项目根目录执行等价于 `docker compose up -d --build --remove-orphans` 的构建和启动，三个服务为 `mysql:8.4`、由 `backend/Dockerfile` 构建的 Spring Boot、由 `frontend/Dockerfile` 构建的 Nginx + Vue 3。
3. 等待 80 端口上的 `/healthz` 与经 Nginx 转发的真实后端接口 `/api/public/registration-options` 都成功，最多 180 秒；失败会显示最近日志。成功后自动打开浏览器（脚本手工调试可加 `-NoBrowser`）。

说明：

- **Docker 版网站是 http://localhost（80 端口）**，入口为 Nginx，页面与 `/api` 同源。Docker 版不要再启动本地的 `GradeFlow Backend` / `GradeFlow Frontend`；它们使用 5173/8080，属于下面的本地开发备用模式。
- 演示数据保存在 Docker 卷 `gradeflow_gradeflow_mysql_data`，重启 IDEA 或重新运行不会清掉成绩改动。只有明确执行 `docker compose down -v`（会删除数据卷）才会重置数据库。
- 如果只想停止应用，在项目目录执行 `docker compose down`（不加 `-v`，保留数据）；停止 IDEA 的终端标签或停止脚本进程不会停止后台 `-d` 容器。如需彻底退出 Docker Desktop，可执行 `docker desktop stop`。
- 脚本依赖 Windows PowerShell 5.1、Docker Desktop CLI（已在本机 4.103.0 验证）和 WSL 2 后端。若 `80` 端口被其他程序占用，先关闭占用程序；默认配置不修改端口。
- 本机已实测两种路径：① Docker Engine 运行中但容器已停止，点 IDEA 的 `GradeFlow Docker` 后重建并启动成功；② 先用 `docker desktop stop` 完全关闭引擎，再点 IDEA 的同一个运行按钮，脚本自行启动 Docker Desktop，约半分钟内三个容器均运行/健康并打开网站。最后一次验收结果见交付目录的 `docs/idea-docker-verification/验收说明.md`。

## 二、本地 H2 开发模式（可选，不需要 Docker）

这条路线用于调试 Java/Vue 源码：由 IDEA 直接启动本地后端与 Vite，速度更快，但**不是 Docker 环境**。只做课程演示请优先使用上面的 `GradeFlow Docker`。

### 1. 打开工程

在 IDEA 中选择 **File → Open**，打开本目录：

```text
D:\java\java_projects\java_web\grademanage
```

打开后 IDE 会从根目录的 `pom.xml` 自动识别 Maven 工程和后端模块 `backend`，并开始下载/解析依赖。请等待右下角索引与 Maven 同步完成。若提示是否信任项目，选择信任。

建议在 **File → Project Structure → Project** 确认 SDK 为 **JDK 21**；在 **Settings → Build Tools → Maven** 确认使用 IDEA 自带的 Maven 以及 JDK 21。前端需要 Node.js 与 npm；本工程已在 Windows 11、IDEA 2025.3.3、OpenJDK 21、Node.js 24.18.0、npm 11.16.0 上完成实际启动和验收。不要将 Node.js 放在含特殊权限限制的目录，否则 IDE 无法读取其版本。

### 2. 启动后端（H2，端口 8080）

在 IDEA 右上角的运行配置中选择 **GradeFlow Backend**，点击绿色运行按钮。它会运行主类：

```text
com.zhiji.gradeflow.GradeFlowApplication
```

工作目录为 `backend`，激活默认 `dev` Profile，读取 `application-dev.yml`，以 H2 内存数据库启动并自动建表、装载种子数据。看到日志中的 `8080` 启动信息、且 `http://localhost:8080/api/public/registration-options` 返回 JSON 即成功。

也可以打开后端主类，点击 `main` 方法旁的绿色运行按钮；或在 IDEA 的 Maven 面板中运行 `backend → spring-boot:run`。

### 3. 启动前端（Vite，端口 5173）

在运行配置中选择 **GradeFlow Frontend**，点击绿色运行按钮。它会使用 `frontend/package.json` 的 `dev` 脚本启动 Vite。本目录的 `frontend/node_modules` 已由 `package-lock.json` 安装完成；若移动工程、删除依赖或从压缩包/版本库重新获取源码，请在 IDEA 的 Terminal 中执行一次：

```powershell
cd D:\java\java_projects\java_web\grademanage\frontend
npm.cmd ci
```

出现 `Local: http://localhost:5173/` 后，用浏览器访问：

**http://localhost:5173**

前端开发服务器会将 `/api` 请求代理到 `http://localhost:8080`。修改后端 Java 代码后重启 GradeFlow Backend；修改 Vue 代码由 Vite 热更新。

### 4. IDEA 命令行 / 手动运行（可选）

若已将 Maven、Java、Node.js 加入终端 `PATH`，也可以不用 IDEA 运行按钮而手工启动：

```powershell
cd D:\java\java_projects\java_web\grademanage
mvn clean test
mvn spring-boot:run -pl backend
```

前端另开终端：

```powershell
cd D:\java\java_projects\java_web\grademanage\frontend
npm run dev
```

### 5. 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 教务管理员 | `admin` | `Admin@123456` |
| 教师（陈思远） | `T1001` | `Teacher@123456` |
| 学生（徐可馨） | `2023010101` | `Student@123456` |

登录页也支持点击演示账号卡片一键填入。上述口令仅用于本地教学演示，请勿用于公开部署。

## 三、常见问题

- **运行配置下拉框里有很多项，选哪个**：做 Docker 演示只选 **GradeFlow Docker** 并点 ▶。`GradeFlow Backend` 与 `GradeFlow Frontend` 是本地 H2 模式的两个配置，不是 Docker；`GradeFlowApplication` 是 IDEA 自动发现的后端主类，功能与 `GradeFlow Backend` 相同，不用单独选。
- **冷启动时看到正在启动 Docker Desktop**：这是 `GradeFlow Docker` 的正常第一步。首次启动引擎可能要数十秒，不要重复点击；等终端显示绿色“启动成功”。如果超过 180 秒失败，先打开 Docker Desktop 确认左下角 `Engine running`，再重新点 ▶。
- **Docker 启动后浏览器打开的是旧缓存或端口空白**：网址必须是 `http://localhost`，确认终端表格中 `gradeflow-web-1` 和 `gradeflow-mysql-1` 为 `healthy`，`gradeflow-backend-1` 为 `Up`。刷新浏览器；不要访问 5173。
- **后端端口 8080 被占用**：可在 GradeFlow Backend 的 Run Configuration 里添加 VM/程序参数或环境变量；更简单的做法是关闭占用 8080 的进程。Docker Desktop 中的 `gradeflow` 项目只占用主机 80 端口，不冲突于本地 5173/8080。
- **前端页面能打开但接口失败**：先确认后端已启动且 `http://localhost:8080/api/public/registration-options` 可访问；Vite 的 `/api` 代理固定指向 `http://localhost:8080`。
- **依赖未加载**：右键根目录 `pom.xml` → **Maven → Reload Project**；前端删除 `node_modules` 后重新 `npm ci`。
- **H2 数据不持久**：`dev` 使用内存数据库，后端重启即恢复初始种子数据，适合演示和调试。需要持久化时使用 Docker Compose 的 MySQL 8.4 服务。
- **控制台中文乱码**：后端请求与数据库均为 UTF-8；Windows 终端建议使用 UTF-8 代码页或直接在浏览器查看界面。Maven 的 `project.build.sourceEncoding` 为 UTF-8。
- **npm PowerShell 脚本被禁止运行**：IDEA 的 GradeFlow Frontend 共享配置直接调用本机 `node.exe`，不依赖 PowerShell 执行策略。在手工终端里可使用 `npm.cmd`，或在 Windows 设置中为当前用户启用脚本执行。
- **移动或复制了工程**：`.run/GradeFlow Frontend.run.xml` 中 `package-json` 是创建配置时的绝对路径。若目录改变，在 **Run → Edit Configurations → GradeFlow Frontend** 的 `package.json` 一栏重新选择本工程的 `frontend/package.json`。

## 四、目录说明

```text
grademanage/
├─ pom.xml                   根 Maven 聚合 POM（仅聚合 backend）
├─ backend/                  Spring Boot 4 后端（Maven 模块）
│  ├─ pom.xml
│  └─ src/main/java/com/zhiji/gradeflow/
│     ├─ controller/         认证、教务、教师、学生、公共元数据接口
│     ├─ service/            业务规则、权限校验、成绩核算与发布
│     ├─ mapper/             MyBatis Mapper 接口
│     ├─ entity/ dto/ vo/    数据对象与请求响应模型
│     └─ common/ config/     统一响应、异常处理、JWT、拦截器、配置
├─ frontend/                 Vue 3 + Vite 前端
│  ├─ package.json           npm run dev / build / preview
│  └─ src/                   视图、路由、API、状态与组件
├─ scripts/                  idea-docker-up.ps1（IDEA 一键 Docker 启动）及一次性种子/验收脚本
├─ docker-compose.yml        MySQL 8.4 + 后端 + Nginx 单入口编排
├─ .env.example              Docker Compose 环境变量样例
└─ .run/                     IDEA 2025.3.3 的共享运行配置
```

项目原有交付报告、截图、Docker 验证日志以及旧版 HelloServlet 模板不混入本运行工程；旧模板备份在 `D:\java\java_backups`。

## 五、功能与演示数据

- **管理员**：教务看板；学生学籍分页、筛选、审核、编辑、启用/停用；教师档案；专业、班级、课程、学期；教学班排课；**全校成绩查询**；成绩解锁；审计日志。全校成绩为统一只读视图，支持按学生、学号、课程、教师、班级、专业搜索，按学期、结果状态、发布状态筛选，并分页查看。每条记录同时展示初修成绩、补考/重修轨迹、当前有效成绩与绩点；点击“详情”可核对原始分、各项权重及每次尝试。管理端不提供改分、登记或删除入口；草稿和未录入记录不会被当作正式成绩统计。
- **教师**：仅能看到本人任教教学班；按教学班录入平时与期末成绩，自动核算总评、绩点、等级；在成绩录入页表头调整该教学班的考核比例并点击“应用比例”重算；保存草稿；整班发布后锁定只读；对本人已发布且初修未通过的课程登记补考、重修实得成绩。
- **学生**：凭学号注册待审核；查看已发布成绩、学期成绩单、累计 GPA、加权平均分、已修/已获学分、不及格课程数；成绩单按各教学班实际生效比例展示核算结果，并区分初修原始记录与补考/重修通过后的有效成绩。
- **可配置考核比例**：每个教学班独立保存 `usual_weight` / `exam_weight`，默认 `40% / 60%`，不同课程可由授课教师按课程标准调整为例如 `30% / 70%`。两项各为 0–100、最多两位小数且合计必须为 100%。未应用的新比例只在当前页面按草稿试算，不改变服务端数据；点击“应用比例”后，服务端在同一事务内只重算该教学班已保存成绩的总评与绩点，不修改平时、期末原始分，并写入 `WEIGHT` 审计。未保存草稿仍保留，发布后成绩与比例均锁定。
- **核算规则**：按生效权重计算 `总评 = HALF_UP(平时×平时比例 + 期末×期末比例, 1)`；绩点按总评区间自动计算；发布状态、成绩与权重的关系在服务端校验，越权或已发布后修改均被拒绝。
- **补考与重修**：仅对已发布成绩单开放。初修总评 `< 60` 自动进入“待补考”；补考不设平时分，只登记考试成绩并按 **100%** 直接判定，低于 60 分进入“待重修”，达到 60 分则“补考通过”，以实际补考成绩作为有效总评与绩点依据。补考未通过可参加重修：每次重修由教师登记新的平时、考试成绩，按该教学班**当前生效权重**重新核算；低于 60 分仍保留“待重修”并可继续下一次，达到 60 分则“重修通过”，以该次**实际重修总评**计入学分与 GPA，不强制按 60 分覆盖。初修原始分与各次补考/重修记录永久保留；教师只可在“补考重修”页登记本人教学班的真实成绩，学生只读，管理员可在审计页按“补考登记”“重修登记”查询 `MAKEUP` / `RETAKE` 记录。补考/重修提交后立即生效，不提供反复修改或删除接口。

2026-12-31 更新：系统界面名称统一为“大学生成绩管理系统”，并移除侧栏旧标语卡片；管理员端新增“全校成绩”只读查询及成绩详情页。真实 Docker 环境中 Playwright 验收 **55 项通过、0 脚本/控制台错误、12 张截图**；默认已发布种子统计为：有效通过 1080 条（其中补考通过 2、重修通过 1）、待补考 36 条、待重修 2 条，已发布总记录 1118 条；选择“全部状态”可只读查看草稿和未录入记录。验收证据位于 `docs/admin-grade-requirement/`。

默认 H2 `dev` 种子数据：6 个专业、24 个班级、5 个学期、23 门课程、52 个教学班、195 条学生档案（含待审核、停用等演示记录）、13 条教师档案、1118 条已发布成绩。数据为确定性合成的演示数据，不包含真实个人信息。

## 六、测试与数据库

后端单元测试（在工程根目录执行，同时构建聚合工程的后端模块）：

```powershell
mvn test
```

`scripts/generate_seed.py` 可重新生成后端 H2、MySQL 的建表/种子脚本；`scripts/smoke_test.py` 用于针对一次性验收数据库做接口回归，会新增并清理临时数据，不要针对正在演示的正式数据运行。开发默认 H2；Docker 路线使用 MySQL 8.4，根目录 `.env` 可提供 `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD`、`APP_JWT_SECRET` 等非默认值（不提交真实密钥）。`GradeFlow Docker` 启动脚本已封装 `docker compose up -d --build`；只有需要修改容器定义或端口时才建议手工执行 Compose 命令。Docker 网页用 80，本地开发用 5173/8080，二者可同时存在但演示时只用其中一套。

2026-12-30 新增成绩权重功能后的验收：`GradePolicyTest` 49 项通过；H2、MySQL 两套接口验收均 180 项通过；独立权重接口验收通过（正反例、教师归属、状态保护、审计与持久化）；Playwright 权重端到端验收 34 项通过并采集 9 张真实页面截图。详见 `docs/weights-verification/验收说明.md`。

2026-12-30 新增补考与重修功能后的验收：

- 后端单元测试：`GradePolicyTest` 49 项 + `RemedialPolicyTest` 13 项，共 **62 项通过**，覆盖 100% 补考口径、无需补考、补考通过/未通过、重修通过/未通过、连续重修、绩点等级以及最终有效成绩判定。
- 原有接口回归：在 Docker MySQL 8.4 上重新执行 `scripts/smoke_test.py http://localhost`，**PASS 180 / FAIL 0**；审计基线已更新为包含 7 条补救种子的 49 条。
- 补考重修接口：真实 Docker MySQL 8.4 上运行独立验收脚本，**54 项通过**；覆盖未登录/跨教师/越权、DRAFT 拒绝、初修已通过无需补考、未补考不得重修、补考 100% 且 59.99 不四舍五入、补考已通过不可重修、重修多次未通过仍可继续、达 60 记通过但按实际分计 GPA、原始分与初修记录不可改、审计完整且精确两位小数、学生端有效成绩/GPA/学分。
- 浏览器端到端：Playwright 在 `http://localhost` 的真实 Nginx + Spring Boot + MySQL 环境上 **35 项通过、0 控制台/HTTP 错误、15 张截图**；种子中教师 `T1001` 的“程序设计基础（2025-2026-1，已发布）”有 48 人，其中陈瑾瑜初修 55.2 分待补考。演示可依次登记补考 59.99（未通过）→第 1 次重修 50/50 得 50.0（未通过仍待重修）→第 2 次重修 80/70 得 74.0、绩点 2.3、等级中等（重修通过）；随后用陈瑾瑜账号 `2025020305` 查看成绩单，有效总评为 74.0，初修原始 55.2 与各次记录仍保留。
- 数据库升级：`backend/src/main/resources/db/mysql/migrate_add_grade_remedial.sql` 适用于已有 MySQL 旧数据卷原地升级（新增 `grade_attempt` 表、成绩与审计约束、扩展审计动作）；已实测旧卷升级成功且原有数据保留。全新环境直接由 `schema.sql` + `data.sql` 初始化，种子包含 7 条历史 `grade_attempt` 记录（5 条补考、2 条重修）。若旧卷升级后暂未导入历史补考重修种子，新接口仍可正常运行，原有成绩及待补考状态自动判定；具体验收证据见 `docs/remedial-verification/`。
- 演示时应使用 `http://localhost`（Docker 版）或 `http://localhost:5173`（本地 H2 版）中的一套。演示前若想恢复初始种子，可在工程根目录执行 `docker compose down -v` 后重新点击 IDEA 的 `GradeFlow Docker`。
