package org.creepebucket.arcanui.client.screen.implementations;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.server.LanServerDetection;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.Util;
import org.creepebucket.arcanui.ModColors;
import org.creepebucket.arcanui.client.screen.lib.ArcanScreen;
import org.creepebucket.arcanui.client.screen.lib.ArcanUiRuntime;
import org.creepebucket.creepebucketlib.lib.api.Animation;
import org.creepebucket.creepebucketlib.lib.api.Coordinate;
import org.creepebucket.creepebucketlib.lib.api.Widget;
import org.creepebucket.creepebucketlib.lib.api.widgets.Clickable;
import org.creepebucket.creepebucketlib.lib.api.widgets.Lifecycle;
import org.creepebucket.creepebucketlib.lib.api.widgets.Renderable;
import org.creepebucket.creepebucketlib.lib.widgets.*;

import static org.creepebucket.creepebucketlib.lib.api.Coordinate.*;

public class ArcanMultiplayerScreen extends JoinMultiplayerScreen implements ArcanScreen {
    public final ArcanUiRuntime ui = new ArcanUiRuntime();
    public Widget serverListContent, serverListDiv;
    public ServerDetailWidget serverDetail;
    public InputBoxWidget searchBox;
    public ScrollRegionWidget serverScroll;
    public ScrollbarWidget serverBar;
    public List<ServerItemWidget> serverItems = new ArrayList<>();
    public ServerData editingServer;
    public LanServerDetection.LanServerList lanServerList;
    public LanServerDetection.LanServerDetector lanServerDetector;
    public List<ServerData> lanServers = new ArrayList<>();

    public ArcanMultiplayerScreen(JoinMultiplayerScreen parent) {
        super(parent.lastScreen);
    }

    @Override
    public ArcanUiRuntime ui() {
        return this.ui;
    }

