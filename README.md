# APEX MOTORS · Phase 1

Java 21、Maven、Spring Boot 4.1.2、Spring MVC、MyBatis-Plus 3.5.17、Thymeleaf SSR、MySQL 8。首页路径为 /，用户登录路径为 /login。目录、品牌与详情链接暂时打开 /demo/ 下的 V1.1 原型，沿用演示 localStorage。该原型与服务端账户及数据库完全独立。

## 初始化一个新的展示库

在项目根目录打开 MySQL 8 客户端，使用有建库权限的本地账户登录。先确认实例、库名和备份。02 会 DROP 并重建表，04 会清空分类。下列顺序仅适用于新建的空库，不可用于已有业务数据的库。

```sql
SOURCE sql/01_create_database.sql
SOURCE sql/02_create_tables.sql
SOURCE sql/04_seed_categories.sql
USE apex_motors;
SOURCE sql/phase1_home.sql
SELECT COUNT(*) FROM car;
```

结果应为 21。phase1_home.sql 仅执行一次，事务写入 6 个品牌及首页所需的 21 个车型记录。商品编码为本阶段显式分配的 APEX-001 至 APEX-021，排序与 ID 独立。图片直接使用已有静态文件，完整规格、来源与 77 条图库数据库记录留待种子迁移。后续补齐脚本应按已有 ID 更新，避免重复插入或重建主键。

## 启动应用

为应用准备单独的 MySQL 用户。本阶段只需对 brand、car 和 user 的读取权限。用环境变量传入 JDBC URL、用户名及数据库密码。应用不会自动执行 SQL。PowerShell 示例：

```powershell
$env:APEX_DB_URL = 'jdbc:mysql://localhost:3306/apex_motors'
$env:APEX_DB_USER = Read-Host '数据库用户名'
$dbCredential = Get-Credential -UserName $env:APEX_DB_USER -Message '数据库连接密码'
$env:APEX_DB_PASSWORD = $dbCredential.GetNetworkCredential().Password
mvn package
java -jar target/apex-motors-0.1.0.jar
```

访问 [本机首页](http://localhost:8080/)。如需指定其他端口，可在 JAR 后添加 --server.port=8081。退出后清除当前终端的 APEX_DB_PASSWORD 环境变量。测试账户应在目标环境独立准备，user.password_hash 填 BCrypt 散列。仓库未预置账户密码。

## 隔离验收

先运行 mvn package，然后在项目根目录执行：

```powershell
python tests/phase1_smoke.py
```

需 Python 3、Java 21，且 mysql 和 mysqld 位于 PATH。脚本会创建临时数据目录，以随机密码和独立回环端口运行 MySQL，将原始初始化 SQL 在内存中切换到 apex_motors_test，再启动可执行 JAR。验收后关闭应用并通过 SHUTDOWN 关闭测试数据库。测试独立于默认 3306 实例。

已实测 Java 21.0.10、Maven 3.9.16、MySQL 8.0.46。HTTP 验证首页推荐顺序、分页不重复、最后一页 3 条、图片响应与原始文件一致，以及匿名管理页重定向、错误页码 400、登录 POST 缺少 CSRF 令牌 403。首页真实 Mapper 分页结果同时验证自动配置和 MySQL 分页插件。视觉沿用原型 CSS，本次未运行新首页的浏览器截图对比。

## 文件变更清单

| 路径 | 内容 |
| --- | --- |
| pom.xml、.gitignore | Maven 单体工程、资源打包、本地配置与构建产物忽略 |
| src/main/java/com/apex/motors/ApexApplication.java | 应用入口和 Mapper 扫描 |
| config/WebConfig.java（以下 Java 路径相对上述包） | MySQL 分页、Session/角色和 CSRF 拦截、兼容原型图片路径 |
| controller/HomeController.java、controller/LoginController.java、controller/Errors.java | 首页、登录退出、参数与数据库异常处理 |
| dto/HomeQuery.java、vo/HomeView.java | 分页输入及校验、首页模型和卡片 |
| service/HomeService.java、service/impl/HomeServiceImpl.java、service/impl/LoginService.java | 首页查询编排、认证 |
| entity/Car.java、mapper/CarMapper.java | 车型映射和 BaseMapper |
| src/main/resources/application.properties | 环境变量数据源配置 |
| src/main/resources/templates/fragments/common.html | head、header、footer |
| src/main/resources/templates/home.html、login.html、problem.html | 首页、登录、异常视图 |
| sql/phase1_home.sql | 独立空库的首页演示基线 |
| tests/phase1_smoke.py、README.md | 隔离集成测试、运行和初始化说明 |

订单、支付、补货、正式后台及图库查询尚待后续阶段。已登录用户的角色隔离与禁用账号复核代码已接入拦截器，本轮冒烟测试覆盖匿名路径，没有验证完整角色矩阵。
