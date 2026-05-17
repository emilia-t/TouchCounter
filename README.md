# TouchCounter

TouchCounter 是一款主要使用 Java 开发的 Android 计数器应用，参考了 Tapsle 计数器的核心体验：快速点击计数、多计数器管理、目标进度、锁定、触感/声音反馈、深色模式以及数据导入导出。

## 功能

- 点击大数字增加计数，长按大数字减少计数
- 支持多个计数器，并可快速切换
- 支持自定义名称、步长和目标值
- 支持锁定计数器，避免误触修改
- 支持震动和提示音反馈
- 支持浅色/深色模式
- 使用 SharedPreferences 自动保存本地数据
- 支持 JSON 复制、分享、导入和导出

## 项目结构

- `app/src/main/java/com/touchcounter/app/MainActivity.java`：核心 Java 逻辑和原生动态 UI
- `app/src/main/res/`：应用名称、主题、图标和基础样式资源
- `build.gradle`、`settings.gradle`、`app/build.gradle`：Gradle Android 工程配置

## 构建

本项目需要本机安装 Android SDK，并配置以下任意一种方式：

- 设置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`
- 或在仓库根目录创建 `local.properties`，写入 `sdk.dir=你的AndroidSdk路径`

配置完成后运行：

```bash
gradle assembleDebug
```
