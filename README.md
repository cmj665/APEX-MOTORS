# APEX MOTORS · Phase 2

Java 21、Maven、Spring Boot 4.1.2、Spring MVC、MyBatis-Plus 3.5.17、Thymeleaf SSR、MySQL 8。

首页 `/`、车型列表 `/cars`、车型详情 `/cars/{id}`、品牌展厅 `/brands`、登录 `/login`。原型入口为 `/demo/index.html`。

项目目录中，`sql/` 存放数据库脚本，`scripts/` 存放 Windows 工具，`tests/` 存放验收脚本。设计文档、报告和截图保存在本地 `docs/`，Git 会忽略该目录。

## 初始化展示库

Windows PowerShell 可直接运行 `.\scripts\init_database.cmd`。脚本使用本机 3306 端口和 root 账号，交互式输入密码，按 UTF-8 批处理执行 01–06，遇到 SQL 错误立即停止。成功时依次显示 13 张表和 6、30、21、54、77 条记录。

也可在 MySQL 客户端执行 `SOURCE sql/apex_motors_full.sql`，一次完成初始化和关联检查。分步执行时按下方顺序运行。

在项目根目录打开 MySQL 8 客户端，使用有建库、建表、ALTER、临时表及读写权限的账号。确认目标实例和库名，已有库先备份。脚本固定使用 apex_motors。遇到 SQL 错误应停止执行，断开连接回滚未提交事务，排查后再重试。

```sql
SOURCE sql/01_create_database.sql
SOURCE sql/02_create_tables.sql
SOURCE sql/03_seed_brands.sql
SOURCE sql/04_seed_categories.sql
SOURCE sql/05_seed_cars.sql
SOURCE sql/06_seed_car_images.sql
SELECT COUNT(*) FROM car;
SELECT COUNT(*) FROM car_image;
```

预期 21 款车型、77 张图片。Phase 1 库可按相同顺序升级。02 仅创建缺失表，并按需更新生产状态列和图库唯一索引。03–06 逐个提交事务，保留已有价格、库存和版本。旧版 phase1_home.sql 仅用于复现旧库。商品编码沿用 APEX-001 至 APEX-021。已有自定义库须先核对 ID、编码和关联，重复图库路径会阻止唯一索引建立。

## 启动应用

为应用准备单独的 MySQL 用户，授予 brand、category、car、car_spec、car_image 和 user 的读取权限。应用不会自动执行 SQL。

默认使用 dev 配置。在 IDEA 中可直接运行 ApexApplication。若使用本地配置，在 src/main/resources 下创建 application-dev.yaml，填入以下内容并替换用户名和密码。该文件由 Git 忽略。使用本机 root 账号时，可运行 `.\scripts\connect_local.ps1` 验证连接并更新本地密码。

```yaml
spring:
  datasource:
    url: 'jdbc:mysql://localhost:3306/apex_motors?serverTimezone=Asia/Shanghai'
    username: '你的 MySQL 用户名'
    password: '你的 MySQL 密码'
```

开发配置连接 localhost:3306/apex_motors。也可通过 Spring Boot 环境变量覆盖连接信息。PowerShell 示例：

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://localhost:3306/apex_motors'
$env:SPRING_DATASOURCE_USERNAME = Read-Host '数据库用户名'
$dbCredential = Get-Credential -UserName $env:SPRING_DATASOURCE_USERNAME -Message '数据库连接密码'
$env:SPRING_DATASOURCE_PASSWORD = $dbCredential.GetNetworkCredential().Password
mvn package
java -jar target/apex-motors-0.1.0.jar
```

访问 [本机首页](http://localhost:8080/)。如需指定其他端口，可在 JAR 后添加 --server.port=8081。退出后清除当前终端的 SPRING_DATASOURCE_PASSWORD 环境变量。测试账户应在目标环境独立准备，user.password_hash 填 BCrypt 散列。仓库未预置账户密码。

## 隔离验收

先运行 mvn package，然后在项目根目录执行：

```powershell
python tests/phase2_seed.py
```

需 Python 3、Java 21，且 mysql 和 mysqld 位于 PATH。脚本会创建临时数据目录，以随机密码和独立回环端口运行 MySQL，将原始初始化 SQL 在内存中切换到 apex_motors_test，执行两轮导入并比对五张表，模拟 Phase 1 升级，再启动可执行 JAR。验收后关闭应用并通过 SHUTDOWN 关闭测试数据库。测试独立于默认 3306 实例。

已实测 Java 21.0.10、Maven 3.9.16、MySQL 8.0.46。HTTP 验证首页推荐顺序、分页不重复、最后一页 3 条、图片响应与原始文件一致，以及匿名管理页重定向、错误页码 400、登录 POST 缺少 CSRF 令牌 403。首页真实 Mapper 分页结果同时验证自动配置和 MySQL 分页插件。视觉沿用原型 CSS，本次未运行新首页的浏览器截图对比。

## Phase 1 文件变更清单

| 路径 | 内容 |
| --- | --- |
| pom.xml、.gitignore | Maven 单体工程、资源打包、本地配置与构建产物忽略 |
| src/main/java/com/apex/motors/ApexApplication.java | 应用入口和 Mapper 扫描 |
| config/WebConfig.java（以下 Java 路径相对上述包） | MySQL 分页、Session/角色和 CSRF 拦截、兼容原型图片路径 |
| controller/HomeController.java、controller/LoginController.java、controller/Errors.java | 首页、登录退出、参数与数据库异常处理 |
| dto/HomeQuery.java、vo/HomeView.java | 分页输入及校验、首页模型和卡片 |
| service/HomeService.java、service/impl/HomeServiceImpl.java、service/impl/LoginService.java | 首页查询编排、认证 |
| entity/Car.java、mapper/CarMapper.java | 车型映射和 BaseMapper |
| src/main/resources/application.yaml、application-dev.yaml | 公共配置与本地开发配置 |
| src/main/resources/templates/fragments/common.html | head、header、footer |
| src/main/resources/templates/home.html、login.html、problem.html | 首页、登录、异常视图 |
| sql/phase1_home.sql | 独立空库的首页演示基线 |
| tests/phase1_smoke.py、README.md | 隔离集成测试、运行和初始化说明 |

订单、支付、补货、正式后台及图库查询尚待后续阶段。已登录用户的角色隔离与禁用账号复核代码已接入拦截器，本轮冒烟测试覆盖匿名路径，没有验证完整角色矩阵。
