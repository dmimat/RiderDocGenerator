import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.Shortcut;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.KeymapUtil;
import com.intellij.openapi.keymap.ex.KeymapManagerEx;
import org.jetbrains.annotations.NotNull;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Exports all actions with their shortcuts in every keymap to {@code keymap.xml}.
 * <p>
 * Created by Dmitry.Matveev on 26-Jan-17.
 */
public class DumpShortcutsForHelpAction extends AnAction {

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        ActionManager actionManager = ActionManager.getInstance();
        List<String> registeredActionIds = actionManager.getActionIdList("").stream().sorted().toList();
        List<Keymap> sortedKeymaps = getKeymapList();

        Document doc = StardustXmlUtil.createXmlDocument();
        Element rootElement = doc.createElement("keymap");
        rootElement.setAttribute("id", "rdr");
        doc.appendChild(rootElement);

        Element layoutsElement = doc.createElement("layouts");
        for (Keymap keymap : sortedKeymaps) {
            Element layoutElement = doc.createElement("layout");
            String keymapName = keymap.getName();
            layoutElement.setAttribute("name", keymapName);
            layoutElement.setAttribute("platform", StardustUtil.isMacKeymap(keymapName) ? "MAC" : "PC");
            layoutsElement.appendChild(layoutElement);
        }
        rootElement.appendChild(layoutsElement);

        Element actionsElement = doc.createElement("actions");
        for (String id : registeredActionIds) {
            AnAction action = actionManager.getAction(id);
            if (action == null) continue;

            String text = action.getTemplatePresentation().getText();
            if (text == null || text.isEmpty()) text = id;

            Element actionElement = doc.createElement("action");
            actionElement.setAttribute("id", id);
            actionsElement.appendChild(actionElement);

            Element descriptionElement = doc.createElement("description");
            descriptionElement.setTextContent(text);
            actionElement.appendChild(descriptionElement);

            for (Keymap keymap : sortedKeymaps) {
                Shortcut[] shortcuts = keymap.getShortcuts(id);
                if (shortcuts.length == 0) continue;
                // Only the first (primary) shortcut of each keymap goes to the docs.
                Element shortcutElement = doc.createElement("shortcut");
                shortcutElement.setAttribute("layout", keymap.getName());
                shortcutElement.setTextContent(
                        StardustUtil.normalizeShortcutKeys(KeymapUtil.getShortcutText(shortcuts[0]), keymap.getName()));
                actionElement.appendChild(shortcutElement);
            }
        }
        rootElement.appendChild(actionsElement);

        StardustXmlUtil.saveXmlDocumentToFile(doc, StardustUtil.getDocRoot().resolve("keymap.xml"));
    }

    public static @NotNull List<Keymap> getKeymapList() {
        return Arrays.stream(KeymapManagerEx.getInstanceEx().getAllKeymaps())
                .sorted(Comparator.comparing(Keymap::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
