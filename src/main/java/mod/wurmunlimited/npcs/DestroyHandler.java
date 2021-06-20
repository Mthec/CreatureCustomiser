package mod.wurmunlimited.npcs;

import org.gotti.wurmunlimited.modloader.classhooks.HookManager;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class DestroyHandler {
    private static final List<OnDestroyHandler> handlers = new ArrayList<>();
    private static boolean didInit = false;

    private DestroyHandler() {}

    public static void addListener(OnDestroyHandler handler) {
        handlers.add(handler);
    }

    public interface OnDestroyHandler {
        void onDestroy(Object creature);
    }

    public static void destroyHandlerInit(HookManager manager) {
        if (!didInit) {
            manager.registerHook("com.wurmonline.server.creatures.Creature",
                    "destroy",
                    "()V",
                    () -> DestroyHandler::destroy);
            didInit = true;
        }
    }

    static Object destroy(Object o, Method method, Object[] args) throws InvocationTargetException, IllegalAccessException {
        for (OnDestroyHandler handler : handlers) {
            handler.onDestroy(o);
        }

        return method.invoke(o, args);
    }
}
