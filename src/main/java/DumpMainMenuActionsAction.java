import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.actionSystem.ex.ActionManagerEx;
import com.intellij.openapi.actionSystem.ex.QuickListsManager;
import com.intellij.openapi.keymap.Keymap;
import com.intellij.openapi.keymap.impl.ui.ActionsTreeUtil;
import com.intellij.openapi.keymap.impl.ui.Group;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.*;

/**
 * Created by Dmitry.Matveev on 26-Jan-17.
 */
public class DumpMainMenuActionsAction extends AnAction {

    public static List<Object[]> getMainMenuPaths() {
        ActionManager am = ActionManager.getInstance();
        ActionGroup mainMenu = (ActionGroup) am.getAction(IdeActions.GROUP_MAIN_MENU);
        Group rootGroup = ActionsTreeUtil.createGroup(mainMenu, ActionsTreeUtil.getMainMenuTitle(), null, true, null, false);
        List<Object[]> result = new ArrayList<>();
        for (Object group : rootGroup.getChildren()) {
            if (Objects.equals(group.toString(), ActionsTreeUtil.getMainMenuTitle()))
                for (Object path : ((Group) group).getChildren()) {
                    createPaths(path, new ArrayList<>(), result);
                    result.add(new String[]{"============================="});
                }
        }
        return result;
    }


    @Override
    public void actionPerformed(AnActionEvent anActionEvent) {

        ActionManagerEx actionManager = ActionManagerEx.getInstanceEx();
        List<Object[]> paths = getMainMenuPaths();

/*        try {
            PrintWriter pw = new PrintWriter(new FileOutputStream("C:\\Temp\\menu.txt"));
            for (Object[] path : paths) {
                String str = "";
                for (Object node : path) {
                    String text = node.toString();
                    if (node instanceof String) {
                        AnAction action = actionManager.getAction((String) node);
                        if (action != null)
                            text = action.getTemplatePresentation().getText();
                    }
                    str += text + " | ";
                }
                str = str.substring(0, str.length() - 3);
                pw.println(str);
            }
            pw.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }*/

        Map<String, String> menuMap = getMenuPathList(paths, actionManager);

        Document topic = StardustXmlUtil.createTopic("Menupath_by_ID", "Menupath_by_ID Chunks");
        Document introTopic = StardustXmlUtil.createTopic("AccessIntro_by_ID", "AccessIntro_by_ID Chunks");

        for (Map.Entry<String, String> entry : menuMap.entrySet()) {
            //   System.out.println(entry.getKey() + "/" + entry.getValue());
            Element chunk = StardustXmlUtil.createChunk(entry.getKey(), topic);
            Element menuPath = topic.createElement("ui-path");
            menuPath.appendChild(topic.createTextNode(entry.getValue()));
            chunk.appendChild(menuPath);
            topic.getDocumentElement().appendChild(chunk);
        }

        for (String id : actionManager.getActionIdList("")) {
            Element introChunk = StardustXmlUtil.createChunk(id, introTopic);
            Element menuPath = null;
            if (menuMap.containsKey(id)) {
                menuPath = introTopic.createElement("ui-path");
                menuPath.appendChild(introTopic.createTextNode(menuMap.get(id)));
            }
            List<Shortcut[]> shortcuts = new ArrayList<Shortcut[]>();
            for (Keymap keymap : DumpShortcutsForHelpAction.getKeymapList()){
                if (keymap == null)
                    continue;
                Shortcut[] sh = keymap.getShortcuts(id);
                if (sh.length == 0) continue;
                shortcuts.add(sh);
            }
            if (menuPath != null || !shortcuts.isEmpty()) {
                Element microformat = introTopic.createElement("tldr");
                if (menuPath != null) {
                    Element pMenu = introTopic.createElement("p");
                    pMenu.appendChild(menuPath);
                    microformat.appendChild(pMenu);
                }
                if (!shortcuts.isEmpty()) {
                    Element pShortcut = introTopic.createElement("p");
                    Element shortCutElement = introTopic.createElement("shortcut");
                    shortCutElement.setAttribute("key", id);
                    pShortcut.appendChild(shortCutElement);
                    microformat.appendChild(pShortcut);
                }
                introChunk.appendChild(microformat);
                introTopic.getDocumentElement().appendChild(introChunk);
            }
        }
//
//        for (Object[] path : paths) {
//            if(path.length == 1) continue;
//            String str = "";
//            String actionId = "";
//            for (Object node : path) {
//                String text = node.toString();
//                if (node instanceof String) {
//                    actionId = (String) node;
//                    AnAction action = actionManager.getAction((String) node);
//                    if (action != null)
//                        text = action.getTemplatePresentation().getText();
//                }
//                str += text + " | ";
//            }
//            Element chunk = StardustXmlUtil.createChunk(actionId, topic);
//            Element menuPath = topic.createElement("menupath");
//            menuPath.appendChild(topic.createTextNode(str.substring(0, str.length() - 3)));
//            chunk.appendChild(menuPath);
//            topic.getDocumentElement().appendChild(chunk);
//      }

        StardustXmlUtil.saveTopicToFile(topic, null);
        StardustXmlUtil.saveTopicToFile(introTopic, null);
    }

