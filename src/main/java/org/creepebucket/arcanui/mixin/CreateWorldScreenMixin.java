package org.creepebucket.arcanui.mixin;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationGameRulesScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.WorldDataConfiguration;
import org.creepebucket.arcanui.ModColors;
import org.creepebucket.arcanui.client.screen.implementations.WorldOptionWidgets.CycleRowWidget;
import org.creepebucket.arcanui.client.screen.implementations.WorldOptionWidgets.ToggleRowWidget;
import org.creepebucket.arcanui.client.screen.lib.ArcanScreen;
import org.creepebucket.arcanui.client.screen.lib.ArcanUiRuntime;
import org.creepebucket.creepebucketlib.lib.api.Animation;
import org.creepebucket.creepebucketlib.lib.api.Widget;
import org.creepebucket.creepebucketlib.lib.widgets.InputBoxWidget;
import org.creepebucket.creepebucketlib.lib.widgets.RectangleWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextButtonWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static org.creepebucket.creepebucketlib.lib.api.Coordinate.CENTER;
import static org.creepebucket.creepebucketlib.lib.api.Coordinate.FULL;
import static org.creepebucket.creepebucketlib.lib.api.Coordinate.ZERO;
import static org.creepebucket.creepebucketlib.lib.api.Coordinate.fromTopLeft;

