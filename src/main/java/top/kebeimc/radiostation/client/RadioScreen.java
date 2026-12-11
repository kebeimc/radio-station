package top.kebeimc.radiostation.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import top.kebeimc.radiostation.RadioHost;

import java.util.ArrayList;
import java.util.List;

/** 收音机交互界面：左侧电台与曲库，右侧一列放音量、暂停、停止。 */
public class RadioScreen extends Screen {

    private record Station(String key, Component label, SoundEvent event) {
    }

    /** 列表行：header 非空表示分组标题，否则是可播放条目。 */
    private record Row(String header, MusicEntry entry) {
    }

    private static final List<Station> STATIONS = List.of(
            new Station("news", Component.translatable("radio.station.news"), SoundEvents.MUSIC_DISC_CHIRP),
            new Station("music", Component.translatable("radio.station.music"), SoundEvents.MUSIC_DISC_CAT),
            new Station("night", Component.translatable("radio.station.night"), SoundEvents.MUSIC_DISC_BLOCKS));

    private static final int ROW_H = 20;
    private static final int HEADER_H = 13;
    private static final int GAP = 3;
    private static final int MINUS_H = 18;

    private final RadioHost host;
    private List<Row> rows = List.of();
    private int totalRows;
    private double scroll;

    private int panelX, panelW, panelY, panelH;
    private int leftX, leftW, sideX, sideW;
    private int stationTop, mp3LabelY, mp3Top, mp3Bottom;
    private int volLabelY, minusX, minusY, minusW, plusX, plusY, plusW, pauseY, stopY;

    public RadioScreen(RadioHost host) {
        super(Component.translatable("radio.screen.title"));
        this.host = host;
    }

    @Override
    protected void init() {
        this.rows = buildRows();
        this.totalRows = rows.size();
        this.scroll = 0;

        this.panelW = Math.min(380, this.width - 24);
        this.panelX = (this.width - panelW) / 2;
        this.panelY = Math.max(6, this.height / 2 - 160);
        this.panelH = Math.min(this.height - panelY - 6, 340);

        this.sideW = Math.max(56, Math.min(88, panelW / 4));
        this.leftX = panelX + 8;
        this.leftW = panelW - sideW - 24;
        this.sideX = panelX + panelW - sideW - 8;

        this.stationTop = panelY + 50;
        this.mp3LabelY = stationTop + STATIONS.size() * (ROW_H + GAP) + 5;
        this.mp3Top = mp3LabelY + 12;
        this.mp3Bottom = panelY + panelH - 8;

        this.volLabelY = panelY + 34;
        this.minusW = sideW / 2 - 2;
        this.minusX = sideX;
        this.minusY = volLabelY + 12;
        this.plusW = sideW - minusW - 4;
        this.plusX = minusX + minusW + 4;
        this.plusY = minusY;
        this.stopY = panelY + panelH - ROW_H - 8;
        this.pauseY = stopY - ROW_H - 6;
    }

    private List<Row> buildRows() {
        List<Row> result = new ArrayList<>();
        String lastGroup = null;
        for (MusicEntry entry : RadioAudioManager.scanEntries()) {
            if (!entry.group().equals(lastGroup)) {
                result.add(new Row(entry.group(), null));
                lastGroup = entry.group();
            }
            result.add(new Row(null, entry));
        }
        return result;
    }

    private int contentHeight() {
        int h = 0;
        for (Row row : rows) {
            h += (row.header() != null ? HEADER_H : ROW_H) + GAP;
        }
        return Math.max(0, h - GAP);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE8101016);
        g.fill(panelX, panelY, panelX + panelW, panelY + 2, 0xFF7A7A88);
        g.fill(panelX, panelY + panelH - 2, panelX + panelW, panelY + panelH, 0xFF7A7A88);
        // 左右分栏线
        int divX = sideX - 7;
        g.fill(divX, panelY + 10, divX + 1, panelY + panelH - 10, 0x30FFFFFF);

