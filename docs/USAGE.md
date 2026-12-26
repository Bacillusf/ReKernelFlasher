# 使用文档 - ReKernelFlasher

## 目录
- **1. 信息读取 & 展示（主页）**
- **2. 槽位 & 内核版本检查**
- **3. 刷入功能介绍**
- **4. 备份 & 恢复（包含重要提示）**
- **5. 百宝箱内工具介绍**
- **6. 应用设置**

---

### 1. 信息读取 & 展示（主页）

应用启动后会自动读取设备相关信息并展示在主页，如下图所示：

<a href="./pictures/1.png"><img src="./pictures/1.png" alt="图一 · 应用主页" width="300"></a>

主页会自动读取以下信息：

- `设备 ROOT 管理器`
- `安卓版本`
- `设备代号`
- `平台`（高通 / 联发科，与字库备份使用同一套节点探测）
- `系统构建版本`
- `当前槽位`
- `BootHAL`
- `SUSFS Version`
- `内核版本`

---

### 2. 槽位 & 内核版本检查

切换到「刷写」板块，如果你的手机支持 AB 分区，这里会显示两个槽位的信息。

信息板块会分别显示：

- 活跃状态
- `Vendor_DLKM`
- `boot.img` / `init_boot.img` 相关信息

<a href="./pictures/2.png"><img src="./pictures/2.png" alt="图二 · 槽位信息" width="300"></a>

> **提示**：点击「检查内核版本」按钮会重新刷新并解析当前内核版本信息。

<a href="./pictures/3.png"><img src="./pictures/3.png" alt="图三 · 检查内核版本" width="300"></a>

---

### 3. 刷入功能介绍

在「刷写」页面点击「刷入」按钮进入刷写页面：

<a href="./pictures/4.png"><img src="./pictures/4.png" alt="图四 · 刷写页面" width="300"></a>

#### 3.1 刷入 AK3

1. **本地刷写**：点击「刷写 AK3」按钮，选择你的 AnyKernel3 压缩包，此时会弹出二次确认弹窗，点击确认即可开始刷写。

   <a href="./pictures/5.png"><img src="./pictures/5.png" alt="图五 · 本地刷写 AK3" width="300"></a>

   <a href="./pictures/8.png"><img src="./pictures/8.png" alt="图八 · 二次确认弹窗" width="300"></a>

2. **使用云上 G(O)KI 刷写**：回到刷写页面，点击右上角云朵图标进入云 G(O)KI 仓库，选择你对应的包，点击右下角「下载」，下载完成后会询问是否自动刷写，点击确认即可完成刷写。

   <a href="./pictures/6.png"><img src="./pictures/6.png" alt="图六 · 云端刷写" width="300"></a>

3. **特别提示**：您可以完全信任云 G(O)KI 内下载的内容。但需要特别注意的是，我们强烈建议您在设置中打开「自动备份」开关，以免开机后遇到屏幕闪烁、显示异常等异常情况时，可以快速回滚您的快照备份。详细信息请参见本文档「4. 备份 & 恢复（包含重要提示）」中的「重要提示」部分。

4. **重要提示**：刷入 AK3 时请尽量使用「刷写 AK3」选项，只有出现问题时才考虑使用「刷入 AK3 压缩包（mkbootfs）」。此选项计划于 v3.0（30000）中开始废弃。

5. **刷入分区镜像**：点击进入之后可以看到我们为您提供的预设分区 `boot`、`dtbo`、`init_boot`、`recovery`、`system_dlkm`、`vbmeta`、`vendor_boot`。点击您想要刷入的分区，选择对应的 `*.img`、`*.bin` 文件，此时会弹出二次确认弹窗，点击确认后继续刷写。

   **展示所有分区**：标题下方的「展示所有分区」按钮会按平台自动检索分区节点（高通 `/dev/block/bootdevice/by-name`、联发科 `/dev/block/by-name`），把设备上实际存在的分区全部列成按钮，点一下即可走同样的刷写流程；再点「切换至预设分区列表」可切回上面的预设列表。
   槽位过滤规则：在 A 槽打开时隐藏带 `_b` 后缀的分区，在 B 槽打开时隐藏带 `_a` 后缀的分区；A-only 设备不做过滤，全部展示。

   <a href="./pictures/7.png"><img src="./pictures/7.png" alt="图七 · 刷写分区" width="300"></a>

