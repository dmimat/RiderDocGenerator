import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.IdeActions;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.impl.ui.ActionsTreeUtil;
import com.intellij.openapi.keymap.impl.ui.Group;
import org.jetbrains.annotations.NotNull;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Exports the main menu path and a "tl;dr" (menu path + shortcut) snippet for every action.
 * <p>
 * Created by Dmitry.Matveev on 26-Jan-17.
 */
public class DumpMainMenuActionsAction extends AnAction {

    private static final Logger LOG = Logger.getInstance(DumpMainMenuActionsAction.class);

    /**
     * Technical action groups that are not visible as submenus, so they must not appear in menu paths.
     */
    private static final Set<String> HIDDEN_GROUPS = Set.of(
            "Cut/Copy/Paste Actions",
            "Editor Select Actions",
            "Editor Create/Delete Actions",
            "Goto by Reference Actions",
            "Hierarchy Actions",
            "Editor Close Actions",
            "Code Formatting Actions",
            "Comment Actions",
            "Git.MainMenu.FileActions",
            "Edit Code Actions",
            "Run/Debug",
            "Settings Actions",
            "Import into Version Control",
            "Goto by Name Actions",
            "Goto Error/Bookmark Actions",
            "Inspect Code Actions",
            "Code Editor View Actions",
            "Code View Actions",
            "Standard Macro Actions",
            "Print/Export Actions",
            "Main Unit Test Actions",
            "Session Unit Test Actions (Tool Window)",
            "Solution Unit Test Actions [Plugins]",
            "Tree Unit Test Actions (Tool Window)",
            "Tree Unit Test Actions [Plugins]",
            "Context Unit Test Actions",
            "Context Unit Test Actions (Tool Window)",
            "Session Unit Test Actions"
    );

    /**
     * @return every path from a top-level menu to an action. Each path consists of {@link Group}s
     * followed by the action ID (a {@link String}) as the last element.
     */
    public static List<List<Object>> getMainMenuPaths() {
        ActionGroup mainMenu = (ActionGroup) ActionManager.getInstance().getAction(IdeActions.GROUP_MAIN_MENU);
        String mainMenuTitle = ActionsTreeUtil.getMainMenuTitle();
        Group rootGroup = ActionsTreeUtil.createGroup(mainMenu, mainMenuTitle, null, true, null, false);
        List<List<Object>> result = new ArrayList<>();
        for (Object child : getTopLevelMenus(rootGroup, mainMenuTitle)) {
            collectPaths(child, new ArrayList<>(), result);
        }
        if (result.isEmpty())
            LOG.warn("No main menu paths found; the structure of the '" + IdeActions.GROUP_MAIN_MENU + "' group may have changed");
        return result;
    }

    /**
     * Older IDE versions wrapped the top-level menus into a nested "Main Menu" group;
     * since 2026.x, File, Edit, etc. are direct children of the root group.
     */
    private static List<Object> getTopLevelMenus(Group rootGroup, String mainMenuTitle) {
        for (Object child : rootGroup.getChildren()) {
            if (child instanceof Group group && Objects.equals(group.getName(), mainMenuTitle))
                return group.getChildren();
        }
        return rootGroup.getChildren();
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
        ActionManager actionManager = ActionManager.getInstance();
        Map<String, String> menuMap = getMenuPathByActionId(getMainMenuPaths(), actionManager);
        List<Keymap> keymaps = DumpShortcutsForHelpAction.getKeymapList();

        Document topic = StardustXmlUtil.createTopic("Menupath_by_ID", "Menupath_by_ID Chunks");
        for (Map.Entry<String, String> entry : menuMap.entrySet()) {
            Element chunk = StardustXmlUtil.createChunk(entry.getKey(), topic);
            Element menuPath = topic.createElement("ui-path");
            menuPath.appendChild(topic.createTextNode(entry.getValue()));
            chunk.appendChild(menuPath);
            topic.getDocumentElement().appendChild(chunk);
        }

        Document introTopic = StardustXmlUtil.createTopic("AccessIntro_by_ID", "AccessIntro_by_ID Chunks");
        for (String id : actionManager.getActionIdList("")) {
            String path = menuMap.get(id);
            boolean hasShortcuts = keymaps.stream().anyMatch(keymap -> keymap.getShortcuts(id).length > 0);
            if (path == null && !hasShortcuts) continue;

            Element tldr = introTopic.createElement("tldr");
            if (path != null) {
                Element menuPath = introTopic.createElement("ui-path");
                menuPath.appendChild(introTopic.createTextNode(path));
                Element pMenu = introTopic.createElement("p");
                pMenu.appendChild(menuPath);
                tldr.appendChild(pMenu);
            }
            if (hasShortcuts) {
                Element shortcutElement = introTopic.createElement("shortcut");
                shortcutElement.setAttribute("key", id);
                Element pShortcut = introTopic.createElement("p");
                pShortcut.appendChild(shortcutElement);
                tldr.appendChild(pShortcut);
            }
            Element introChunk = StardustXmlUtil.createChunk(id, introTopic);
            introChunk.appendChild(tldr);
            introTopic.getDocumentElement().appendChild(introChunk);
        }

        StardustXmlUtil.saveTopicToFile(topic);
        StardustXmlUtil.saveTopicToFile(introTopic);
    }

    private static SortedMap<String, String> getMenuPathByActionId(List<List<Object>> paths, ActionManager actionManager) {
        SortedMap<String, String> map = new TreeMap<>();
        for (List<Object> path : paths) {
            // Skip actions placed directly on the menu bar (no parent menu).
            if (path.size() < 2) continue;
            StringJoiner menuPath = new StringJoiner(" | ");
            String actionId = "";
            for (Object node : path) {
                String text = node.toString();
                if (node instanceof Group && HIDDEN_GROUPS.contains(text))
                    continue;
                if (node instanceof String id) {
                    actionId = id;
                    AnAction action = actionManager.getAction(id);
                    if (action != null)
                        text = action.getTemplatePresentation().getText();
                    if (text == null)
                        continue;
                    text = StardustUtil.replaceActionName(text);
                }
                menuPath.add(text);
            }
            map.put(actionId, menuPath.toString());
        }
        return map;
    }

    private static void collectPaths(Object node, List<Object> path, List<List<Object>> paths) {
        path.add(node);
        if (node instanceof String) {
            paths.add(List.copyOf(path));
        }
        else if (node instanceof Group group) {
            for (Object child : group.getChildren()) {
                collectPaths(child, path, paths);
            }
        }
        path.removeLast();
    }
}