    private static SortedMap<String, String> getMenuPathList(List<Object[]> paths, ActionManagerEx actionManager) {
        SortedMap<String, String> map = new TreeMap<>();
        for (Object[] path : paths) {
            try {
                if (path == null || path.length == 1) continue;
                String str = "";
                String actionId = "";
                for (Object node : path) {
                    String text = node.toString();
                    if (node instanceof Group) {
                        if (text.equals("Cut/Copy/Paste Actions")
                                || text.equals("Editor Select Actions")
                                || text.equals("Editor Create/Delete Actions")
                                || text.equals("Goto by Reference Actions")
                                || text.equals("Hierarchy Actions")
                                || text.equals("Editor Close Actions")
                                || text.equals("Code Formatting Actions")
                                || text.equals("Comment Actions")
                                || text.equals("Git.MainMenu.FileActions")
                                || text.equals("Edit Code Actions")
                                || text.equals("Run/Debug")
                                || text.equals("Settings Actions")
                                || text.equals("Import into Version Control")
                                || text.equals("Goto by Name Actions")
                                || text.equals("Goto Error/Bookmark Actions")
                                || text.equals("Inspect Code Actions")
                                || text.equals("Code Editor View Actions")
                                || text.equals("Code View Actions")
                                || text.equals("Standard Macro Actions")
                                || text.equals("Print/Export Actions")
                                || text.equals("Main Unit Test Actions")
                                || text.equals("Session Unit Test Actions (Tool Window)")
                                || text.equals("Solution Unit Test Actions [Plugins]")
                                || text.equals("Tree Unit Test Actions (Tool Window)")
                                || text.equals("Tree Unit Test Actions [Plugins]")
                                || text.equals("Context Unit Test Actions")
                                || text.equals("Context Unit Test Actions (Tool Window)")
                                || text.equals("Session Unit Test Actions")
                        )
                            continue;
                    }
                    if (node instanceof String) {
                        actionId = (String) node;
                        AnAction action = actionManager.getAction((String) node);
                        if (action != null)
                            text = action.getTemplatePresentation().getText();
                        if(text != null)
                        {
                            text = StardustUtil.replaceActonName(text);}
                        else {
                            continue;
                        }
                    }
                    str += text + " | ";
                }
                map.put(actionId, str.substring(0, str.length() - 3));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return map;
    }

    private static void createPaths(Object node, List<Object> path, List<Object[]> paths) {
        if (node == null) {
            paths.add(path.toArray());
            return;
        }
        path.add(node);

        if (node instanceof String) {
            createPaths(null, path, paths);
        }
        if (node instanceof Group) {
            for (Object child : ((Group) node).getChildren()) {
                createPaths(child, path, paths);
            }
        }
        path.remove(node);
    }


}
