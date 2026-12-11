# 电台（radio-station）

Minecraft **1.20.1 Forge** 电台模组：可放置的**收音机方块** + **手持收音机**，支持内置电台、本地 MP3、m3u 歌单、网络电台流。

| 项目 | 内容 |
|---|---|
| 模组 ID | `radiostation` |
| 版本 | `1.0.0` |
| 游戏版本 | Minecraft `1.20.1` |
| 加载器 | Forge `47.4.29` |
| 许可证 | GPL-3.0 |
| 作者 | kebeimc |

## 功能

- **收音机方块**：创造标签页「电台」取出，放下后右键打开面板；播放时红石比较器输出 15。
- **手持收音机**：右键直接开面板，播放跟随玩家，切走/丢弃自动停止。
- **3 个内置电台**（复用原版唱片音效，循环播放）：新闻电台 / 音乐电台 / 深夜电台。
- **本地曲库**：递归扫描 `config/radio/mp3/`，子文件夹名自动成为分组。
- **歌单**：`config/radio/*.m3u`、`*.m3u8`，一行一个路径或 `http://` 直链。
- **网络电台**：`config/radio/stations.txt`，`名称=http://xxx/stream.mp3` 一行一个。
- **控制**：暂停/继续、音量 0–100%（存 `config/radio/volume.txt`）、停止。
- **距离行为**：4 格内满音量，4→24 格线性衰减，超过 24 格自动暂停，走回 16 格内自动继续，超过 48 格停止。
- **自动停止**：方块被拆、收起手持物品、离开世界/换维度、播放到结尾。

## 配置目录

游戏目录（版本隔离时在 `versions/<实例名>/config/` 下）：

```
config/radio/
├── mp3/             # 本地音乐，可建子文件夹分组，只认 .mp3
├── stations.txt     # 网络电台：名称=http://xxx/stream.mp3
├── volume.txt       # 音量（0~1，自动生成）
└── *.m3u            # 歌单，一个文件一个分组
```

> MP3 必须是**真正的 MPEG 音频**。把 MV、M4A、FLAC 改后缀成 `.mp3` 会解码失败（日志会报 `Bitstream errorcode 102`），需要先转码。
> 网络流只支持 MP3 编码的直链/直播流，不支持 HLS(m3u8 直播)。

## 编译

需要 **JDK 17**（运行 Gradle）和 **JDK 25**（ForgeGradle 7 的 mavenizer 需要），内存建议 ≥ 8 GB。

```bash
# 1. 下载 MP3 解码库，放到工程根的 libs/ 目录（构建时会一并打进 mod jar，玩家不用另装）
curl -L -o libs/jlayer-1.0.1.jar \
  https://repo1.maven.org/maven2/javazoom/jlayer/1.0.1/jlayer-1.0.1.jar

# 2. 编译（仓库未收录二进制 wrapper jar，用系统 Gradle 9.x，或自行执行 gradle wrapper 生成）
gradle build           # Windows / macOS / Linux 通用
```

产物：`build/libs/radio-station-1.0.0.jar`（装这个）。`-unobfuscated` 结尾的只是给开发者当库用，别装进游戏。

**国内网络提示**：`gradle/wrapper/gradle-wrapper.properties` 已指向华为云 Gradle 镜像；`gradle.properties` 里写了本机 JDK 路径和关闭 toolchain 自动下载，换机器要改成本机路径。

也可以直接用 GitHub Actions：`.github/workflows/build.yml` 已配好，推上来跑完在 Artifacts 里下 `radio-station-jar`。

## 源码结构

```
src/main/java/top/kebeimc/radiostation/
├── RadioStationMod.java                 # @Mod 主类
├── RadioHost.java                        # 播放载体接口（方块 / 手持）
├── registry/                             # 方块、物品、方块实体、创造标签页
├── block/RadioBlock.java                 # 实现 EntityBlock，右键开界面
├── block/entity/RadioBlockEntity.java    # 方块实体（NBT 存档）
├── item/PortableRadioItem.java           # 手持收音机
└── client/
    ├── RadioScreen.java                  # 面板：电台 / 曲库 / 音量 / 暂停 / 停止
    ├── RadioAudioManager.java            # MP3 解码、音量、距离、自动停止
    ├── RadioStationSound.java            # 内置电台的循环声音实例
    ├── RadioClientEvents.java            # 客户端每 tick 维护
    ├── MusicEntry.java                   # 曲目条目模型
    └── HandheldRadioHost.java            # 手持载体
```

## 许可证

GNU General Public License v3.0，见 [LICENSE](LICENSE)。

Copyright (c) 2026 kebeimc。分发、修改须遵循 GPL-3.0：衍生作品也必须以 GPL-3.0 开源并提供源码。