---

### 4. 备份 & 恢复（包含重要提示）

#### 4.1 备份 & 恢复

点击「备份」按钮进入备份页面，我们为您提供了以下预设分区供自主选择：

`boot`、`dtbo`、`init_boot`、`recovery`、`system_dlkm`、`vbmeta`、`vendor_boot`、`vendor_dlkm`

勾选完想要备份的分区后，点击「备份选定分区」按钮即可开始备份。备份完成后，您可以回到主页，点击底栏中的「备份」选项查看备份。

> **注意**：恢复备份须到刷写页面点击「恢复」按钮，恢复对应槽位的备份。

<a href="./pictures/9.png"><img src="./pictures/9.png" alt="图九 · 备份 & 恢复" width="300"></a>

#### 4.2 重要提示

我们强烈建议开启「自动备份」作为保险，以免刷写之后出现问题，便于用备份恢复。AK3 支持一键回滚，可以在「操作记录」以及「备份」中触发。
<a href="./pictures/16.png"><img src="./pictures/16.png" alt="回滚" width="300"></a>

---

### 5. 百宝箱内工具介绍

在「设置」页点击「百宝箱」即可进入，其中包含以下实用工具：

<a href="./pictures/10.png"><img src="./pictures/10.png" alt="图十 · 百宝箱主页面" width="300"></a>

#### 5.1 解包（Payload-Dumper）

用于从 OTA 的 `payload.bin` 或整包 `OTA.zip` 中提取 `.img` 分区文件。

- **解包**：点击后选择 `payload.bin` 或 `.zip` 文件，应用会使用内置的 `payload-dumper-go` 工具解析分区列表；勾选分区后点击「解包」，页面显示当前分区进度（%）与总进度（已完成/总数），每个分区完成后在日志区输出 `<分区名> extarct ...OK`，失败时输出 `Extarct Failed:` 并打印错误日志。
- **保存日志 / 打开目录**：可将日志保存到 `/sdcard/Downloads/rkf-log/<月>/<日>-extarct.log`；完成后可点击「打开目录」定位到解包输出目录，或点击「返回」回到主界面。
- **解包记录**：查看已解包的 `.img` 文件（默认目录 `/sdcard/ReKernelFlasher/img/`），长按记录可使用系统文件管理器打开对应文件。

<a href="./pictures/11.png"><img src="./pictures/11.png" alt="图十一 · 解包" width="300"></a>

#### 5.2 字库备份（全量备份）

用于备份除 `userdata`、`sdc` 以外的所有分区，备份记录会显示在「备份」页面。

- 进入后会自动检测平台、分区总数、跳过分区以及预计占用空间。
- 默认备份目录：`/sdcard/ReKernelFlasher/backups/型号字库备份`，支持自定义目录与「重置目录」。
- 扫描完成后，「开始字库备份」右侧的 **信息按钮（ⓘ）** 可打开分区列表，逐个勾选 / 取消勾选要备份的分区，同一个按钮在「全选 / 全不选」之间切换（全选后点一下即全不选）；顶部会实时显示已选分区数与预计占用。
- 点击「开始字库备份」并确认后进入日志页：顶部是**工作信息**（待备份的分区总数 + 备份目录），备份完成后原地变为**备份结果**（成功 / 跳过 / 失败）。
- 信息栏下方两条进度条：**总进度**（已备份分区数 / 待备份分区数）和**当前分区进度**（按已写入字节 / 分区大小计算）。
- 进度条下方是日志区：每完成一个分区会打印 `Backup 'init_boot' ==>[OK]`（失败为 `==>[FAIL]`）。
- 备份完成后会在备份目录生成 `BPINFO.xml`（Backup Partition Information），用标准 XML 记录每个分区的分区名、源备份节点路径、img 文件名、大小（字节）与 SHA-256 哈希：
  ```xml
  <?xml version="1.0" encoding="UTF-8"?>
  <BackupPartitionInformation version="1" device="PJZ110" platform="高通"
      source="/dev/block/bootdevice/by-name" backup="/sdcard/ReKernelFlasher/backups/PJZ110字库备份"
      createdAt="2026-11-27T22:41:07" hashAlgorithm="SHA-256" partitionCount="3" totalSize="134217728">
    <Partition name="boot" source="/dev/block/bootdevice/by-name/boot" file="boot.img" size="100663296" hash="9f2c1e0b…"/>
  </BackupPartitionInformation>
  ```
