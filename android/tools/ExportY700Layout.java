import me.magnum.melonds.impl.layout.Y700LandscapeLayout;
import me.magnum.melonds.domain.model.layout.Insets;

/** Exports the same geometry used by the Android UI for a build-time layout diagram. */
class ExportY700Layout {
    public static void main(String[] args) {
        boolean maximize = args.length > 0 && args[0].equals("default");
        var layout = Y700LandscapeLayout.INSTANCE.build(3040, 1904, Insets.Companion.getZero(), 2.5f,
            maximize ? 0 : 8, maximize ? 0 : 12, maximize);
        System.out.println("[");
        boolean first = true;
        for (var component : layout.getComponents()) {
            var r = component.getRect();
            if (!first) System.out.println(",");
            first = false;
            System.out.printf("{\"component\":\"%s\",\"x\":%d,\"y\":%d,\"width\":%d,\"height\":%d}",
                component.getComponent().name(), r.getX(), r.getY(), r.getWidth(), r.getHeight());
        }
        System.out.println("\n]");
    }
}