    @Override
    public void buildUi(ArcanUiRuntime ui) {
        this.setFocused(null);
        Minecraft minecraft = Minecraft.getInstance();

        serverItems.clear();
        serverDetail = null;
        serverListDiv = ui.addWidget(new Widget.BlankWidget(CENTER, fromBottomLeft(150, -60)).centerAlign().centerAlignY());
        // 服务器选择菜单
        serverListDiv.addChild(new RectangleWidget(fromTopLeft(0, 20), fromBottomRight(0, -40)).mainColor(0x7f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0));

        searchBox = new InputBoxWidget(fromTopLeft(0, 0), fromTopRight(-20, 18), "", 64);
        serverListDiv.addChild(searchBox.mainColor(0).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        searchBox.box.setHint(Component.translatable("gui.selectWorld.search").withStyle(EditBox.SEARCH_HINT_STYLE));

        serverListDiv.addChild(new TextButtonWidget(fromTopRight(0, 0), fromTopLeft(18, 18), Component.literal("⟲"),
                playQuitAnimationAndDo(() -> minecraft.setScreen(new ArcanMultiplayerScreen(this)))).rightAlign()
                .mainColor(ModColors.MAIN_COLOR_M.withAlpha(0x7f)).bgColor(0x7f000000).textColor(ModColors.TEXT_COLOR_M).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.1));

        var cull = serverListDiv.addChild(new CullAreaWidget(fromTopLeft(0, 20), fromBottomRight(0, -40)));
        serverListContent = cull.addChild(new Widget.BlankWidget(ZERO, FULL));
        serverScroll = (ScrollRegionWidget) cull.addChild(new ScrollRegionWidget(ZERO, FULL, ZERO, 32, serverListContent.dy));
        serverBar = (ScrollbarWidget) cull.addChild(new ScrollbarWidget(fromTopRight(0, 0), fromBottomLeft(4, 0), ZERO, serverListContent.dy, "y")
                .reverseDirection().rightAlign().addAnimation(new Animation.FadeIn.FromRight(0.3), 0.3));

        refreshServerList("");
        searchBox.box.setResponder(this::refreshServerList);

        // 读取服务器列表
        ServerList servers = this.getServers();
        for (int i = 0; i < servers.size(); i++) {
            var item = serverListContent.addChild(new ServerItemWidget(ZERO, fromTopRight(0, 34), servers.get(i), i == 0).disable());
            serverItems.add((ServerItemWidget) item);
        }

        // 后台扫描局域网服务器
        if (lanServerDetector != null) lanServerDetector.interrupt();
        lanServerList = new LanServerDetection.LanServerList();
        try {
            lanServerDetector = new LanServerDetection.LanServerDetector(lanServerList);
            lanServerDetector.start();
        } catch (IOException e) {
            LogUtils.getLogger().warn("Unable to start LAN server detection: {}", e.getMessage());
        }

        for (ServerData lanServer : lanServers) {
            var item = serverListContent.addChild(new ServerItemWidget(ZERO, fromTopRight(0, 34), lanServer, false).disable());
            serverItems.add((ServerItemWidget) item);
        }

        if (!serverItems.isEmpty()) {
            refreshServerList(searchBox.box.getValue());
            serverDetail = new ServerDetailWidget(fromCenter(80, 0), fromBottomLeft(150, -60), serverItems.getFirst());
            ui().addWidget(serverDetail.centerAlign().centerAlignY().addAnimation(new Animation.FadeIn.FromRight(0.3), 0));
        }

        // 直接连接 / 添加服务器
        serverListDiv.addChild(new TextButtonWidget(fromBottomLeft(0, 0), fromTopRight(-20, 18), Component.translatable("selectServer.direct"),
                playQuitAnimationAndDo(this::directConnect)).bottomAlignY()
                .mainColor(0x3fffffff).bgColor(0x7f000000).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        serverListDiv.addChild(new TextButtonWidget(fromBottomRight(0, 0), fromTopLeft(18, 18), Component.literal("+"),
                playQuitAnimationAndDo(this::addServer)).bottomAlignY().rightAlign()
                .mainColor(ModColors.MAIN_COLOR_M.withAlpha(0x7f)).bgColor(0x7f000000).textColor(ModColors.TEXT_COLOR_M).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.1));
    }

    public void refreshServerList(String search) {
        var accumulatedDy = 5;

        for (ServerItemWidget widget : serverItems) {
            if (!search.isEmpty() && !widget.serverData.name.toLowerCase(Locale.ROOT).contains(search) && !widget.serverData.ip.toLowerCase(Locale.ROOT).contains(search)) {
                widget.animations.clear();
                widget.addAnimation(new Animation.FadeOut(0.3).noDeletion(), 0);
                widget.dy.set(accumulatedDy);
            } else {
                widget.dy.set(accumulatedDy);
                if (!widget.enabled) {
                    widget.animations.clear();
                    widget.enable();
                    widget.addAnimation(new Animation.FadeIn.FromLeft(0.3), (double) accumulatedDy / 1000);
                }
                accumulatedDy += 40;
            }
        }

        if (accumulatedDy > serverListContent.h()) {
            serverScroll.region = fromTopLeft(-accumulatedDy + serverListContent.h(), 0);
            serverBar.region = fromTopLeft(-accumulatedDy + serverListContent.h(), 0);
            serverBar.animations.clear();
            if (!serverBar.enabled) serverBar.addAnimation(new Animation.FadeIn(0.3), 0);
            serverBar.enable();
            serverListContent.dw.set(-3);
        } else {
            serverScroll.region = ZERO;
            serverBar.animations.clear();
            serverBar.addAnimation(new Animation.FadeOut(0.3).noDeletion(), 0);
            serverListContent.dy.set(0);
            serverListContent.dw.set(0);
        }
    }

