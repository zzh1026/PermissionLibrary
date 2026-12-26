# PermissionLibrary 现代化体检报告

> 审计日期：2026-12-25。方法：静态阅读仓库中的 Gradle 配置、两个模块的 Manifest、`permissionlibrary` 的 14 个 Java 源文件及资源；未下载任何依赖，未执行 Gradle Sync/编译。本报告的“阻断”是指以 **Gradle 8+、AGP 8+、compileSdk 34+、AndroidX** 为目标时的预期结果。

## 现状概览

这是一个 Groovy DSL 的双模块项目：`app` 是演示应用，`permissionlibrary` 是以 `PermissionManager` 为入口的 Java 权限库，底层封装 AndPermission，并额外提供申请前提示和设置页提示对话框。仓库只有源码与旧配置：没有 `gradlew`、`gradlew.bat` 或 `gradle/wrapper/gradle-wrapper.properties`；根 `.gitignore` 还忽略了这三个本应提交的 Wrapper 文件（[.gitignore:4-6](.gitignore#L4-L6)）。也没有实际的 `src/test`、`src/androidTest` 或 CI 配置。

当前版本基线如下：

| 项目 | 现状 | 位置 |
| --- | --- | --- |
| Android Gradle Plugin | `com.android.tools.build:gradle:2.3.3` | [build.gradle:8](build.gradle#L8) |
| 仓库 | 仅 `jcenter()` | [build.gradle:5、17](build.gradle#L5) |
| Gradle/JDK | 未提交 Wrapper，也未声明 JDK | 根目录、[gradle.properties](gradle.properties) |
| SDK | app：compile `26` / min `19` / target `23`；库：compile `26` / min `19` / target `26` | [app/build.gradle:4、8-9](app/build.gradle#L4)、[permissionlibrary/build.gradle:4、8-9](permissionlibrary/build.gradle#L4) |
| Support 依赖 | `appcompat-v7:26.+`（动态版本），ConstraintLayout `1.0.2` | [app/build.gradle:27-28](app/build.gradle#L27) |
| 库依赖 | `appcompat-v7:26.+`、AndPermission `1.1.0` | [permissionlibrary/build.gradle:26-29](permissionlibrary/build.gradle#L26) |
| AndroidX 状态 | 未启用；源码/布局仍使用 `android.support.*` | [MainActivity.java:3](app/src/main/java/com/zzh/permissionlib/MainActivity.java#L3)、[activity_main.xml:2](app/src/main/res/layout/activity_main.xml#L2)、[RequestListener.java:4](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionListener/RequestListener.java#L4) |

结论：**原样项目不能作为 Gradle 8+/AGP 8+、compileSdk 34+、AndroidX 项目编译。** 先修复构建脚手架和 AndroidX 迁移，再处理 AndPermission API 与新 Android 权限行为，才有可验证的升级路径。

## 阻断编译的问题（按严重程度排序）

### P0：构建脚手架与仓库不可用

1. **AGP `2.3.3` 不能与 Gradle 8+/AGP 8+ 目标并存。** 根项目在 [build.gradle:3-18](build.gradle#L3) 用旧式 `buildscript` 只加载 `2.3.3`。官方兼容表中 AGP `2.3.0+` 的 Gradle 基线是 `3.3+`，而 AGP `8.0` 至少需要 Gradle `8.0` 和 JDK `17`；因此不能仅把本机 Gradle 换成 8+ 后继续使用该插件。项目还没有 Wrapper，构建版本不可复现。

2. **唯一仓库 `jcenter()` 已不应作为依赖来源。** [build.gradle:5、17](build.gradle#L5) 没有 `google()` 或 `mavenCentral()`，插件、AndroidX 和多数现代 Android 工件均无法按现代仓库策略解析；AndPermission `1.1.0` 的可解析性也不应再押在 JCenter 上。升级时必须改为 `google()` + `mavenCentral()`，并实际执行一次依赖解析以确认旧工件是否仍可从 Central 获得。

3. **Gradle 7 起移除的 `compile` 配置仍被使用。** 两模块均有 `compile`（[app/build.gradle:23、27-30](app/build.gradle#L23)，[permissionlibrary/build.gradle:25-29](permissionlibrary/build.gradle#L25)）。在现代 Android 插件下应分别迁移为 `implementation`（必要时对外暴露 API 的才用 `api`）；否则配置阶段即可失败。

4. **AGP 8 要求每个 Android 模块在 DSL 设置 `namespace`。** app 和 library 都只在 Manifest 写了 `package`（[app/src/main/AndroidManifest.xml:3](app/src/main/AndroidManifest.xml#L3)、[permissionlibrary/src/main/AndroidManifest.xml:3](permissionlibrary/src/main/AndroidManifest.xml#L3)），却没有任何 `namespace`。应分别保留 `com.zzh.permissionlib`、`com.zzh.permissionlibrary` 作为 `android { namespace ... }`，并从 Manifest 移除 `package`。

### P1：AndroidX 与 SDK 目标造成的编译/打包障碍

5. **全仓仍是 Support Library，不能与 AndroidX 依赖混用。** 具体包括：
   - `com.android.support:appcompat-v7:26.+` 在 app 和库中（上述两个 build 文件）；`26.+` 同时是不可复现的动态版本。
   - app 的 `com.android.support.constraint:constraint-layout:1.0.2`（[app/build.gradle:28](app/build.gradle#L28)）和 XML 类名 `android.support.constraint.ConstraintLayout`（[activity_main.xml:2](app/src/main/res/layout/activity_main.xml#L2)）。
   - `android.support.v7.app.AppCompatActivity`（[MainActivity.java:3](app/src/main/java/com/zzh/permissionlib/MainActivity.java#L3)）。
   - 两个公开回调接口的 `android.support.annotation.NonNull`（[OnPermissionListener.java:3](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionListener/OnPermissionListener.java#L3)、[RequestListener.java:4](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionListener/RequestListener.java#L4)）。
   - 两模块的测试 runner 字符串 `android.support.test.runner.AndroidJUnitRunner`（[app/build.gradle:12](app/build.gradle#L12)、[permissionlibrary/build.gradle:13](permissionlibrary/build.gradle#L13)）。

   使用 `android.useAndroidX=true` 后这些引用不会自动变成 AndroidX；它们必须改写，或仅把 `android.enableJetifier=true` 作为迁移期间的兼容措施。否则 AndroidX/Support 混用将导致缺类或重复类问题。

6. **SDK 配置停在 API 26，且 app 的 target 仍是 `23`。** `compileSdkVersion 26`（两模块第 4 行）无法满足 compileSdk `34+`；`buildToolsVersion "26.0.1"`（两模块第 5 行）也不应强行固定。将 app 和库改为 `compileSdk 34`、显式评估并提高 app `targetSdk` 至 `34`；库的 `targetSdk` 一般不必作为 AAR 消费者的行为开关，可审慎保留或对齐。升级 target 后，app 的带 `MAIN`/`LAUNCHER` intent-filter 的 `MainActivity` 必须加 `android:exported="true"`（[app/src/main/AndroidManifest.xml:12-18](app/src/main/AndroidManifest.xml#L12)），否则面向 Android 12+ 的 Manifest 合并会失败。

7. **AndPermission `1.1.0` 是 Support 时代 API，不能只改坐标。** [permissionlibrary/build.gradle:29](permissionlibrary/build.gradle#L29) 固定 `com.yanzhenjie:permission:1.1.0`；库中直接使用了旧链式 API 和类型：`AndPermission.with(...).requestCode(...).rationale(...).callback(...)`（[PermissionManager.java:119-125](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionManager.java#L119)）、`RationaleListener`（[RequestRationaleListener.java:8](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionListener/RequestRationaleListener.java#L8)）、`PermissionListener`（[RequestListener.java:12](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionListener/RequestListener.java#L12)）和 `SettingService`（[SettingDialog.java:10](permissionlibrary/src/main/java/com/zzh/permissionlibrary/settingdialog/SettingDialog.java#L10)）。AndPermission 2.x 的官方用法为 AndroidX-only，当前 README 示例坐标为 `com.yanzhenjie:permission:2.0.3`，请求链包含 `.runtime()`、`.onGranted()`、`.onDenied()`；因此升级是一次有测试保障的 API 适配，不是版本号替换。

### P2：源码和运行时现代化风险

8. **Android 13/14 权限模型与 2017 年的权限组假设不一致。** [PermissionInfo.java:25-29](permissionlibrary/src/main/java/com/zzh/permissionlibrary/permissionconfig/PermissionInfo.java#L25) 直接采用 AndPermission 的 `Permission.STORAGE`、`LOCATION`、`PHONE`、`SMS` 等旧分组，默认申请存储/定位/相机（[PermissionManager.java:94-96](permissionlibrary/src/main/java/com/zzh/permissionlibrary/PermissionManager.java#L94)）。升级 target 34 后至少应重新设计：媒体读取改按 `READ_MEDIA_IMAGES/VIDEO/AUDIO`（或系统照片选择器），精确/粗略定位和后台定位分阶段请求，通知权限 `POST_NOTIFICATIONS` 单独处理；电话、短信、传感器等只在真实业务需要时声明和请求。不能以“同一权限组”推断旧版本行为仍然成立。

9. **已废弃 API/属性虽未必立即阻断，但应清理。** `SuggestDoalogView` 使用已废弃的 `View.setBackgroundDrawable()` 两次（[SuggestDoalogView.java:109、116](permissionlibrary/src/main/java/com/zzh/permissionlibrary/suggestdialog/view/SuggestDoalogView.java#L109)），应改为 `setBackground()`。布局中的 `fill_parent`（[dialog_request_permission.xml:4、11、19、38](permissionlibrary/src/main/res/layout/dialog_request_permission.xml#L4)）应改为 `match_parent`；`layout_marginLeft/Right` 应补充或替换为 `layout_marginStart/End`，以保持 RTL 行为。`PermissionAdapter.getView()` 每次以 `null` parent inflate（[PermissionAdapter.java:43](permissionlibrary/src/main/java/com/zzh/permissionlibrary/suggestdialog/view/PermissionAdapter.java#L43)）不属于废弃 API，但应改为复用 `convertView`、传入 parent 与 `false`，避免尺寸参数丢失和滚动分配。

10. **发布与验证基础薄弱。** library Manifest 声明了空 `<application>` 且带 app 级 `allowBackup`/`label`（[permissionlibrary/src/main/AndroidManifest.xml:5-8](permissionlibrary/src/main/AndroidManifest.xml#L5)），应移除无必要的 application 配置，避免合并时意外影响宿主。两模块均没有 `compileOptions`/JDK 一致性声明；AGP 8 运行构建需要 JDK 17。无测试、无 CI，且 release 未启用压缩（[permissionlibrary/build.gradle:17-20](permissionlibrary/build.gradle#L17)），不能证明 AndPermission 迁移、R8 和 Android 版本行为正确。

## 建议的现代化改造步骤

以下按依赖关系排序；示例版本是一个面向 **AGP 8.6 + Gradle 8.7 + JDK 17 + compileSdk/targetSdk 34** 的保守组合，不表示“永远最新”。AGP 与 Gradle 必须成对选择：AGP 8.6 的最低 Gradle 为 8.7。

1. **先建立可复现的构建基线。** 提交 Gradle Wrapper（例如 8.7）并从 `.gitignore` 取消忽略 `gradlew`、`gradlew.bat`、`gradle/wrapper/`；将 JDK 17 作为本地与 CI 的构建 JDK。把根脚本迁移到 `plugins {}`（`com.android.application`、`com.android.library` 版本同为 `8.6.x`）或至少使用现代 `buildscript`，在 `settings.gradle` 的 `pluginManagement`/`dependencyResolutionManagement` 中声明 `google()`、`mavenCentral()`，移除 `jcenter()`。用 `tasks.register("clean", Delete)` 替代旧 `task clean(type: Delete)` 亦可一并完成。

2. **升级两个 Android 模块 DSL。** 每个模块设置 `namespace`；使用 `compileSdk 34`，app 使用 `targetSdk 34`，删除 `buildToolsVersion "26.0.1"` 让 AGP 选择匹配版本。将 `compile` 换为 `implementation`，将 fileTree 明确保留为 `implementation fileTree(...)`（若 `libs/` 为空则删除）。设置 Java 17 的 `compileOptions`，同时按需决定代码字节码目标；运行 Gradle 的 JDK 17 与 Android 代码语言级别是两个不同维度。为 app 的 launcher activity 加 `android:exported="true"`，把 Manifest 的 `package` 移入 DSL。

3. **一次性完成 AndroidX 迁移并固定版本。** 在 `gradle.properties` 加 `android.useAndroidX=true`；若迁移初期还有无法替换的第三方旧工件，再临时加 `android.enableJetifier=true`，最终应尝试移除。把 appcompat 改为固定的 AndroidX 版本（例如仍要维持 minSdk 19 时先评估 `androidx.appcompat:appcompat:1.6.1`），ConstraintLayout 改为 `androidx.constraintlayout:constraintlayout:2.1.4` 或经验证的更新固定版本；把 Java import 改为 `androidx.appcompat.app.AppCompatActivity`、`androidx.annotation.NonNull`，把布局类改为 `androidx.constraintlayout.widget.ConstraintLayout`。若日后补测试，runner 改为 `androidx.test.runner.AndroidJUnitRunner` 并显式声明 AndroidX Test 依赖。

4. **替换/适配权限引擎，而非机械升版。** 优先在独立分支将 AndPermission 固定到 `2.0.3`，以其 AndroidX API 重写 `PermissionManager`、`RequestRationaleListener`、`RequestListener`、`SettingDialog`；重点核对 Activity/Fragment 生命周期、rationale 的继续/取消、设置页回跳及回调的兼容性。也可评估直接采用 AndroidX `ActivityResultContracts.RequestMultiplePermissions`，这会减少对停滞第三方封装的耦合，但属于公开 API 重新设计，应先决定是否保持当前 `OnPermissionListener` 的兼容包装层。

5. **按 Android 版本重建权限清单和交互。** 不再让 `PermissionType` 隐含“权限组”；将存储、媒体、位置、通知、后台位置等拆为明确能力与 Android API 条件分支。只在真正使用时请求，增加“拒绝一次”“不再询问”“设置页返回”“部分照片访问”“仅粗略位置”测试。演示 app 当前未声明任何 `<uses-permission>`，应根据最终演示流程补全；库本身不应替宿主擅自声明不必要的敏感权限。

6. **清理 UI、发布与验证。** 替换废弃 API/属性，修正 Adapter 复用；删除 library 中空 application 属性；为库的公开回调、权限映射和 Dialog 流程添加单元/仪器测试。最后才启用 `minifyEnabled true` 做 release/R8 验证，并在 API 19（若继续支持）、23、29、33、34 设备或模拟器上执行最小回归。依赖解析、Debug/Release assemble、lint、测试均应放到实施阶段执行；本次审计没有执行它们。

## 预估工作量

| 工作包 | 预估 | 主要不确定性 |
| --- | ---: | --- |
| Wrapper、仓库、AGP/Gradle/JDK、namespace、SDK 与 Manifest | 0.5–1 人日 | 旧工件在 Maven Central 的实际可解析性 |
| AndroidX 坐标/import/layout 迁移与编译修复 | 0.5–1 人日 | minSdk 19 与所选 appcompat 版本的兼容策略 |
| AndPermission 2.x 适配或迁到 Activity Result API | 1–3 人日 | 是否必须保持 `OnPermissionListener`/设置对话框的二进制与行为兼容 |
| Android 13/14 权限语义、Manifest、回归测试与 R8 | 2–4 人日 | 宿主真实业务到底需要哪些敏感权限及产品文案 |
| **合计** | **4–9 人日** | 不含发布到 Maven、CI 重建和真实业务/商店合规评审 |

## 参考依据

- Android 官方：AGP 8.0 最低 Gradle 8.0、JDK 17，且 module build script 必须设置 `namespace`：[AGP 8.0 release notes](https://developer.android.com/build/releases/agp-8-0-0-release-notes)。
- Android 官方 AGP/Gradle 兼容表：AGP 8.6 最低 Gradle 8.7，AGP 2.3.0+ 为 Gradle 3.3+：[About Android Gradle plugin](https://developer.android.com/build/releases/about-agp)。
- AndPermission 官方 README：2.x 仅支持 AndroidX，示例版本为 `2.0.3`，新请求链含 `.runtime()`：[yanzhenjie/AndPermission](https://github.com/yanzhenjie/AndPermission)。

## 2026-12-25 改造实施记录

已完成以下源码与构建脚本改造：

- 根项目改为 plugins DSL，使用 AGP `8.6.1`；`settings.gradle` 统一声明 `google()`、`mavenCentral()` 与插件门户，并禁止子项目自行声明仓库。两个模块改为 plugins DSL，设置 namespace 与 `compileSdk 34`；app 同时设置 `targetSdk 34`，两模块继续使用 `minSdk 19`，移除了固定 Build Tools 版本和旧 `compile` 配置。
- 设置 Java 17 编译选项，启用 AndroidX/Jetifier；Support 时代的 appcompat、ConstraintLayout、annotation 与 instrumentation runner 均迁为 AndroidX。布局和 `MainActivity` 的类引用同步迁移。
- AndPermission 依赖改为 `2.0.3`。`PermissionManager` 保持现有公开请求方法和 requestCode 回调语义，内部改为 2.x 的 `.runtime()`、`.onGranted()`、`.onDenied()` 请求链；旧的 rationale/dialog 辅助 API 已不存在，rationale 适配器默认继续请求，设置页入口保持原方法签名并改为系统应用详情页。权限检查改用 AndroidX `ContextCompat`，避免依赖 AndPermission 已变更的检查方法。
- 两份 Manifest 均移除了 `package`；启动 Activity 添加 `android:exported="true"`；library 的空 application 配置也已删除。`.gitignore` 不再忽略 Gradle Wrapper，新增 GitHub Actions 工作流，使用 JDK 17、Android SDK 和 Gradle 8.7 执行 `assembleDebug`。

未验证项与风险：

- 本机没有 JDK/Android SDK，按约束未下载依赖、未执行 Gradle Sync 或编译。仅完成静态检查。
- AndPermission `2.0.3` 的公开资料通常标注其工件位于已关闭的 JCenter，而本次按要求只保留 Google/Maven Central。因此 CI 的依赖解析可能失败；如失败，需要获得发布到 Central 的内部镜像/仓库，或经确认后调整为 Central 可用的版本（例如 2.0.2）或替换实现。不可通过恢复 JCenter 静默解决。
- targetSdk 34 下存储、媒体、通知与位置权限行为和旧权限组不同；实际设备上应覆盖首次拒绝、永久拒绝、设置页返回、Android 13/14 媒体与通知权限场景。AndPermission 2.0.3 本身也较旧，建议后续评估 AndroidX Activity Result API。

## 2026-12-26 移除 AndPermission 记录

- 已从 `permissionlibrary` 删除 `com.yanzhenjie:permission:2.0.3`，并移除全部 AndPermission 类型与调用。`PermissionInfo` 现在使用 Android 框架的 `Manifest.permission` 常量定义原有权限组；这仅保持旧 API 的映射形状，不改变 Android 13/14 对存储、媒体、位置等权限的实际平台语义。
- `PermissionManager` 保持既有的公开创建、请求与 `OnPermissionListener` 入口，改用 `ContextCompat.checkSelfPermission`、`ActivityCompat.shouldShowRequestPermissionRationale` 和 `ActivityCompat.requestPermissions`。请求需要传入 `Activity`（或以 `Activity` 创建 manager）；非 Activity context 会抛出 `IllegalArgumentException`，因为原生运行时权限 API 没有可安全附着的 UI 容器。
- 宿主必须将 Activity 的结果转发给 `PermissionManager`，例如：

  ```java
  @Override
  public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
      super.onRequestPermissionsResult(requestCode, permissions, grantResults);
      PermissionManager.onRequestPermissionsResult(this, requestCode, permissions, grantResults);
  }
  ```

  `app` 的 `MainActivity` 已包含该示例。新的静态分发方法返回 `boolean`，以便宿主识别结果是否属于本库。部分授权时会分别以 `onSucceed` 提供已授权列表、以 `onFailed` 提供被拒绝列表；全部已授权的请求会同步成功回调。
- 设置页跳转继续使用原生 `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`。`RequestRationaleListener` 变为不依赖第三方的 rationale 查询工具；库不会自行展示说明 UI，宿主可在再次请求前自行调用它来决定是否展示说明。

未验证项与风险：

- 本机仍无 JDK/Android SDK，按约束没有执行 Gradle Sync、编译或测试；仅完成静态检查。
- 原生 `requestPermissions` 的结果必须由宿主 Activity 转发；遗漏转发将导致请求已显示但 `OnPermissionListener` 不会收到异步结果。每个 Activity 同一时间应避免复用相同 requestCode 发起并发请求。
