package top.kebeimc.radiostation.client;

import java.io.File;

/** 一条可播放条目：本地 MP3 文件或网络流地址。 */
public record MusicEntry(String group, String title, File file, String url) {

    public boolean isUrl() {
        return url != null;
    }

    public String key() {
        return isUrl() ? url : file.getAbsolutePath();
    }
}