    @Override
    public void tick() {
        super.tick();

        List<LanServer> dirtyServers = lanServerList.takeDirtyServers();
        if (dirtyServers == null) return;

        for (LanServer lanServer : dirtyServers) {
            if (lanServers.stream().anyMatch(serverData -> serverData.ip.equals(lanServer.getAddress()))) continue;

            ServerData lanServerData = new ServerData(lanServer.getMotd(), lanServer.getAddress(), ServerData.Type.LAN);
            lanServers.add(lanServerData);
            serverItems.add((ServerItemWidget) serverListContent.addChild(new ServerItemWidget(ZERO, fromTopRight(0, 34), lanServerData, false).disable()));
        }

        refreshServerList(searchBox.box.getValue());
    }

    @Override
    public void disposeUi() {
        if (lanServerDetector != null) {
            lanServerDetector.interrupt();
            lanServerDetector = null;
        }
    }

    public static class ServerItemWidget extends Widget implements Lifecycle, Renderable, Clickable {
        public ServerData serverData;
        public FaviconTexture icon;
        public Widget hoverHighlight, selectionHighlight;
        public TextWidget info;
        public byte[] lastIconBytes;
        public boolean selected;

        public ServerItemWidget(Coordinate pos, Coordinate size, ServerData serverData, boolean selected) {
            super(pos, size);
            this.serverData = serverData;
            this.selected = selected;
        }

        @Override
        public void onInitialize() {
            this.icon = FaviconTexture.forServer(Minecraft.getInstance().getTextureManager(), serverData.ip);

            selectionHighlight = addChild(new RectangleWidget(ZERO, fromBottomLeft(0, 0)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0x3f)));

            var div = addChild(new BlankWidget(fromTopRight(0, 0), FULL).rightAlign());

            hoverHighlight = addChild(new RectangleWidget(ZERO, fromBottomLeft(0, 0)));
            div.dw = hoverHighlight.dw.multiply(-1);

            var name = div.addChild(new TextWidget(fromTopLeft(5, 3), Component.literal(serverData.name)).noShadow());
            if (w() - name.w() > 10) {
                div.addChild(new RectangleWidget(fromTopRight(-7, 7), fromTopRight(-name.w() - 15, 1)).rightAlign());
                div.addChild(new OutlineWidget(fromTopRight(-5, 6), fromTopLeft(3, 3)).rightAlign());
            }
            div.addChild(new TextWidget(fromTopLeft(5, 13), Component.literal("IP: " + serverData.ip)).noShadow().mainColor(0xff808080));
            info = (TextWidget) div.addChild(new TextWidget(fromTopLeft(5, 23), Component.empty()).noShadow().mainColor(0xff808080));

            if (selected) {
                selectionHighlight.dw.set(w());
            }

            // 拉取服务器信息
            if (serverData.state() == ServerData.State.INITIAL) {
                serverData.setState(ServerData.State.PINGING);
                serverData.motd = CommonComponents.EMPTY;
                serverData.status = CommonComponents.EMPTY;

                Minecraft minecraft = Minecraft.getInstance();
                var multiplayerScreen = (JoinMultiplayerScreen) screen;
                Util.backgroundExecutor().execute(() -> {
                    try {
                        multiplayerScreen.getPinger().pingServer(serverData,
                                () -> minecraft.execute(() -> multiplayerScreen.getServers().save()),
                                () -> minecraft.execute(() -> serverData.setState(serverData.protocol == SharedConstants.getCurrentVersion().protocolVersion()
                                        ? ServerData.State.SUCCESSFUL : ServerData.State.INCOMPATIBLE)),
                                EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()));
                    } catch (UnknownHostException e) {
                        serverData.setState(ServerData.State.UNREACHABLE);
                        serverData.motd = Component.translatable("multiplayer.status.cannot_resolve").withColor(-65536);
                        serverData.status = CommonComponents.EMPTY;
                    } catch (Exception e) {
                        serverData.setState(ServerData.State.UNREACHABLE);
                        serverData.motd = Component.translatable("multiplayer.status.cannot_connect").withColor(-65536);
                        serverData.status = CommonComponents.EMPTY;
                    }
                });
            }
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            if (isInBounds(mouseX, mouseY)) {
                hoverHighlight.dw.set(7);
            } else {
                hoverHighlight.dw.set(0);
            }

