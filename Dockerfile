# ============================================================
# 中国天气质量大数据展示与分析系统 - Docker 镜像
# 本地验证：docker build -t air-quality-demo .
# 云平台（Render 等）会自动执行 docker build，本机不装 Docker 也能部署
# ============================================================

# ---------- 第 1 阶段：用 Maven 在容器内打包（本机不需要装 Maven / JDK） ----------
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# 先只拷贝 pom.xml 预下载依赖；pom 未变化时可复用缓存，加快后续构建
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# 再拷贝源码打包（跳过测试，部署阶段没必要跑）
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- 第 2 阶段：只保留 JRE + Jar，镜像更小 ----------
FROM eclipse-temurin:17-jre

# 时区设为上海，保证日志时间与数据库时间一致
ENV TZ=Asia/Shanghai

WORKDIR /app

# 复制可执行 Jar（spring-boot-maven-plugin repackage 产物）
# 注意：pom.xml 里不能给插件加 <skip>true</skip>，否则这里复制到的 jar 无法启动
COPY --from=builder /build/target/*.jar app.jar

# Render 免费实例仅 512MB 内存，限制堆大小避免容器被系统杀掉；
# 需要调整时在云平台覆盖 JAVA_OPTS 环境变量即可
ENV JAVA_OPTS="-Xms64m -Xmx300m -Xss512k -XX:+UseSerialGC"

# 容器内端口（实际监听端口由云平台注入的 PORT 环境变量决定，默认 8080）
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
