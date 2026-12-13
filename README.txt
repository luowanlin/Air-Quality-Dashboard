老师您好，这是我的《中国天气质量大数据展示与分析系统》项目说明。

【运行环境】
JDK 17 或以上、MySQL 8.0、IntelliJ IDEA。

【运行步骤】
1. 请先在您的 MySQL 中新建数据库，并运行我提供的 init.sql 文件。
2. 使用 IntelliJ IDEA 选择 "Open"，打开我发给您的 demo1 文件夹（会自动下载 Maven 依赖）。
3. 打开 src/main/resources/application.yml，将 password 的值修改为您电脑上本地 MySQL 的密码。
4. 找到 Demo1Application.java 文件，点击绿色三角形启动。
5. 浏览器访问 http://localhost:8081。

【真实天气数据同步】
1. 在 application.yml 的 qweather.key 中已配置和风天气 API Key，qweather.host 已填好专属 API Host。
2. 若换成自己的账号，请登录和风天气控制台，在“设置”中复制 API Host，
   替换 application.yml 中 qweather.host 的值（也可以用环境变量 QWEATHER_HOST 指定）。
   使用已停用的公共域名会返回 403 Invalid Host。
3. 启动项目后浏览器访问 http://localhost:8081/api/fetch-real-data，
   即可拉取北京、上海、广州、武汉四个城市的实时空气质量（AQI、PM2.5、PM10、等级）并写入数据库，
   之后刷新大屏就能看到最新数据。

【测试账号】
账号：admin
密码：123456

【项目亮点】
1. Spring Boot + MyBatis + MySQL。
2. 使用 ECharts 进行数据可视化，实现无刷新单页面切换。
3. 支持浅色/深色双模式一键切换。
4. 配置了 HandlerInterceptor 拦截器，未登录无法访问大屏。