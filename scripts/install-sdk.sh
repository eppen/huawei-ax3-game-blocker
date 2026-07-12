#!/bin/bash
# 华为路由器插件 SDK 安装脚本
# 从华为开发者官网下载 SDK 后，执行此脚本导入本地 Maven 仓库
#
# 下载地址：华为开发者联盟 → 搜索"路由器插件开发"
# 需要文件：hilink-coreapi.jar, hilink-rest.jar, osgi-core.jar

set -e

SDK_DIR="${1:-./sdk}"
VERSION="1.0.0"

if [ ! -d "$SDK_DIR" ]; then
    echo "错误: SDK 目录不存在: $SDK_DIR"
    echo ""
    echo "使用方法:"
    echo "  1. 访问 https://developer.huawei.com 搜索路由器插件开发文档"
    echo "  2. 下载 SDK 开发包并解压到 ./sdk 目录"
    echo "  3. 执行: bash scripts/install-sdk.sh ./sdk"
    echo ""
    echo "申请 Debug 固件:"
    echo "  发送路由器序列号到华为开发者支持邮箱"
    echo "  等待适配完成后更新固件到 Debug 版本"
    exit 1
fi

install_jar() {
    local groupId=$1
    local artifactId=$2
    local jarFile=$3

    if [ -f "$jarFile" ]; then
        mvn install:install-file \
            -DgroupId="$groupId" \
            -DartifactId="$artifactId" \
            -Dversion="$VERSION" \
            -Dpackaging=jar \
            -Dfile="$jarFile" \
            -q
        echo "✓ 已安装: $artifactId"
    else
        echo "✗ 未找到: $jarFile"
    fi
}

echo "=== 安装华为路由器插件 SDK ==="

install_jar "com.huawei.hilink" "hilink-coreapi" "$SDK_DIR/hilink-coreapi.jar"
install_jar "com.huawei.hilink" "hilink-rest" "$SDK_DIR/hilink-rest.jar"
install_jar "com.huawei.hilink" "hilink-openapi" "$SDK_DIR/hilink-openapi.jar"

echo ""
echo "SDK 安装完成。现在可以执行: mvn clean package"
