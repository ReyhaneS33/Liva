#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_SDK="${ANDROID_SDK_ROOT:-/tmp/android-sdk}"
BUILD_TOOLS="${ANDROID_SDK}/build-tools/35.0.0"
PLATFORM_JAR="${ANDROID_SDK}/platforms/android-34/android.jar"
ECJ_JAR="${ANDROID_SDK}/ecj.jar"
JUNIT_JAR="${ANDROID_SDK}/junit-4.13.2.jar"
HAMCREST_JAR="${ANDROID_SDK}/hamcrest-core-1.3.jar"

if [[ -z "${JAVA_HOME:-}" ]] && [[ -x "/tmp/jdk-env/bin/python" ]]; then
    JAVA_HOME="$(/tmp/jdk-env/bin/python -c 'import jdk4py; print(jdk4py.JAVA_HOME)')"
    export JAVA_HOME
fi

JAVA_BIN="${JAVA_HOME}/bin/java"
KEYTOOL_BIN="${JAVA_HOME}/bin/keytool"
AAPT2_BIN="${BUILD_TOOLS}/aapt2"
ZIPALIGN_BIN="${BUILD_TOOLS}/zipalign"
D8_JAR="${BUILD_TOOLS}/lib/d8.jar"
LAMBDA_STUBS="${BUILD_TOOLS}/core-lambda-stubs.jar"
APKSIGNER_JAR="${BUILD_TOOLS}/lib/apksigner.jar"

WORK_DIR="/tmp/liva-apk-build"
rm -rf "${WORK_DIR}"
mkdir -p "${WORK_DIR}/compiled_res" \
         "${WORK_DIR}/gen" \
         "${WORK_DIR}/classes" \
         "${WORK_DIR}/test_classes" \
         "${WORK_DIR}/dex"

echo "==> [1/7] Compiling Android resources with aapt2..."
"${AAPT2_BIN}" compile \
    --dir "${PROJECT_ROOT}/app/src/main/res" \
    -o "${WORK_DIR}/compiled_res/resources.zip"

echo "==> [2/7] Linking resources & AndroidManifest.xml with aapt2..."
"${AAPT2_BIN}" link \
    -I "${PLATFORM_JAR}" \
    --manifest "${PROJECT_ROOT}/app/src/main/AndroidManifest.xml" \
    --java "${WORK_DIR}/gen" \
    --min-sdk-version 26 \
    --target-sdk-version 34 \
    --version-code 4 \
    --version-name "1.2.1" \
    --auto-add-overlay \
    -o "${WORK_DIR}/Liva-unaligned.apk" \
    "${WORK_DIR}/compiled_res/resources.zip"

echo "==> [3/7] Compiling Java sources against Android API 34..."
find "${PROJECT_ROOT}/app/src/main/java" "${WORK_DIR}/gen" -name "*.java" > "${WORK_DIR}/sources.txt"
"${JAVA_BIN}" -jar "${ECJ_JAR}" \
    -8 \
    -bootclasspath "${PLATFORM_JAR}:${LAMBDA_STUBS}" \
    -encoding UTF-8 \
    -d "${WORK_DIR}/classes" \
    @"${WORK_DIR}/sources.txt"

echo "==> [4/7] Compiling & running JUnit 4 unit tests..."
find "${PROJECT_ROOT}/app/src/test/java" -name "*.java" > "${WORK_DIR}/test_sources.txt"
"${JAVA_BIN}" -jar "${ECJ_JAR}" \
    -8 \
    -bootclasspath "${PLATFORM_JAR}:${LAMBDA_STUBS}" \
    -encoding UTF-8 \
    -classpath "${WORK_DIR}/classes:${JUNIT_JAR}:${HAMCREST_JAR}" \
    -d "${WORK_DIR}/test_classes" \
    @"${WORK_DIR}/test_sources.txt"

"${JAVA_BIN}" -cp "${WORK_DIR}/test_classes:${WORK_DIR}/classes:${PLATFORM_JAR}:${JUNIT_JAR}:${HAMCREST_JAR}" \
    org.junit.runner.JUnitCore \
    com.liva.app.JalaliCalendarTest \
    com.liva.app.DateTimeUtilsTest \
    com.liva.app.FileUtilsTest \
    com.liva.app.ModelValidationTest

echo "==> [5/7] Compiling JVM classes to Dalvik DEX with d8..."
find "${WORK_DIR}/classes" -name "*.class" > "${WORK_DIR}/class_files.txt"
"${JAVA_BIN}" -cp "${D8_JAR}" com.android.tools.r8.D8 \
    --release \
    --min-api 26 \
    --lib "${PLATFORM_JAR}" \
    --output "${WORK_DIR}/dex" \
    @"${WORK_DIR}/class_files.txt"

echo "==> [6/7] Packaging classes.dex & running zipalign..."
(cd "${WORK_DIR}/dex" && zip -q -u "${WORK_DIR}/Liva-unaligned.apk" classes.dex)
"${ZIPALIGN_BIN}" -p -f 4 "${WORK_DIR}/Liva-unaligned.apk" "${WORK_DIR}/Liva-aligned.apk"

echo "==> [7/7] Signing Liva.apk (APK Signature Scheme v1 + v2 + v3) & verifying..."
mkdir -p /tmp/liva-keystore
KEYSTORE_PATH="/tmp/liva-keystore/liva-release.keystore"
if [[ ! -f "${KEYSTORE_PATH}" ]]; then
    "${KEYTOOL_BIN}" -genkeypair \
        -keystore "${KEYSTORE_PATH}" \
        -storepass "liva2026" \
        -keypass "liva2026" \
        -alias "liva_key" \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=Liva App, OU=Mobile, O=Liva, L=Tehran, ST=Tehran, C=IR" \
        -noprompt
fi

"${JAVA_BIN}" -jar "${APKSIGNER_JAR}" sign \
    --ks "${KEYSTORE_PATH}" \
    --ks-key-alias "liva_key" \
    --ks-pass pass:liva2026 \
    --key-pass pass:liva2026 \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --v4-signing-enabled false \
    --out "${PROJECT_ROOT}/Liva.apk" \
    "${WORK_DIR}/Liva-aligned.apk"

"${JAVA_BIN}" -jar "${APKSIGNER_JAR}" verify --verbose "${PROJECT_ROOT}/Liva.apk"
echo "==> Build complete: ${PROJECT_ROOT}/Liva.apk"
ls -lh "${PROJECT_ROOT}/Liva.apk"
