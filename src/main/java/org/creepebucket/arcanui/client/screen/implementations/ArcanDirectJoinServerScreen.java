package org.creepebucket.arcanui.client.screen.implementations;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.creepebucket.arcanui.ModColors;
import org.creepebucket.arcanui.client.screen.lib.ArcanScreen;
import org.creepebucket.arcanui.client.screen.lib.ArcanUiRuntime;
import org.creepebucket.creepebucketlib.lib.api.Animation;
import org.creepebucket.creepebucketlib.lib.api.Widget;
import org.creepebucket.creepebucketlib.lib.widgets.InputBoxWidget;
import org.creepebucket.creepebucketlib.lib.widgets.RectangleWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextButtonWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextWidget;

import static org.creepebucket.creepebucketlib.lib.api.Coordinate.*;

public class ArcanDirectJoinServerScreen extends DirectJoinServerScreen implements ArcanScreen {
    public ArcanUiRuntime ui = new ArcanUiRuntime();
    public BooleanConsumer callback;
    public Screen lastScreen;
    public ServerData serverData;
    public InputBoxWidget ipEdit;
    public TextButtonWidget selectButton;

    public ArcanDirectJoinServerScreen(Screen lastScreen, BooleanConsumer callback, ServerData serverData) {
        super(lastScreen, callback, serverData);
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
        var menu = ui.addWidget(new Widget.BlankWidget(CENTER, fromTopLeft(220, 96)).centerAlign().centerAlignY());

        // 标题与分隔线
        menu.addChild(new TextWidget(fromTopLeft(110, 25), getTitle()).scaled(2).bottomAlignY().centerAlign().addAnimation(new Animation.FadeIn.FromTop(0.3), 0));
        menu.addChild(new RectangleWidget(fromTopLeft(20, 32), fromTopLeft(180, 1)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0xbf)).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.05));

        // 服务器地址
        menu.addChild(new TextWidget(fromTopLeft(20, 36), Component.translatable("manageServer.enterIp")).mainColor(-1).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        ipEdit = new InputBoxWidget(fromTopLeft(20, 46), fromTopLeft(180, 18), this.minecraft.options.lastMpIp, 128);
        menu.addChild(ipEdit.mainColor(0).bgColor(0x7f000000).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));

        // 连接 / 取消
        selectButton = (TextButtonWidget) menu.addChild(new TextButtonWidget(fromTopLeft(20, 68), fromTopLeft(86, 18), Component.translatable("selectServer.select"), playQuitAnimationAndDo(this::onSelect)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0xbf)).bgColor(0x7f000000).textColor(ModColors.TEXT_COLOR_M).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.15));
        menu.addChild(new TextButtonWidget(fromTopLeft(114, 68), fromTopLeft(86, 18), CommonComponents.GUI_CANCEL, playQuitAnimationAndDo(() -> this.callback.accept(false))).mainColor(0x7fffffff).bgColor(0x7f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.15));

        ipEdit.box.setResponder(value -> {
            if (ServerAddress.isValidAddress(value)) this.selectButton.enable();
            else this.selectButton.disable();
        });
        if (!ServerAddress.isValidAddress(ipEdit.box.getValue())) this.selectButton.disable();
    }

    public void onSelect() {
        this.serverData.ip = this.ipEdit.box.getValue();
        this.callback.accept(true);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.selectButton.enabled && this.ipEdit.box.isFocused() && event.isConfirmation()) {
            this.onSelect();
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        this.minecraft.options.lastMpIp = this.ipEdit.box.getValue();
        this.minecraft.options.save();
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
