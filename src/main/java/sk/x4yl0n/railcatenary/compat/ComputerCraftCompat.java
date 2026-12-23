package sk.x4yl0n.railcatenary.compat;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import net.minecraft.world.World;

import cpw.mods.fml.common.FMLLog;
import sk.x4yl0n.railcatenary.RailCatenary;
import sk.x4yl0n.railcatenary.computer.ComputerActions;
import sk.x4yl0n.railcatenary.rccs.ServerActions;

/** Pult RCCS ako periferia "rccs". Cez reflexiu, takze mod nezavisi od ComputerCraftu. */
public final class ComputerCraftCompat {

    private static final String[] METHODS = { "announce", "device", "devices", "setTrain", "removeTrain" };

    public static void register() {
        try {
            Class<?> api = Class.forName("dan200.computercraft.api.ComputerCraftAPI");
            final Class<?> provider = Class.forName("dan200.computercraft.api.peripheral.IPeripheralProvider");
            final Class<?> peripheral = Class.forName("dan200.computercraft.api.peripheral.IPeripheral");
            Object instance = proxy(provider, new InvocationHandler() {

                @Override
                public Object invoke(Object self, Method m, Object[] a) {
                    if (m.getName().equals("getPeripheral")) {
                        World w = (World) a[0];
                        int x = (Integer) a[1], y = (Integer) a[2], z = (Integer) a[3];
                        return w.getBlock(x, y, z) == RailCatenary.console
                            ? proxy(peripheral, new Console(w, x, y, z)) : null;
                    }
                    return object(self, m, a);
                }
            });
            api.getMethod("registerPeripheralProvider", provider).invoke(null, instance);
        } catch (Exception e) {
            FMLLog.warning("[RailCatenary] ComputerCraft integracia zlyhala: %s", e);
        }
    }

    private static Object proxy(Class<?> type, InvocationHandler handler) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, handler);
    }

    private static Object object(Object self, Method m, Object[] a) {
        if (m.getName().equals("equals")) return self == a[0];
        if (m.getName().equals("hashCode")) return System.identityHashCode(self);
        if (m.getName().equals("toString")) return "RailCatenary";
        return null;
    }

    private static final class Console implements InvocationHandler {

        private final World world;
        private final int x, y, z;

        Console(World world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public Object invoke(Object self, Method m, Object[] a) throws Throwable {
            String name = m.getName();
            if (name.equals("getType")) return "rccs";
            if (name.equals("getMethodNames")) return METHODS.clone();
            if (name.equals("callMethod")) return new Object[] { call(METHODS[(Integer) a[2]], (Object[]) a[3]) };
            if (name.equals("equals")) {
                if (a[0] == null || !Proxy.isProxyClass(a[0].getClass())) return false;
                Object other = Proxy.getInvocationHandler(a[0]);
                if (!(other instanceof Console)) return false;
                Console c = (Console) other;
                return c.world == world && c.x == x && c.y == y && c.z == z;
            }
            if (name.equals("hashCode")) return x * 31 * 31 + y * 31 + z;
            if (name.equals("toString")) return "rccs";
            return null; // attach, detach
        }

        /** CC vola z vlastneho vlakna; praca so svetom sa presunie do vlakna servera. */
        private String call(final String function, Object[] raw) throws Exception {
            final String[] args = new String[raw.length];
            for (int i = 0; i < raw.length; i++) {
                String s = String.valueOf(raw[i]);
                args[i] = s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
            }
            FutureTask<String> task = new FutureTask<String>(new Callable<String>() {

                @Override
                public String call() {
                    if (world.getBlock(x, y, z) != RailCatenary.console) return "Pult neexistuje.";
                    return ComputerActions.host(world, x, y, z, null).call(function, args);
                }
            });
            ServerActions.TASKS.add(task);
            return task.get(5, TimeUnit.SECONDS);
        }
    }
}
