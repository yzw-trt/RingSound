# 响声 RingSound

响声是一款轻量的 Android 音乐播放器。界面使用暖白纸色背景、衬线标题和紧凑列表，支持本地音乐，以及用户自行导入的洛雪（LX Music）自定义音源。

## 功能

- 扫描手机中的本地音乐，按歌曲、专辑、歌手和文件夹浏览
- 后台播放、通知栏和锁屏控制、迷你播放器、进度拖动、随机播放、循环、播放队列
- 收藏、最近播放、搜索
- 在本地音乐、洛雪音源、本地文件夹和 WebDAV 之间切换。切换后，首页、曲库和搜索显示该音源的内容
- 通过在线链接或本地 `.js` 文件导入洛雪自定义音源，读取 `@name`、`@version` 等头部信息，可启用、停用、删除和选用
- 使用内置 QuickJS 运行音源脚本，按脚本声明的平台解析播放地址；脚本提供歌词或封面时一并使用

仓库不附带任何第三方音源脚本，需要你自己导入。

## 导入洛雪音源

1. 打开「音乐源」，点「添加音乐源」。
2. 选择「在线链接导入」，粘贴脚本地址，例如 `https://raw.githubusercontent.com/pdone/lx-music-source/main/flower/latest.js`，然后读取脚本。
3. 也可以选择「从本地文件导入」，挑选手机里的 `.js` 文件。
4. 确认名称和版本后，选择「仅导入」或「导入并使用」。

洛雪自定义音源脚本本身通常只负责解析播放地址、歌词和封面，不提供完整曲库。因此选用某个洛雪音源后，请到搜索页按该音源支持的平台查找歌曲。搜索到并播放过的曲目会留在该音源的曲库和首页里。

搜索结果和歌曲列表上的来源名称使用实际音源名，例如「野花」或「本地音乐」。

## 洛雪接口兼容范围

已实现：

- `globalThis.lx` 的 `EVENT_NAMES`、`request`、`on`、`send`、`version`、`env`、`currentScriptInfo`
- `utils.buffer`、`utils.crypto`（md5、randomBytes、aesEncrypt、rsaEncrypt）
- `utils.zlib.inflate` / `deflate`
- 脚本初始化事件 `inited`，以及 `musicUrl`；在脚本声明支持时调用 `lyric` 和 `pic`

限制：

- `env` 报告为 `mobile`
- 部分平台搜索接口会随对方服务变化而暂时不可用，失败的平台会被跳过
- 咪咕等平台的搜索结果取决于对方接口是否返回数据
- 不执行脚本里的远程更新弹窗交互，只记录更新提示
- 本地歌词目前读取洛雪脚本返回的歌词；本地 `.lrc` 旁挂文件尚未接入
- 播放设备切换尚未实现

请只导入你信任的脚本。脚本可以发起网络请求。

## 构建

需要 JDK 17 或更高版本，以及 Android SDK 36。

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

调试包位于 `app/build/outputs/apk/debug/`。未配置签名时，release 包使用 debug 签名，便于直接安装。

正式签名可通过环境变量提供：

- `RINGSOUND_STORE_FILE`
- `RINGSOUND_STORE_PASSWORD`
- `RINGSOUND_KEY_ALIAS`
- `RINGSOUND_KEY_PASSWORD`

## 权限

- Android 13 及以上：`READ_MEDIA_AUDIO`、`POST_NOTIFICATIONS`
- 更低版本：`READ_EXTERNAL_STORAGE`
- 网络、前台媒体播放服务

## 许可

Apache License 2.0