- 备份成功后，页面底部会悬浮出现「返回备份设置」按钮（不占布局、不打断滚动），点击后回到设置页并重新扫描。

<a href="./pictures/12.png"><img src="./pictures/12.png" alt="图十二 · 字库备份" width="300"></a>

#### 5.3 修复 RKP（实验性）

用于修复骁龙（高通）设备因解锁 BL 导致的 TEE 假死、RKP 不可用问题。

- **仅适用于高通（Qualcomm）平台，联发科（MediaTek）勿用！**
- 提供两种修复方案：
  - 「Qcom 8 Elite Gen5（Beta）」——新一代骁龙 8 至尊版平台。
  - 「处理器 ≤ 8 Elite」——骁龙 8 Elite 及以下平台。
- 执行前会自动备份 `persist` 分区（保存到 `/sdcard/ReKernelFlasher/persist_backup/`），并输出完整日志（保存到 `/sdcard/ReKernelFlasher/persist_backup/rkp_fix_*.log`）。

> **警告**：本功能是实验性的，仅供尝鲜，可能引发设备问题。如因此功能出现问题，请勿提交相关 issue。

<a href="./pictures/13.png"><img src="./pictures/13.png" alt="图十三 · 修复 RKP" width="300"></a>
<a href="./pictures/17.png"><img src="./pictures/17.png" alt="修复rkp" width="300"></a>

#### 5.4 开启高通 Diag 端口

用于开启高通设备的 Diag 调试端口，供 QPST / QXDM 等工具连接设备。

- 内部通过 `setprop sys.usb.config diag,adb` 开启端口。
- **仅供骁龙设备使用，天玑设备禁止使用！**
- 开启端口前请确保手机已经连接电脑。

<a href="./pictures/14.png"><img src="./pictures/14.png" alt="图十四 · 开启高通 Diag 端口" width="300"></a>

#### 5.5 开启无线调试端口

用于在指定端口开启 `adbd` 服务（adb over TCP），方便在电脑上通过 `adb connect` 无线连接调试。

- 输入端口号（范围为 `1024 – 65535`），端口合法时右侧「纸飞机」发送按钮才会由灰变亮。
- 端口不合法时，下方会显示红色提示：`端口不合法，请输入1024-65535之间的数字`。
- 点击发送后会先检查通知权限，未授权则拉起系统授权框；授权通过后执行 `setprop service.adb.tcp.port {端口} && stop adbd && start adbd`。
- 若端口已经处于开启状态，应用会自动识别并跳过开端口，直接显示已开启状态。
- 开启成功后：通知栏会显示常驻通知（内含「停止」按钮），页面中的输入框与发送按钮会变灰不可点，并显示「adbd服务已在{端口}上开启」。
- 点击页面或通知栏中的「停止」按钮，会执行 `setprop service.adb.tcp.port 0 && stop adbd && start adbd` 关闭端口，并恢复原界面。

<a href="./pictures/15.png"><img src="./pictures/15.png" alt="图十五 · 开启无线调试端口" width="300"></a>

---

### 6. 应用设置

设置页主要包含：检查更新、自动备份设置、语言设置、日志设置、高级设置以及百宝箱。下面介绍其中几项。

#### 6.1 保存日志（日志设置）

在设置页点击「日志设置」进入，可以将以下日志保存到 `/sdcard/Download/`：

- **保存 ramoops**：保存内核 panic / oops 崩溃日志（仅当设备存在 ramoops 时显示）。
- **保存 dmesg**：保存内核环形缓冲区日志。
- **保存 logcat**：保存 Android 系统日志。

#### 6.2 高级设置

- **界面缩放（DPI）**：拖动滑条调整界面缩放比例（范围 `50% – 150%`），点击「应用」后生效，仅对当前会话生效。


#### 6.3 语言设置

支持切换应用显示语言，可选：

- 简体中文
- 繁體中文（香港）
- 繁體中文（台灣）
- English
