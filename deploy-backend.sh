#!/bin/bash
set -e

# --- 配置区 ---
# 主机信息禁止硬编码进仓库：执行前先 export SERVER_IP=... （SERVER_USER 可选，默认 root）
SERVER_IP="${SERVER_IP:?请先导出 SERVER_IP 环境变量}"
SERVER_USER="${SERVER_USER:-root}"
REMOTE_JAR_PATH="/opt/polaris/app.jar"
LOCAL_JAR_PATH="target/java_weather_system-0.0.1-SNAPSHOT.jar" # 改成你实际打包出来的jar名
# -------------

echo "🚀 1. 开始打包后端..."
./mvnw clean package -DskipTests

echo "📦 2. 传输 JAR 包到云服务器..."
scp $LOCAL_JAR_PATH $SERVER_USER@$SERVER_IP:$REMOTE_JAR_PATH

echo "🔄 3. 重启云端服务..."
ssh $SERVER_USER@$SERVER_IP "systemctl restart polaris"

echo "✅ 后端部署完成！"