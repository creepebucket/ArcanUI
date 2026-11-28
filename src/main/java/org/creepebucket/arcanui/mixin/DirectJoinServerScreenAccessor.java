package org.creepebucket.arcanui.mixin;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 直接连接界面的构造状态在私有字段里，替换界面时需要取出来
@Mixin(DirectJoinServerScreen.class)
public interface DirectJoinServerScreenAccessor {
    @Accessor("lastScreen")
    Screen getLastScreen();

    @Accessor("callback")
    BooleanConsumer getCallback();

    @Accessor("serverData")
    ServerData getServerData();
}
