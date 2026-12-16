import com.intellij.openapi.application.ApplicationInfo;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Created by Dmitry.Matveev on 16-Mar-17.
 */
public final class StardustUtil {

    private StardustUtil() {
    }

    // Applied in insertion order, so more specific keys must come before more generic ones.
    private static final Map<String, String> KEY_REPLACEMENTS = new LinkedHashMap<>();
    private static final Map<String, String> MAC_KEY_REPLACEMENTS = new LinkedHashMap<>();
    private static final Map<String, String> ACTION_NAME_REPLACEMENTS = new LinkedHashMap<>();

    static {
        KEY_REPLACEMENTS.put("Button1 Click", "Click");
        KEY_REPLACEMENTS.put("Button2 Click", "Right-click");
        KEY_REPLACEMENTS.put("Button4 Click", "Mouse Back");
        KEY_REPLACEMENTS.put("Button5 Click", "Mouse Forward");
        KEY_REPLACEMENTS.put("+Back Slash", "+\\");
        KEY_REPLACEMENTS.put("+Slash", "+/");
        KEY_REPLACEMENTS.put("Open Bracket", "[");
        KEY_REPLACEMENTS.put("Close Bracket", "]");
        KEY_REPLACEMENTS.put("Comma", ",");
        KEY_REPLACEMENTS.put("NumPad -", "NumPad Minus");
        KEY_REPLACEMENTS.put("NumPad +", "NumPad Plus");
        KEY_REPLACEMENTS.put("Back Quote", "`");
        KEY_REPLACEMENTS.put("Equals", "=");

        MAC_KEY_REPLACEMENTS.put("+", " ");
        MAC_KEY_REPLACEMENTS.put("Shift", "\u21E7"); // ⇧
        MAC_KEY_REPLACEMENTS.put("Ctrl", "\u2303");  // ⌃
        MAC_KEY_REPLACEMENTS.put("Meta", "\u2318");  // ⌘
        MAC_KEY_REPLACEMENTS.put("Alt", "\u2325");   // ⌥

        ACTION_NAME_REPLACEMENTS.put("Go to Super Method", "Base Symbols");
    }

    /** Root folder of the Writerside help sources for the current product. */
    public static Path getDocRoot() {
        boolean isRider = "RD".equals(ApplicationInfo.getInstance().getBuild().getProductCode());
        return Path.of(isRider
                ? "C:\\DocSource\\help-sources-wrs\\rider"
                : "C:\\DocSource\\help-sources-wrs\\intellij-platform");
    }

    public static String normalizeForFileName(String s) {
        return s.replaceAll("\\W+", "_");
    }

    public static boolean isMacKeymap(String keymapName) {
        return keymapName.contains("OS");
    }

    public static String normalizeShortcutKeys(String shortcut, String keymapName) {
        String normalized = replaceAll(shortcut, KEY_REPLACEMENTS);
        return isMacKeymap(keymapName) ? replaceAll(normalized, MAC_KEY_REPLACEMENTS) : normalized;
    }

    public static String replaceActionName(String actionName) {
        return replaceAll(actionName, ACTION_NAME_REPLACEMENTS);
    }

    private static String replaceAll(String s, Map<String, String> replacements) {
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            s = s.replace(entry.getKey(), entry.getValue());
        }
        return s;
    }
}
