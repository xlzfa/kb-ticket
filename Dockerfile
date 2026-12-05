# 先在本地或 CI 执行：mvn clean package -DskipTests
# 再构建镜像：docker build -t kb-ticket:latest .
FROM eclipse-temurin:17-jre

WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms256m -Xmx512m"

COPY target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
