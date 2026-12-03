package mx.edu.utez.judicial.peritos.util;

public final class CurrentActor {

    private static final ThreadLocal<String> NAME = new ThreadLocal<>();

    private CurrentActor() {
    }

    public static void set(String name) {
        NAME.set(name);
    }

    public static void clear() {
        NAME.remove();
    }

    public static String name() {
        return NAME.get();
    }
}
