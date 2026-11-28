package org.creepebucket.arcanui.mixin;

import io.netty.channel.ChannelFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import org.creepebucket.arcanui.ModColors;
import org.creepebucket.arcanui.client.screen.implementations.ArcanGenericLoadingScreen.BarWidget;
import org.creepebucket.arcanui.client.screen.lib.ArcanScreen;
import org.creepebucket.arcanui.client.screen.lib.ArcanUiRuntime;
import org.creepebucket.creepebucketlib.lib.api.Animation;
import org.creepebucket.creepebucketlib.lib.widgets.TextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static org.creepebucket.creepebucketlib.lib.api.Coordinate.fromCenter;
import static org.creepebucket.creepebucketlib.lib.api.Coordinate.fromTopLeft;

// 加入服务器界面：原版构造器私有，只能接管原版屏幕实例重新构建 UI
@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin implements ArcanScreen {
    public ArcanUiRuntime ui = new ArcanUiRuntime();
    public TextWidget statusText;

    @Shadow
    private Component status;

    @Shadow
    private Screen parent;

    @Shadow
    private boolean aborted;

    @Shadow
    private ChannelFuture channelFuture;

    @Shadow
    private Connection connection;

    @Override
    public ArcanUiRuntime ui() {
        return this.ui;
    }

    @Override
    public void buildUi(ArcanUiRuntime ui) {
        statusText = (TextWidget) ui.addWidget(new TextWidget(fromCenter(0, -3), this.status).centerAlign().bottomAlignY().addAnimation(new Animation.FadeIn.FromTop(0.3), 0));
        ui.addWidget(new BarWidget(fromCenter(0, 3), fromTopLeft(100, 2)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0xbf)).bgColor(0x3f000000).centerAlign().addAnimation(new Animation.FadeIn.FromBottom(0.3), 0));
    }

    @Inject(method = "shouldCloseOnEsc", at = @At("HEAD"), cancellable = true)
    private void arcanui$allowEscToCancel(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }

    public void onClose() {
        synchronized (this) {
            this.aborted = true;
            if (this.channelFuture != null) {
                this.channelFuture.cancel(true);
                this.channelFuture = null;
            }

            if (this.connection != null) {
                this.connection.disconnect(ConnectScreen.ABORT_CONNECTION);
            }
        }

        Minecraft.getInstance().setScreen(this.parent);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void arcanui$updateStatus(CallbackInfo ci) {
        this.statusText.setText(this.status);
    }

    // 干掉原版界面的渲染
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void arcanui$skipVanillaChrome(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ci.cancel();
    }
}
