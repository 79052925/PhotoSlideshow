# 构建说明 (BUILD.md)

## 项目：照片幻灯片播放器 APK

### 功能特性
- ✅ 多选照片（支持批量选取）
- ✅ 自定义翻页时间（1~30 秒滑块调节）
- ✅ 选择 MP3 背景音乐（循环播放）
- ✅ 全屏满屏填充（centerCrop）
- ✅ 淡入淡出 / 直接切换两种过渡效果
- ✅ 随机播放 / 循环播放开关
- ✅ 全屏沉浸式播放界面（隐藏状态栏/导航栏）
- ✅ 手势控制：左右滑动切换，单击暂停/继续
- ✅ 底部控制栏：上一张、暂停/播放、下一张、退出

---

## 构建步骤

### 方法一：使用 Android Studio（推荐）

1. 安装 [Android Studio](https://developer.android.google.cn/studio)
2. 打开本项目文件夹 `PhotoSlideshow`
3. 等待 Gradle Sync 完成
4. 点击 **Build → Build Bundle(s)/APK(s) → Build APK(s)**
5. APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

---

### 方法二：命令行构建（需要 Java 17+ 和 Android SDK）

**前提条件：**
- Java 17 或 Java 21（已安装并配置 JAVA_HOME）
- Android SDK（已安装 platform-34 和 build-tools 34.0.0）

```bash
# 进入项目目录
cd C:\Users\Administrator\WorkBuddy\2026-06-09-07-27-25\PhotoSlideshow

# 下载 Gradle Wrapper（如果没有 jar）
# 或者使用系统 gradle（需要 gradle 8.5）

# 设置 Android SDK 路径（创建 local.properties）
echo sdk.dir=C\:\\Users\\Administrator\\AppData\\Local\\Android\\Sdk > local.properties

# 构建 debug APK
./gradlew assembleDebug

# APK 位置
# app/build/outputs/apk/debug/app-debug.apk
```

---

### 方法三：在线构建（无需本地环境）

上传项目到 [Appetize.io](https://appetize.io) 或使用 GitHub Actions：

```yaml
# .github/workflows/build.yml
name: Build APK
on: [push]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - uses: actions/setup-java@v3
      with:
        java-version: '17'
        distribution: 'temurin'
    - run: ./gradlew assembleDebug
    - uses: actions/upload-artifact@v3
      with:
        name: app-debug.apk
        path: app/build/outputs/apk/debug/app-debug.apk
```

---

## 快速安装（已有 Java 和 Android SDK 环境的一键脚本）

```batch
@echo off
cd /d C:\Users\Administrator\WorkBuddy\2026-06-09-07-27-25\PhotoSlideshow
echo sdk.dir=C\:\\Users\\Administrator\\AppData\\Local\\Android\\Sdk > local.properties
gradlew.bat assembleDebug
echo APK: app\build\outputs\apk\debug\app-debug.apk
```

---

## 依赖库说明

| 库 | 用途 |
|---|---|
| Glide 4.16 | 图片加载 + 淡入淡出动画 |
| Material 1.11 | 现代 UI 组件（Switch、Button） |
| ViewPager2 | 备用翻页容器 |
| AndroidX AppCompat | 兼容性支持 |

---

## 使用方法

1. 安装后打开 APP，横屏自动旋转
2. 点击「选择照片」，长按可多选
3. 拖动时间滑块设置翻页间隔（1~30秒）
4. 可选：点击「选择 MP3 音乐」添加背景音乐
5. 选择「淡入淡出」或「直接切换」效果
6. 开启/关闭「随机播放」和「循环播放」
7. 点击「▶ 开始播放」进入全屏模式
8. 播放中：左右滑动切换，单击暂停/继续

---

## 注意事项

- Android 6.0+ 首次使用会弹出存储权限申请
- Android 13+ 会分别申请图片权限和音频权限
- 建议照片分辨率不超过 4K，否则可能影响流畅性
