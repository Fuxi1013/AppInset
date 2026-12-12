# 应用黑边 AppInset

> 按应用单独设置 上 / 下 / 左 / 右 黑边缩进的 LSPosed 模块
>
> 作者：**芙席**

很多手表、手机的屏幕四角是圆角，顶部角落的触摸会被系统裁掉——按钮看得见却点不到。
这个模块把指定应用的内容整体向内缩，四周画成黑边，让按钮离开死区；
每个应用、每个方向（上/下/左/右）都可以单独设置缩进的像素数。

## 截图

编辑页：

![编辑页](docs/edit.png)

云·原神启动器（四边各缩进 60px）：

![黑边效果](docs/bars.png)

## 功能

- 列出全部已安装应用，支持搜索
- 每个应用单独设置 **上 / 下 / 左 / 右** 缩进，单位 **像素(px)**
- 四个操作：
  - **保存**：写入配置，停留在当前编辑页
  - **启动**：保存后直接拉起目标应用，方便立刻看效果
  - **清除**：删除该应用的配置
  - **停止**：保存后强制停止目标应用，重新打开即生效
- 只对 LSPosed 作用域里勾选的应用生效，不改系统分辨率 / DPI

## 环境要求

- Android 8.1+（minSdk 27）
- LSPosed（Riru / Zygisk 版本均可）
- Root（Magisk）：用于把配置写到 `/data/local/tmp`，以及“停止”按钮强制停止应用

## 安装

1. 安装 `AppInset-1.0.apk`
2. 打开 LSPosed 管理器 → 模块 → **应用黑边** → 启用
3. **作用域**勾选需要调整的应用（例如 `云·原神`），只勾选需要的
4. 重启设备
5. 打开「应用黑边」→ 点某个应用 → 填上/下/左/右 → 保存 / 启动 / 停止

第一次保存、启动、停止时会弹 Magisk 的 root 授权，请点允许。

## 原理

- Hook `Activity.onResume`：读取当前包名的配置，给 `android.R.id.content` 设置 padding，
  并在 DecorView 最上层叠加一个只绘制四条黑边的 View。
- 配置由模块 App 写入 `/data/local/tmp/cfxtouch_insets.txt`，每行 `包名=左,上,右,下`，Hook 直接读该文件。
- 内缩后由系统重新布局，触摸坐标自动跟随，不会错位。

## 目录结构

```
AndroidManifest.xml
build.ps1                构建脚本（JDK + Android SDK build-tools）
make_icon.py             生成图标
assets/xposed_init       模块入口
res/drawable/            图标
src/com/fuxi/signed/     MainActivity / EditActivity / Hook / ConfigSync / ConfigProvider
docs/                    截图
```

## 构建

需要 JDK、Android SDK（build-tools、platform）以及 Xposed API jar（`libs/api-82.jar`，可自行下载）。
修改 `build.ps1` 里的 `$AJ`、`$API` 路径后运行：

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

产物为 `out/signed.apk`。

## 已知限制

- 需要 root：写配置、停止应用都依赖 `su`。
- 修改配置后需要重启目标应用才生效（用「启动 / 停止」按钮最方便）。
- 黑边画在应用窗口内部，系统分辨率与 DPI 不变。

## License

[MIT](LICENSE) © 2026 芙席
