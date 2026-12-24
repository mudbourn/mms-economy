package info.mudbourn.mmseconomy.client.screen;

import info.mudbourn.mmseconomy.client.MmsEconomyClient;
import info.mudbourn.mmsrendercommon.client.panel.PanelScreen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

abstract class EconomyScreen extends PanelScreen {
    protected EconomyScreen(Component title) {
        super(
            title,
            null
        );
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!typing() && MmsEconomyClient.openHub.matches(event)) {
            onClose();

            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean typing() {
        GuiEventListener focused = getFocused();

        while (focused instanceof ContainerEventHandler container) {
            focused = container.getFocused();
        }

        return focused instanceof EditBox;
    }
}
