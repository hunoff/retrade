#!/bin/bash
# 本地 Maven 启动器（确定性，绕开 cygpath 偶发失败）
# 根因：真实 Windows JVM 只认 C:/ 这种 Windows 路径，不认 /c/ unix 路径；
#       官方 mvn wrapper 靠 cygpath 转换，本沙箱偶发返回空导致 classpath 错乱。
# 本脚本全部使用 C:/ 路径，避免该问题。
# 用法：./mvn.sh <任意 mvn 参数>
set -e

# 全部 Windows 风格路径
JAVA_HOME="${JAVA_HOME:-C:/Program Files/Java/jdk-21}"
MVN_HOME="C:/apache-maven-3.9.16"

BOOT_JAR="$(ls "$MVN_HOME"/boot/plexus-classworlds-*.jar 2>/dev/null | head -1)"
if [ -z "$BOOT_JAR" ]; then
  echo "ERROR: 找不到 $MVN_HOME/boot/plexus-classworlds-*.jar" >&2
  exit 1
fi

# 项目目录：pwd 是 /c/...，转成 C:/...（仅处理 C: 盘，项目在此盘）
PROJECT_DIR="$(pwd)"
PROJECT_DIR="${PROJECT_DIR/#\/c\//C:/}"

exec "$JAVA_HOME/bin/java" \
  --add-opens java.base/java.lang=ALL-UNNAMED \
  --enable-native-access=ALL-UNNAMED \
  -classpath "$BOOT_JAR" \
  -Dclassworlds.conf="$MVN_HOME/bin/m2.conf" \
  -Dmaven.home="$MVN_HOME" \
  -Dlibrary.jansi.path="$MVN_HOME/lib/jansi-native" \
  -Dmaven.multiModuleProjectDirectory="$PROJECT_DIR" \
  org.codehaus.plexus.classworlds.launcher.Launcher "$@"
