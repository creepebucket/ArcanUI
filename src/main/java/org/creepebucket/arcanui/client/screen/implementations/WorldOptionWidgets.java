package org.creepebucket.arcanui.client.screen.implementations;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.creepebucket.creepebucketlib.lib.api.Coordinate;
import org.creepebucket.creepebucketlib.lib.api.ThemeTemplate;
import org.creepebucket.creepebucketlib.lib.api.Widget;
import org.creepebucket.creepebucketlib.lib.api.widgets.Clickable;
import org.creepebucket.creepebucketlib.lib.api.widgets.Lifecycle;
import org.creepebucket.creepebucketlib.lib.widgets.RectangleWidget;
import org.creepebucket.creepebucketlib.lib.widgets.TextWidget;

import static org.creepebucket.creepebucketlib.lib.api.Coordinate.CENTER;

public class WorldOptionWidgets {
    // 点击循环切换取值的选项行
    public static class CycleRowWidget<T> extends Widget implements Lifecycle, Clickable {
        public List<T> values;
        public Supplier<T> getter;
        public Consumer<T> setter;
        public Function<T, Component> display;
        public TextWidget text;

        public CycleRowWidget(Coordinate pos, Coordinate size, List<T> values, Supplier<T> getter, Consumer<T> setter, Function<T, Component> display) {
            super(pos, size);
            this.values = values;
            this.getter = getter;
            this.setter = setter;
            this.display = display;
        }

        @Override
        public void onInitialize() {
            addChild(new RectangleWidget(Coordinate.ZERO, Coordinate.FULL).applyTheme(ThemeTemplate.DARK_BG));
            text = new TextWidget(CENTER, display.apply(getter.get())).noShadow();
            text.centerAlign().centerAlignY();
            addChild(text);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!isInBounds(event.x(), event.y())) return false;

            var index = values.indexOf(getter.get());
            setter.accept(values.get(Math.floorMod(index + 1, values.size())));
            sync();
            return true;
        }

        public void sync() {
            text.setText(display.apply(getter.get()));
        }
    }

    // 点击切换开/关的选项行
    public static class ToggleRowWidget extends Widget implements Lifecycle, Clickable {
        public Supplier<Boolean> getter;
        public Consumer<Boolean> setter;
        public TextWidget text;

        public ToggleRowWidget(Coordinate pos, Coordinate size, Supplier<Boolean> getter, Consumer<Boolean> setter) {
            super(pos, size);
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        public void onInitialize() {
            addChild(new RectangleWidget(Coordinate.ZERO, Coordinate.FULL).applyTheme(ThemeTemplate.DARK_BG));
            text = new TextWidget(CENTER, displayText()).noShadow();
            text.centerAlign().centerAlignY();
            addChild(text);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!isInBounds(event.x(), event.y())) return false;

            setter.accept(!getter.get());
            sync();
            return true;
        }

        public void sync() {
            text.setText(displayText());
        }

        public Component displayText() {
            return getter.get() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        }
    }
}