            // 人数与延迟
            info.setText(switch (serverData.state()) {
                case SUCCESSFUL -> Component.literal(serverData.status.getString() + " " + serverData.ping + "ms");
                case PINGING -> Component.translatable("multiplayer.status.pinging");
                case UNREACHABLE -> Component.translatable("multiplayer.status.cannot_connect");
                case INCOMPATIBLE -> Component.translatable("multiplayer.status.incompatible");
                default -> Component.empty();
            });

            byte[] iconBytes = serverData.getIconBytes();
            if (!Arrays.equals(iconBytes, lastIconBytes)) {
                if (iconBytes == null) {
                    icon.clear();
                    lastIconBytes = null;
                } else {
                    try (InputStream stream = new ByteArrayInputStream(iconBytes)) {
                        icon.upload(NativeImage.read(stream));
                        lastIconBytes = iconBytes;
                    } catch (Throwable ignored) {
                        icon.clear();
                    }
                }
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!(parent.parent.x() <= event.x() && event.x() <= parent.parent.x() + parent.parent.w() && parent.parent.y() <= event.y() && event.y() <=parent.parent.y() + parent.parent.h())) return false;

            if (isInBounds(event.x(), event.y())) {
                selectionHighlight.dw.set(w());
                var screen = (ArcanMultiplayerScreen) this.screen;
                if (screen.serverDetail != null && screen.serverDetail.serverItem != this) {
                    screen.serverDetail.changeServerTo(this);
                } else if (screen.serverDetail == null) {
                    screen.serverDetail = new ServerDetailWidget(fromCenter(80, 0), fromBottomLeft(150, -60), this);
                    screen.ui().addWidget(screen.serverDetail.centerAlign().centerAlignY().addAnimation(new Animation.FadeIn.FromRight(0.3), 0));
                }
            } else {
                selectionHighlight.dw.set(0);
            }
            return false;
        }
    }

    public static class ServerDetailWidget extends Widget implements Lifecycle, Renderable {
        public ServerItemWidget serverItem;
        public Widget icon, joinButton, deleteButton, editButton, details;
        public MultilineTextWidget motd;

        public ServerDetailWidget(Coordinate pos, Coordinate size, ServerItemWidget serverItem) {
            super(pos, size);
            this.serverItem = serverItem;
        }

        @Override
        public void onInitialize() {
            if (((ArcanMultiplayerScreen) screen).serverListDiv.dx.target == 0) {
                ((ArcanMultiplayerScreen) screen).serverListDiv.dx.set(-80);
            }

            addChild(new RectangleWidget(ZERO, FULL).mainColor(0x7f000000));
            rebuildDetails(true);
        }

        public void rebuildDetails(boolean buttonAnimations) {
            icon = addChild(new OutlineWidget(fromCenterTop(0, 75), fromTopLeft(136, 136)).centerAlign().centerAlignY().addAnimation(new Animation.FadeIn.FromLeft(0.3), 0));
            icon.addChild(new TextureWidget(CENTER, serverItem.icon.textureLocation(), fromTopLeft(128, 128)).centerAlign().centerAlignY());

            details = addChild(new BlankWidget(ZERO, FULL).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
            details.addChild(new MultilineTextWidget(fromTopLeft(7, 150), fromTopLeft(136, 999), Component.literal(serverItem.serverData.name)).noShadow());
            motd = (MultilineTextWidget) details.addChild(new MultilineTextWidget(fromTopLeft(7, 163), fromTopLeft(136, 999), serverItem.serverData.motd).noShadow());

            // 底部按钮
            var screen = (ArcanMultiplayerScreen) this.screen;
            this.joinButton =   addChild(new TextButtonWidget(fromBottomLeft(7, -25), fromTopLeft(136, 18), Component.translatable("selectServer.select"), screen.playQuitAnimationAndDo(() -> screen.join(this.serverItem.serverData))  ).bgColor(0x3f000000).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0x7f)).textColor(ModColors.TEXT_COLOR_M));
            this.deleteButton = addChild(new TextButtonWidget(fromBottomLeft(7, -45), fromTopLeft(136, 18), Component.translatable("selectServer.delete"), screen.playQuitAnimationAndDo(() -> screen.deleteServer(this.serverItem.serverData))).bgColor(0x3f000000).mainColor(ModColors.MAIN_COLOR_T.withAlpha(0x7f)).textColor(ModColors.TEXT_COLOR_T));
            this.editButton =   addChild(new TextButtonWidget(fromBottomLeft(7, -65), fromTopLeft(136, 18), Component.translatable("selectServer.edit"),   screen.playQuitAnimationAndDo(() -> screen.editServer(this.serverItem.serverData))  ).bgColor(0x3f000000).mainColor(0x3fffffff));

            if (buttonAnimations) {
                this.joinButton  .addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.15);
                this.deleteButton.addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.20);
                this.editButton  .addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.25);
            }
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            motd.setText(serverItem.serverData.motd);
        }

        public void changeServerTo(ServerItemWidget serverItemWidget) {
            this.serverItem = serverItemWidget;

            icon.addAnimation(new Animation.FadeOut.ToRight(0.3), 0);
            details.addAnimation(new Animation.FadeOut.ToRight(0.3), 0.1);
            joinButton  .removeMyself();
            deleteButton.removeMyself();
            editButton  .removeMyself();
            rebuildDetails(false);
        }
    }

    public void directConnect() {
        editingServer = new ServerData(I18n.get("selectServer.defaultName"), "", ServerData.Type.OTHER);
        minecraft.setScreen(new DirectJoinServerScreen(this, this::directJoinCallback, editingServer));
    }

    public void directJoinCallback(boolean result) {
        if (result) {
            ServerData serverData = getServers().get(editingServer.ip);
            if (serverData == null) {
                getServers().add(editingServer, true);
                getServers().save();
                join(editingServer);
            } else {
                join(serverData);
            }
        } else {
            minecraft.setScreen(this);
        }
    }

    public void addServer() {
        editingServer = new ServerData("", "", ServerData.Type.OTHER);
        minecraft.setScreen(new ManageServerScreen(this, Component.translatable("manageServer.add.title"), this::addServerCallback, editingServer));
    }

    public void addServerCallback(boolean result) {
        if (result) {
            ServerData serverData = getServers().unhide(editingServer.ip);
            if (serverData != null) {
                serverData.copyNameIconFrom(editingServer);
                getServers().save();
            } else {
                getServers().add(editingServer, false);
                getServers().save();
            }
        }

        minecraft.setScreen(this);
    }

    public void deleteServer(ServerData serverData) {
        minecraft.setScreen(new ConfirmScreen(result -> {
            if (result) {
                getServers().remove(serverData);
                getServers().save();
            }

            minecraft.setScreen(this);
        }, Component.translatable("selectServer.deleteQuestion"),
                Component.translatable("selectServer.deleteWarning", serverData.name),
                Component.translatable("selectServer.deleteButton"), CommonComponents.GUI_CANCEL));
    }

    public void editServer(ServerData serverData) {
        editingServer = new ServerData(serverData.name, serverData.ip, ServerData.Type.OTHER);
        editingServer.copyFrom(serverData);
        minecraft.setScreen(new ManageServerScreen(this, Component.translatable("manageServer.edit.title"), this::editServerCallback, editingServer));
    }

    public void editServerCallback(boolean result) {
        if (result) {
            ServerData current = serverDetail.serverItem.serverData;
            current.name = editingServer.name;
            current.ip = editingServer.ip;
            current.copyFrom(editingServer);
            getServers().save();
        }

        minecraft.setScreen(this);
    }
}
