package org.creepebucket.arcanui.mixin;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 添加/编辑服务器界面的构造状态在私有字段里，替换界面时需要取出来
@Mixin(ManageServerScreen.class)
public interface ManageServerScreenAccessor {
    @Accessor("lastScreen")
    Screen getLastScreen();

    @Accessor("callback")
    BooleanConsumer getCallback();

    @Accessor("serverData")
    ServerData getServerData();
}
