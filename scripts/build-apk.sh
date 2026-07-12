#!/bin/bash
# 构建华为路由器插件 APK 包（对齐 OpenEE 官方 Plugin 结构）
# 参考：https://developer.huawei.com.cn/consumer/cn/doc/smarthome-Guides/31101

set -e

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
BUNDLE_JAR="$PROJECT_DIR/target/ax3-game-blocker-1.0.0.jar"
OUTPUT_APK="$PROJECT_DIR/target/ax3-game-blocker-1.0.0.apk"
WWW_DIR="$PROJECT_DIR/src/main/resources/www"

APP_NAME="游戏拦截"
APP_ID="com.huawei.gameblocker"
VERSION="1.0.0"
WEB_PORT="22880"
API_BASE="/api/gameblocker"
H5_ENTRY="www/index.html"
H5_ROOT="www/"
BUNDLE_FILE="ax3-game-blocker.jar"

echo "=== 华为路由 AX3 Pro 游戏拦截插件构建 ==="

cd "$PROJECT_DIR"

echo "[1/4] Maven 编译..."
mvn clean package -q -DskipTests

if [ ! -f "$BUNDLE_JAR" ]; then
    echo "错误: Bundle JAR 未生成: $BUNDLE_JAR"
    exit 1
fi

echo "[2/4] 准备 APK 目录结构..."
STAGING="$PROJECT_DIR/target/apk-staging"
rm -rf "$STAGING"
mkdir -p "$STAGING/META-INF" "$STAGING/www"

cat > "$STAGING/META-INF/MANIFEST.MF" << EOF
Manifest-Version: 1.0
Application-Name: $APP_NAME
Application-Id: $APP_ID
Application-Version: $VERSION
Application-Description: 禁止访问游戏相关 App 和网站
Bundle-File: $BUNDLE_FILE
Bundle-SymbolicName: $APP_ID
Bundle-Version: $VERSION
Plugin-Type: Java
Min-Router-Version: 1.0.0
Supported-Models: AX3 Pro new,AX3 Pro,AX6 new,BE3 Pro
H5-Entry: $H5_ENTRY
H5-Root: $H5_ROOT
Web-Port: $WEB_PORT
Api-Base-Path: $API_BASE
HttpService-Alias: /gameblocker
EOF

cat > "$STAGING/plugin.json" << EOF
{
  "applicationId": "$APP_ID",
  "applicationName": "$APP_NAME",
  "version": "$VERSION",
  "bundleFile": "$BUNDLE_FILE",
  "h5Entry": "$H5_ENTRY",
  "h5Root": "$H5_ROOT",
  "webPort": $WEB_PORT,
  "apiBasePath": "$API_BASE",
  "httpServiceAlias": "/gameblocker",
  "supportedModels": ["AX3 Pro new", "AX3 Pro", "AX6 new", "BE3 Pro"]
}
EOF

cp "$BUNDLE_JAR" "$STAGING/$BUNDLE_FILE"
cp -R "$WWW_DIR/." "$STAGING/www/"

echo "[3/4] 打包 APK..."
cd "$STAGING"
zip -r "$OUTPUT_APK" . -q
cd "$PROJECT_DIR"
rm -rf "$STAGING"

echo "[4/4] 构建完成!"
echo ""
echo "输出文件:"
echo "  Bundle (OSGi): $BUNDLE_JAR"
echo "  Plugin (APK): $OUTPUT_APK"
echo ""
echo "APK 结构:"
echo "  META-INF/MANIFEST.MF"
echo "  plugin.json"
echo "  $BUNDLE_FILE"
echo "  www/               # H5 管理页（智慧生活 App / HttpService）"
echo ""
echo "安装方法 (需 Debug 固件):"
echo "  1. bash scripts/install-sdk.sh ./sdk   # 可选，接入 HiLink SDK"
echo "  2. 使用华为官方插件上传工具安装 APK"
echo "  3. 浏览器访问 http://<路由器IP>:$WEB_PORT"
echo "  4. 智慧生活 App H5 入口: /gameblocker"