        g.drawCenteredString(this.font, this.title, panelX + panelW / 2, panelY + 7, 0xFFFFFF);

        String now = RadioAudioManager.nowPlaying();
        if (now != null) {
            String state = RadioAudioManager.isPaused() ? "（已暂停）" : "";
            g.drawString(this.font, "♪ " + now + state, leftX, panelY + 20,
                    RadioAudioManager.isPaused() ? 0xAAAA55 : 0x66FF66, false);
        }

        int y = stationTop;
        for (Station station : STATIONS) {
            boolean hover = inRect(mouseX, mouseY, leftX, y, leftW, ROW_H);
            drawBox(g, leftX, y, leftW, ROW_H, hover, 0xFF7C6BD6);
            g.drawCenteredString(this.font, station.label(), leftX + leftW / 2, y + 6, 0xFFFFFF);
            y += ROW_H + GAP;
        }

        String hint = contentHeight() > (mp3Bottom - mp3Top) ? "（滚轮翻页）" : "";
        g.drawString(this.font, "曲库 " + totalRows + " 项" + hint, leftX, mp3LabelY, 0xAAAAAA, false);

        if (rows.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("radio.mp3.empty"),
                    leftX + leftW / 2, mp3Top + 4, 0x888888);
        } else {
            renderList(g, mouseX, mouseY);
            drawScrollbar(g);
        }

        // —— 右列：耳机状态 + 音量 −/+ ——
        boolean phones = RadioAudioManager.headphonesConnected();
        g.drawCenteredString(this.font, phones ? "耳机 已连" : "耳机 未连",
                sideX + sideW / 2, panelY + 22, phones ? 0x66FF66 : 0x888888);

        int volPct = Math.round(RadioAudioManager.masterVolume() * 100);
        g.drawCenteredString(this.font, "音量 " + volPct + "%", sideX + sideW / 2, volLabelY, 0xCCCCCC);

        boolean hoverMinus = inRect(mouseX, mouseY, minusX, minusY, minusW, MINUS_H);
        drawBox(g, minusX, minusY, minusW, MINUS_H, hoverMinus, 0xFF3A7AB0);
        g.drawCenteredString(this.font, "−", minusX + minusW / 2, minusY + 5, 0xFFFFFF);

        boolean hoverPlus = inRect(mouseX, mouseY, plusX, plusY, plusW, MINUS_H);
        drawBox(g, plusX, plusY, plusW, MINUS_H, hoverPlus, 0xFF3A7AB0);
        g.drawCenteredString(this.font, "+", plusX + plusW / 2, plusY + 5, 0xFFFFFF);

        // —— 右列：暂停 / 继续 ——
        boolean hoverPause = inRect(mouseX, mouseY, sideX, pauseY, sideW, ROW_H);
        drawBox(g, sideX, pauseY, sideW, ROW_H, hoverPause, 0xFFB08A3A);
        g.drawCenteredString(this.font, RadioAudioManager.isPaused() ? "继续" : "暂停",
                sideX + sideW / 2, pauseY + 6, RadioAudioManager.isPlaying() ? 0xFFFFFF : 0x777777);

        // —— 右列：停止 ——
        boolean hoverStop = inRect(mouseX, mouseY, sideX, stopY, sideW, ROW_H);
        drawBox(g, sideX, stopY, sideW, ROW_H, hoverStop, 0xFFB04040);
        g.drawCenteredString(this.font, Component.translatable("radio.button.stop"),
                sideX + sideW / 2, stopY + 6, 0xFFFFFF);
    }

    private void renderList(GuiGraphics g, int mouseX, int mouseY) {
        String key = RadioAudioManager.nowPlayingKey();
        g.enableScissor(leftX, mp3Top, leftX + leftW, mp3Bottom);
        int y = mp3Top - (int) scroll;
        for (Row row : rows) {
            if (row.header() != null) {
                if (y + HEADER_H > mp3Top && y < mp3Bottom) {
                    g.drawString(this.font, "▸ " + row.header(), leftX + 2, y + 2, 0xFF8888AA, false);
                }
                y += HEADER_H + GAP;
            } else {
                if (y + ROW_H > mp3Top && y < mp3Bottom) {
                    MusicEntry entry = row.entry();
                    boolean playing = entry.key().equals(key);
                    boolean hover = mouseY >= mp3Top && mouseY <= mp3Bottom
                            && inRect(mouseX, mouseY, leftX, y, leftW, ROW_H);
                    drawBox(g, leftX, y, leftW, ROW_H, hover, playing ? 0xFF4CAF50 : 0xFF3F6B3F);
                    String label = (entry.isUrl() ? "◉ " : "") + entry.title();
                    g.drawString(this.font, (playing ? "▶ " : "") + label, leftX + 8, y + 6,
                            playing ? 0x66FF66 : 0xFFFFFF, false);
                }
                y += ROW_H + GAP;
            }
        }
        g.disableScissor();
    }

    private void drawScrollbar(GuiGraphics g) {
        int content = contentHeight();
        int view = mp3Bottom - mp3Top;
        if (content <= view) {
            return;
        }
        int barX = leftX + leftW + 4;
        int barH = Math.max(12, view * view / content);
        int barY = mp3Top + (int) ((view - barH) * (scroll / (content - view)));
        g.fill(barX, mp3Top, barX + 3, mp3Bottom, 0x40FFFFFF);
        g.fill(barX, barY, barX + 3, barY + barH, 0xFFAAAAAA);
    }

    private void drawBox(GuiGraphics g, int x, int y, int w, int h, boolean hover, int accent) {
        g.fill(x, y, x + w, y + h, hover ? 0xE85A5A68 : 0xE82A2A33);
        g.fill(x, y, x + Math.min(3, w), y + h, accent);
        if (hover) {
            g.renderOutline(x, y, w, h, 0xFFCFCFDF);
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private MusicEntry entryAt(double mx, double my) {
        if (my < mp3Top || my > mp3Bottom || mx < leftX || mx > leftX + leftW) {
            return null;
        }
        int y = mp3Top - (int) scroll;
        for (Row row : rows) {
            if (row.header() != null) {
                y += HEADER_H + GAP;
            } else {
                if (inRect(mx, my, leftX, y, leftW, ROW_H)) {
                    return row.entry();
                }
                y += ROW_H + GAP;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            int y = stationTop;
            for (Station station : STATIONS) {
                if (inRect(mx, my, leftX, y, leftW, ROW_H)) {
                    RadioAudioManager.playStation(station.event(), Minecraft.getInstance().level,
                            host.anchorPos(), station.label().getString());
                    host.setStation(station.key());
                    return true;
                }
                y += ROW_H + GAP;
            }

            MusicEntry entry = entryAt(mx, my);
            if (entry != null) {
                RadioAudioManager.play(entry, Minecraft.getInstance().level, host.anchorPos());
                host.setMp3(entry.title());
                return true;
            }

            if (inRect(mx, my, minusX, minusY, minusW, MINUS_H)) {
                RadioAudioManager.addVolume(-0.1F);
                return true;
            }

            if (inRect(mx, my, plusX, plusY, plusW, MINUS_H)) {
                RadioAudioManager.addVolume(0.1F);
                return true;
            }

            if (inRect(mx, my, sideX, pauseY, sideW, ROW_H)) {
                RadioAudioManager.togglePause();
                return true;
            }

            if (inRect(mx, my, sideX, stopY, sideW, ROW_H)) {
                RadioAudioManager.stopAll();
                host.stop();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int content = contentHeight();
        int view = mp3Bottom - mp3Top;
        if (content > view && mx >= leftX && mx <= leftX + leftW) {
            scroll = Mth.clamp(scroll - delta * 24, 0, content - view);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
