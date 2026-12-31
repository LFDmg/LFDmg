package lfdmg.client26;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class LFDmg implements ClientModInitializer {
    private boolean requested;
    private Dashboard dashboard;
    @Override public void onInitializeClient(){
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,ctx)->
            dispatcher.register(literal("lfdmg").executes(command->{requested=true;return 1;})));
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if (dashboard != null && !dashboard.belongsTo(mc.player)) dashboard = null;
            if (!requested) return;
            requested = false;
            if (mc.player == null) return;
            if (dashboard == null) dashboard = new Dashboard(mc.player);
            mc.gui.setScreen(dashboard);
        });
    }
}
