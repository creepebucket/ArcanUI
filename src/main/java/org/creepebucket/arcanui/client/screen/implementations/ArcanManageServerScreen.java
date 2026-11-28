package org.creepebucket.arcanui.client.screen.implementations;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.creepebucket.arcanui.ModColors;
import org.creepebucket.arcanui.client.screen.implementations.WorldOptionWidgets.CycleRowWidget;
import org.creepebucket.arcanui.client.screen.lib.ArcanScreen;
import org.creepebucket.arcanui.client.screen.lib.ArcanUiRuntime;
import org.creepebucket.creepebucketlib.lib.api.Animation;
import org.creepebucket.creepebucketlib.lib.api.Widget;
import org.creepebucket.creepebucketlib.lib.widgets.InputBoxWidget;
import org.creepebucket.creepebucketlib.lib.widgets.RectangleWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextButtonWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextWidget;

import static org.creepebucket.creepebucketlib.lib.api.Coordinate.*;

public class ArcanManageServerScreen extends ManageServerScreen implements ArcanScreen {
    public ArcanUiRuntime ui = new ArcanUiRuntime();
    public BooleanConsumer callback;
    public Screen lastScreen;
    public ServerData serverData;
    public InputBoxWidget nameEdit;
    public InputBoxWidget ipEdit;
    public TextButtonWidget doneButton;

    public ArcanManageServerScreen(Screen lastScreen, Component title, BooleanConsumer callback, ServerData serverData) {
        super(lastScreen, title, callback, serverData);
        this.lastScreen = lastScreen;
        this.callback = callback;
        this.serverData = serverData;
    }

    @Override
    public ArcanUiRuntime ui() {
        return this.ui;
    }

    @Override
    public void buildUi(ArcanUiRuntime ui) {
        var menu = ui.addWidget(new Widget.BlankWidget(CENTER, fromTopLeft(220, 160)).centerAlign().centerAlignY());

        // 标题与分隔线
        menu.addChild(new TextWidget(fromTopLeft(110, 25), getTitle()).scaled(2).bottomAlignY().centerAlign().addAnimation(new Animation.FadeIn.FromTop(0.3), 0));
        menu.addChild(new RectangleWidget(fromTopLeft(20, 32), fromTopLeft(180, 1)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0xbf)).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.05));

        // 服务器名称
        menu.addChild(new TextWidget(fromTopLeft(20, 36), Component.translatable("manageServer.enterName")).mainColor(-1).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        nameEdit = new InputBoxWidget(fromTopLeft(20, 46), fromTopLeft(180, 18), this.serverData.name, 32);
        menu.addChild(nameEdit.mainColor(0).bgColor(0x7f000000).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        nameEdit.box.setHint(Component.translatable("selectServer.defaultName"));

        // 服务器地址
        menu.addChild(new TextWidget(fromTopLeft(20, 68), Component.translatable("manageServer.enterIp")).mainColor(-1).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.15));
        ipEdit = new InputBoxWidget(fromTopLeft(20, 78), fromTopLeft(180, 18), this.serverData.ip, 128);
        menu.addChild(ipEdit.mainColor(0).bgColor(0x7f000000).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.15));

        // 资源包
        menu.addChild(new TextWidget(fromTopLeft(20, 100), Component.translatable("manageServer.resourcePack")).mainColor(-1).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.2));
        menu.addChild(new CycleRowWidget<>(fromTopLeft(20, 110), fromTopLeft(180, 18),
                List.of(ServerData.ServerPackStatus.values()),
                this.serverData::getResourcePackStatus,
                this.serverData::setResourcePackStatus,
                ServerData.ServerPackStatus::getName)
                .addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.2));

        // 完成 / 取消
        doneButton = (TextButtonWidget) menu.addChild(new TextButtonWidget(fromTopLeft(20, 132), fromTopLeft(86, 18), CommonComponents.GUI_DONE, playQuitAnimationAndDo(this::onDone)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0xbf)).bgColor(0x7f000000).textColor(ModColors.TEXT_COLOR_M).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.25));
        menu.addChild(new TextButtonWidget(fromTopLeft(114, 132), fromTopLeft(86, 18), CommonComponents.GUI_CANCEL, playQuitAnimationAndDo(() -> this.callback.accept(false))).mainColor(0x7fffffff).bgColor(0x7f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.25));

        ipEdit.box.setResponder(value -> {
            if (ServerAddress.isValidAddress(value)) this.doneButton.enable();
            else this.doneButton.disable();
        });
        if (!ServerAddress.isValidAddress(ipEdit.box.getValue())) this.doneButton.disable();
    }

    public void onDone() {
        String name = this.nameEdit.box.getValue();
        this.serverData.name = name.isEmpty() ? Component.translatable("selectServer.defaultName").getString() : name;
        this.serverData.ip = this.ipEdit.box.getValue();
        this.callback.accept(true);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.lastScreen);
    }

    // 干掉原版界面的渲染
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    }
}
