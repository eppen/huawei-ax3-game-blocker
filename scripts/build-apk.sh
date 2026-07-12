#!/bin/bash
# 构建华为路由器插件 APK 包
# 将 Maven 构建的 OSGI Bundle 打包为路由器可安装的 .apk 格式

set -e

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
BUNDLE_JAR="$PROJECT_DIR/target/ax3-game-blocker-1.0.0.jar"
OUTPUT_APK="$PROJECT_DIR/target/ax3-game-blocker-1.0.0.apk"
APP_NAME="游戏拦截"
APP_ID="com.huawei.gameblocker"
VERSION="1.0.0"

echo "=== 华为路由 AX3 Pro 游戏拦截插件构建 ==="

cd "$PROJECT_DIR"

echo "[1/3] Maven 编译..."
mvn clean package -q -DskipTests

if [ ! -f "$BUNDLE_JAR" ]; then
    echo "错误: Bundle JAR 未生成: $BUNDLE_JAR"
    exit 1
fi

echo "[2/3] 打包 APK..."
mkdir -p "$PROJECT_DIR/target/apk-tmp/META-INF"

cat > "$PROJECT_DIR/target/apk-tmp/META-INF/MANIFEST.MF" << EOF
Manifest-Version: 1.0
Application-Name: $APP_NAME
Application-Id: $APP_ID
Application-Version: $VERSION
Application-Description: 禁止访问游戏相关 App 和网站
Bundle-File: ax3-game-blocker.jar
Min-Router-Version: 1.0.0
Supported-Models: AX3 Pro new,AX3 Pro,AX6 new,BE3 Pro
EOF

cp "$BUNDLE_JAR" "$PROJECT_DIR/target/apk-tmp/ax3-game-blocker.jar"
cp -r "$PROJECT_DIR/www" "$PROJECT_DIR/target/apk-tmp/www" 2>/dev/null || true

cd "$PROJECT_DIR/target/apk-tmp"
zip -r "$OUTPUT_APK" . -q
cd "$PROJECT_DIR"
rm -rf "$PROJECT_DIR/target/apk-tmp"

echo "[3/3] 构建完成!"
echo ""
echo "输出文件:"
echo "  Bundle: $BUNDLE_JAR"
echo "  APK:    $OUTPUT_APK"
echo ""
echo "安装方法:"
echo "  1. 确保路由器已升级到 Debug 固件"
echo "  2. 使用华为插件上传工具安装 APK"
echo "  3. 浏览器访问 http://<路由器IP>:22880 管理"
