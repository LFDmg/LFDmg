import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;
import net.fabricmc.loader.api.FabricLoader;
public class FabricSmoke {
    public static void main(String[] args)throws Exception{
        var cl=new Knot(EnvType.CLIENT).init(args);
        var loader=FabricLoader.getInstance();
        if(!loader.isModLoaded("lfdmg"))throw new AssertionError();
        var mod=loader.getEntrypointContainers("client",net.fabricmc.api.ClientModInitializer.class).stream()
            .filter(e->e.getProvider().getMetadata().getId().equals("lfdmg")).findFirst().orElseThrow();
        mod.getEntrypoint().onInitializeClient();
        cl.loadClass("lfdmg.client26.Dashboard").getDeclaredMethods();
        // Exercise the actual 26.3 widget callback without a game window or audio engine.
        var control = cl.loadClass("lfdmg.client26.Dashboard$Control");
        var ctor = control.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        int[] presses = {0};
        Runnable onPress = () -> presses[0]++;
        var widget = ctor.newInstance("Select Item", 10, 20, 120, 40, onPress, null);
        var button = cl.loadClass("net.minecraft.client.gui.components.Button");
        var over = button.getMethod("isMouseOver", double.class, double.class);
        if (!(boolean) over.invoke(widget, 20d, 30d) || (boolean) over.invoke(widget, 130d, 60d))
            throw new AssertionError("Control bounds");
        var info = cl.loadClass("net.minecraft.client.input.MouseButtonInfo");
        var event = cl.loadClass("net.minecraft.client.input.MouseButtonEvent");
        var click = event.getConstructor(double.class, double.class, info)
            .newInstance(20d, 30d, info.getConstructor(int.class, int.class).newInstance(0, 0));
        button.getMethod("onClick", event, boolean.class).invoke(widget, click, false);
        if (presses[0] != 1) throw new AssertionError("Button callback");
        System.out.println("LFDmg Fabric client initializer and button callback OK");
    }
}
