# APEX MOTORS

高端超跑商城课程项目。前台支持浏览、收藏、对比、购车清单、模拟全款支付和试驾预约。后台维护品牌、分类、车型、图片和规格，处理库存、订单、预约和用户。车型价格参考公开报价，交易与库存用于教学模拟。 [车型价格及规格来源](docs/vehicle-research/CATALOG_REFERENCE.md)

[最终验收](docs/FINAL_ACCEPTANCE_REPORT.md) · [需求追踪](docs/PRD_TRACEABILITY_MATRIX.md) · [架构图](docs/uml/01-system.svg) · [素材来源](docs/vehicle-research/IMAGE_SOURCES.md)

## 运行环境

Windows PowerShell，JDK 21，Maven 3.9，MySQL 8。Spring Boot 4.1.2、MyBatis-Plus 3.5.17 和 Thymeleaf 由 Maven 管理。验收脚本需要 Python 3、Node.js 22 或更新版本、Edge 和 PATH 中的 mysql、mysqld、mvn.cmd。项目根目录是执行目录。

## 配置与启动

确认已有可用的 MySQL 数据源后，在同一个终端配置连接参数并启动项目。请按本机环境替换数据库账号。

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://localhost:3306/apex_motors?serverTimezone=Asia/Shanghai'
$env:SPRING_DATASOURCE_USERNAME = 'apex_app'
$env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('',(Read-Host 'MySQL 密码' -AsSecureString)).Password
mvn -DskipTests package
java -jar target/apex-motors-0.1.0.jar
```

开发时也可用 `mvn spring-boot:run`。首页使用 HTTP 8080。若浏览器显示 ERR_SSL_PROTOCOL_ERROR，检查地址栏的协议。 [首页](http://localhost:8080/) · [后台](http://localhost:8080/admin/login)

## 账号

普通用户可在 [注册页面](http://localhost:8080/register) 注册。首次创建管理员时在配置好数据源的终端执行以下命令，按提示输入 8 至 72 字节的密码。脚本向 user 表写入 BCrypt 散列、ADMIN 和 ENABLED。账号已存在时使用现有账号登录。

```powershell
mvn dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
$cp = (Get-Content target/classpath.txt -Raw).Trim()
java -cp $cp scripts/CreateAccount admin ADMIN ENABLED
```

## 测试

使用独立项目副本，避免覆盖正在运行的 JAR。验收脚本生成临时 MySQL 数据目录、回环端口、随机密码和测试账号，运行 Maven package 与 test，启动 JAR 并调用 Edge，最后关闭应用和临时数据库。测试截图保存在 docs/screenshots。仅在隔离库中单独执行 Java 测试，部分用例会修改库存和订单。

```powershell
python -X utf8 tests/phase8_final.py
```

若 Edge 位于非默认路径，配置 EDGE_BINARY。IDEA 单类运行时使用独立的测试库，通过 SPRING_DATASOURCE_URL、SPRING_DATASOURCE_USERNAME、SPRING_DATASOURCE_PASSWORD 指定连接。测试结束后关闭终端清除临时环境变量。

## 目录

| 目录 | 职责 |
|---|---|
| src/main/java/com/apex/motors | config 拦截和分页，controller 路由，service 规则和事务，mapper SQL，entity 数据映射，dto 输入，vo 页面模型 |
| src/main/resources | templates SSR 页面与片段，static 样式、交互和图片 |
| sql | 数据库脚本 |
| src/test/java | Mapper、Service、MockMvc 和事务测试 |
| tests | MySQL 隔离环境、HTTP 并发、Edge 回归 |
| scripts | 账号创建等本地工具 |
| docs | 验收报告、素材登记、截图和 UML |
