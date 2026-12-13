老师您好，这是我的《中国天气质量大数据展示与分析系统》项目说明。

【运行环境】
JDK 17 或以上、MySQL 8.0、IntelliJ IDEA。

【运行步骤】
1. 请先在您的 MySQL 中新建数据库，并运行我提供的 init.sql 文件。
2. 使用 IntelliJ IDEA 选择 "Open"，打开我发给您的 demo1 文件夹（会自动下载 Maven 依赖）。
3. 打开 src/main/resources/application.yml，将 password 的值修改为您电脑上本地 MySQL 的密码。
4. 找到 Demo1Application.java 文件，点击绿色三角形启动。
5. 浏览器访问 http://localhost:8080。

【测试账号】
账号：admin
密码：123456

【项目亮点】
1. Spring Boot + MyBatis + MySQL。
2. 使用 ECharts 进行数据可视化，实现无刷新单页面切换。
3. 支持浅色/深色双模式一键切换。
4. 配置了 HandlerInterceptor 拦截器，未登录无法访问大屏。