// 创建世界界面：原版构造器私有，只能接管原版屏幕实例重新构建 UI
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin implements ArcanScreen {
    public ArcanUiRuntime ui = new ArcanUiRuntime();
    public CycleRowWidget<WorldCreationUiState.SelectedGameMode> gameModeRow;
    public CycleRowWidget<Difficulty> difficultyRow;
    public ToggleRowWidget allowCommandsRow;
    public CycleRowWidget<WorldCreationUiState.WorldTypeEntry> worldTypeRow;
    public ToggleRowWidget structuresRow;
    public ToggleRowWidget bonusChestRow;
    public TextButtonWidget customizeButton;

    @Invoker("onCreate")
    public abstract void arcanui$onCreate();

    @Invoker("openExperimentsScreen")
    public abstract void arcanui$openExperimentsScreen(WorldDataConfiguration configuration);

    @Invoker("openDataPackSelectionScreen")
    public abstract void arcanui$openDataPackSelectionScreen(WorldDataConfiguration configuration);

    @Override
    public ArcanUiRuntime ui() {
        return this.ui;
    }

    @Override
    public void buildUi(ArcanUiRuntime ui) {
        CreateWorldScreen screen = (CreateWorldScreen) (Object) this;
        WorldCreationUiState state = screen.getUiState();
        Minecraft minecraft = Minecraft.getInstance();

        var menu = ui.addWidget(new Widget.BlankWidget(CENTER, fromTopLeft(300, 216)).centerAlign().centerAlignY());
        menu.addChild(new RectangleWidget(ZERO, FULL).mainColor(0x7f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0));

        // 标题与分隔线
        menu.addChild(new TextWidget(fromTopLeft(150, 10), screen.getTitle()).noShadow().centerAlign().addAnimation(new Animation.FadeIn.FromTop(0.3), 0));
        menu.addChild(new RectangleWidget(fromTopLeft(14, 24), fromTopLeft(272, 1)).mainColor(ModColors.MAIN_COLOR_M.withAlpha(0x7f)).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.05));

        Runnable refresh = () -> {
            gameModeRow.sync();
            difficultyRow.sync();
            allowCommandsRow.sync();
            worldTypeRow.sync();
            structuresRow.sync();
            bonusChestRow.sync();
            gameModeRow.enabled = !state.isDebug();
            difficultyRow.enabled = !state.isHardcore();
            allowCommandsRow.enabled = !state.isDebug() && !state.isHardcore();
            worldTypeRow.enabled = state.getWorldType().preset() != null;
            structuresRow.enabled = !state.isDebug();
            bonusChestRow.enabled = !state.isDebug() && !state.isHardcore();
            if (state.getPresetEditor() == null || state.isDebug()) customizeButton.disable();
            else customizeButton.enable();
        };

        // 世界名称
        menu.addChild(new TextWidget(fromTopLeft(14, 31), Component.translatable("selectWorld.enterName")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.05));
        var nameEdit = new InputBoxWidget(fromTopLeft(14, 42), fromTopLeft(132, 18), state.getName(), 64);
        nameEdit.box.setResponder(state::setName);
        menu.addChild(nameEdit.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));

        // 游戏模式
        menu.addChild(new TextWidget(fromTopLeft(14, 61), Component.translatable("selectWorld.gameMode")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        gameModeRow = new CycleRowWidget<>(fromTopLeft(14, 72), fromTopLeft(132, 18),
                List.of(WorldCreationUiState.SelectedGameMode.SURVIVAL, WorldCreationUiState.SelectedGameMode.HARDCORE, WorldCreationUiState.SelectedGameMode.CREATIVE),
                state::getGameMode,
                mode -> {
                    state.setGameMode(mode);
                    refresh.run();
                },
                mode -> mode.displayName);
        gameModeRow.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.15);
        menu.addChild(gameModeRow);

        // 难度
        menu.addChild(new TextWidget(fromTopLeft(14, 91), Component.translatable("options.difficulty")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.15));
        difficultyRow = new CycleRowWidget<>(fromTopLeft(14, 102), fromTopLeft(132, 18),
                List.of(Difficulty.PEACEFUL, Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD),
                state::getDifficulty,
                difficulty -> {
                    state.setDifficulty(difficulty);
                    refresh.run();
                },
                Difficulty::getDisplayName);
        difficultyRow.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.2);
        menu.addChild(difficultyRow);

        // 允许作弊
        menu.addChild(new TextWidget(fromTopLeft(14, 121), Component.translatable("selectWorld.allowCommands")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.2));
        allowCommandsRow = new ToggleRowWidget(fromTopLeft(14, 132), fromTopLeft(132, 18), state::isAllowCommands, allow -> {
            state.setAllowCommands(allow);
            refresh.run();
        });
        allowCommandsRow.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.25);
        menu.addChild(allowCommandsRow);

        // 世界类型
        menu.addChild(new TextWidget(fromTopLeft(154, 31), Component.translatable("selectWorld.mapType")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.05));
        worldTypeRow = new CycleRowWidget<>(fromTopLeft(154, 42), fromTopLeft(132, 18),
                state.getNormalPresetList(),
                state::getWorldType,
                type -> {
                    state.setWorldType(type);
                    refresh.run();
                },
                WorldCreationUiState.WorldTypeEntry::describePreset);
        worldTypeRow.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.1);
        menu.addChild(worldTypeRow);

        // 种子
        menu.addChild(new TextWidget(fromTopLeft(154, 61), Component.translatable("selectWorld.enterSeed")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.1));
        var seedEdit = new InputBoxWidget(fromTopLeft(154, 72), fromTopLeft(132, 18), state.getSeed(), 64);
        seedEdit.box.setResponder(state::setSeed);
        menu.addChild(seedEdit.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.15));

        // 生成结构
        menu.addChild(new TextWidget(fromTopLeft(154, 91), Component.translatable("selectWorld.mapFeatures")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.15));
        structuresRow = new ToggleRowWidget(fromTopLeft(154, 102), fromTopLeft(132, 18), state::isGenerateStructures, structures -> {
            state.setGenerateStructures(structures);
            refresh.run();
        });
        structuresRow.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.2);
        menu.addChild(structuresRow);

        // 奖励箱
        menu.addChild(new TextWidget(fromTopLeft(154, 121), Component.translatable("selectWorld.bonusItems")).noShadow().mainColor(0xff808080).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.2));
        bonusChestRow = new ToggleRowWidget(fromTopLeft(154, 132), fromTopLeft(132, 18), state::isBonusChest, bonus -> {
            state.setBonusChest(bonus);
            refresh.run();
        });
        bonusChestRow.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromRight(0.3), 0.25);
        menu.addChild(bonusChestRow);

        // 子页面入口
        menu.addChild(new RectangleWidget(fromTopLeft(14, 156), fromTopLeft(272, 1)).mainColor(0x3fffffff).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.28));
        menu.addChild(new TextButtonWidget(fromTopLeft(14, 163), fromTopLeft(63, 16), Component.translatable("selectWorld.gameRules"),
                playQuitAnimationAndDo(() -> minecraft.setScreen(new WorldCreationGameRulesScreen(
                        state.getGameRules().copy(state.getSettings().dataConfiguration().enabledFeatures()),
                        gameRules -> {
                            minecraft.setScreen(screen);
                            gameRules.ifPresent(state::setGameRules);
                        }))))
                .mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.3));
        menu.addChild(new TextButtonWidget(fromTopLeft(83, 163), fromTopLeft(63, 16), Component.translatable("selectWorld.experiments"),
                playQuitAnimationAndDo(() -> arcanui$openExperimentsScreen(state.getSettings().dataConfiguration())))
                .mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.3));
        menu.addChild(new TextButtonWidget(fromTopLeft(152, 163), fromTopLeft(63, 16), Component.translatable("selectWorld.dataPacks"),
                playQuitAnimationAndDo(() -> arcanui$openDataPackSelectionScreen(state.getSettings().dataConfiguration())))
                .mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.3));
        customizeButton = new TextButtonWidget(fromTopLeft(221, 163), fromTopLeft(63, 16), Component.translatable("selectWorld.customizeType"),
                playQuitAnimationAndDo(() -> minecraft.setScreen(state.getPresetEditor().createEditScreen(screen, state.getSettings()))));
        customizeButton.mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.3);
        menu.addChild(customizeButton);

        // 创建 / 取消
        menu.addChild(new RectangleWidget(fromTopLeft(14, 185), fromTopLeft(272, 1)).mainColor(0x3fffffff).addAnimation(new Animation.FadeIn.FromLeft(0.3), 0.33));
        menu.addChild(new TextButtonWidget(fromTopLeft(14, 192), fromTopLeft(132, 18), CommonComponents.GUI_CANCEL,
                playQuitAnimationAndDo(screen::popScreen))
                .mainColor(0x3fffffff).bgColor(0x3f000000).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.35));
        menu.addChild(new TextButtonWidget(fromTopLeft(154, 192), fromTopLeft(132, 18), Component.translatable("selectWorld.create"),
                playQuitAnimationAndDo(this::arcanui$onCreate))
                .mainColor(ModColors.MAIN_COLOR_M.withAlpha(0x7f)).bgColor(0x3f000000).textColor(ModColors.TEXT_COLOR_M).addAnimation(new Animation.FadeIn.FromBottom(0.3), 0.35));

        refresh.run();
    }

    // 干掉原版的渲染
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    public void arcanui$skipVanillaChrome(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ci.cancel();
    }
}
