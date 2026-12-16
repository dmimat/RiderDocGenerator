import com.intellij.codeInspection.ex.InspectionToolRegistrar;
import com.intellij.codeInspection.ex.InspectionToolWrapper;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.application.ApplicationNamesInfo;
import com.intellij.openapi.diagnostic.Logger;
import org.jetbrains.annotations.NotNull;
import org.jsoup.Jsoup;
import org.jsoup.helper.W3CDom;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Exports the list of front-end (IntelliJ platform) inspections: one topic per language, one topic per inspection,
 * and a {@code .tree} file that adds them all to the help TOC.
 */
public class DumpInspections extends AnAction {

    private static final Logger LOG = Logger.getInstance(DumpInspections.class);

    private static final String STATIC_CHUNKS = "INSPECTIONS_STATIC_CHUNKS.xml";
    private static final String NO_GROUP_NAME = "Other inspections";
    private static final boolean GENERATE_INSPECTION_TOPICS = true;
    private static final boolean HAS_ROOT_TOPIC = true;

    @Override
    public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
        // Actions are singletons, so all per-run state lives in a fresh Export instance.
        new Export().run();
    }

    private static final class Export {
        private final Set<String> processedInspections = new HashSet<>();

        void run() {
            String productName = ApplicationNamesInfo.getInstance().getProductName();
            String inspectionsNodeTitle = productName.toLowerCase().contains("rider")
                    ? "Index of code inspections (Web-related)"
                    : "Index of code inspections";

            String inspectionsTreeId = StardustUtil.normalizeForFileName(productName + "_inspections");
            Document inspectionTree = StardustXmlUtil.createXmlDocument();

            Comment comment = inspectionTree.createComment("This file was generated automatically with the Documentation Generator plugin.");
            Element rootElement = inspectionTree.createElement("product-profile");
            rootElement.setAttribute("id", inspectionsTreeId);
            rootElement.setAttribute("name", productName + " inspections");
            rootElement.appendChild(comment);
            inspectionTree.appendChild(rootElement);

            Element inspectionListElement = inspectionTree.createElement("toc-element");
            inspectionListElement.setAttribute("include-id", "code_inspection_reference");
            inspectionListElement.setAttribute("hidden", "true");

            Element refPagesElement = inspectionTree.createElement("toc-element");
            if (HAS_ROOT_TOPIC)
                refPagesElement.setAttribute("id", "ps_code_inspection_index.xml");
            else
                refPagesElement.setAttribute("toc-title", inspectionsNodeTitle);
            refPagesElement.setAttribute("include-id", "code_inspection_index");
            refPagesElement.setAttribute("sort-children", "ascending");

            List<InspectionToolWrapper<?, ?>> wrappers = InspectionToolRegistrar.getInstance().createTools();
            wrappers.sort(Comparator.comparing(InspectionToolWrapper::getDisplayName));

            Map<String, LangContainer> containers = new TreeMap<>();
            for (InspectionToolWrapper<?, ?> wrapper : wrappers) {
                String description = wrapper.loadDescription();
                if (description == null) continue;
                String languageKey = wrapper.getGroupPath()[0];
                containers.computeIfAbsent(languageKey, LangContainer::new)
                        .addInspection(wrapper, description, inspectionTree, inspectionListElement);
            }

            for (LangContainer container : containers.values()) {
                container.arrangeChapters();
                StardustXmlUtil.saveTopicToFile(container.doc, "Inspections");

                Element inspectionRefElement = inspectionTree.createElement("toc-element");
                inspectionRefElement.setAttribute("id", container.getTopicId() + ".xml");
                if (container.hasChapters)
                    inspectionRefElement.setAttribute("show-structure-for", "chapter");
                refPagesElement.appendChild(inspectionRefElement);
            }

            rootElement.appendChild(refPagesElement);
            if (GENERATE_INSPECTION_TOPICS)
                rootElement.appendChild(inspectionListElement);

            StardustXmlUtil.saveXmlDocumentToFile(
                    inspectionTree, StardustUtil.getDocRoot().resolve(inspectionsTreeId + ".tree"));
        }

        private final class LangContainer {
            final String languageKey;
            final Document doc;
            final Map<String, Element> categories = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            boolean hasChapters = false;

            LangContainer(String languageKey) {
                this.languageKey = languageKey;
                this.doc = StardustXmlUtil.createTopic(getTopicId(), "Code Inspections in " + languageKey);
                Element header = StardustXmlUtil.createInclude(STATIC_CHUNKS, "inspections_lang_intro", doc, false);
                Element varLangElement = doc.createElement("var");
                varLangElement.setAttribute("name", "lang");
                varLangElement.setAttribute("value", languageKey);
                header.appendChild(varLangElement);
                doc.getDocumentElement().appendChild(header);
            }

            void addInspection(InspectionToolWrapper<?, ?> wrapper, String description,
                               Document inspectionTree, Element rootTocElement) {
                String text = wrapper.getDisplayName();
                String inspectionTopicId = StardustUtil.normalizeForFileName(languageKey + "_" + text);
                if (!processedInspections.add(inspectionTopicId))
                    return;

                String category = wrapper.getGroupDisplayName();
                if (category.isEmpty() || category.equals(languageKey))
                    category = NO_GROUP_NAME;
                Element table = categories.computeIfAbsent(category, c -> createCategoryTable());

                Node descriptionNode = doc.importNode(descriptionToXmlNode(DescriptionCleaner.clean(description)), true);
                Node inspectionTextWithLink = StardustXmlUtil.createLink(inspectionTopicId, text, null, doc, true);
                addTableRowThreeCol(doc, table, inspectionTextWithLink, descriptionNode, getSeverityLink(wrapper, doc));

                if (!GENERATE_INSPECTION_TOPICS) return;

                try {
                    createTopicForInspection(descriptionNode.cloneNode(true), inspectionTopicId, text);
                    Element inspectionTocElement = inspectionTree.createElement("toc-element");
                    inspectionTocElement.setAttribute("id", inspectionTopicId + ".xml");
                    rootTocElement.appendChild(inspectionTocElement);
                }
                catch (Exception e) {
                    LOG.warn("Cannot create a topic for inspection '" + text + "'", e);
                }
            }

            String getTopicId() {
                return "Code_Inspections_in_" + StardustUtil.normalizeForFileName(languageKey);
            }

            void arrangeChapters() {
                if (categories.size() == 1) {
                    doc.getDocumentElement().appendChild(categories.values().iterator().next());
                    return;
                }

                hasChapters = true;
                categories.forEach((category, table) -> {
                    if (!category.equals(NO_GROUP_NAME)) appendChapter(table, category);
                });
                Element uncategorizedTable = categories.get(NO_GROUP_NAME);
                if (uncategorizedTable != null)
                    appendChapter(uncategorizedTable, NO_GROUP_NAME);
            }

            private Element createCategoryTable() {
                Element table = doc.createElement("table");
                addTableRowThreeCol(doc, table, doc.createTextNode("Inspection"), doc.createTextNode("Description"),
                        doc.createTextNode("Default Severity"));
                return table;
            }

            private void appendChapter(Element table, String category) {
                Element chapter = doc.createElement("chapter");
                chapter.setAttribute("title", category);
                chapter.setAttribute("id", StardustUtil.normalizeForFileName(category));
                chapter.appendChild(table);
                doc.getDocumentElement().appendChild(chapter);
            }
        }
    }

    /** Parses HTML into a W3C DOM and returns its {@code <body>} renamed to {@code <chunk>}. */
    private static Node descriptionToXmlNode(String description) {
        Document doc = new W3CDom().fromJsoup(Jsoup.parse(description));
        Node body = doc.getElementsByTagName("body").item(0);
        return doc.renameNode(body, null, "chunk");
    }

    private static void createTopicForInspection(Node content, String topicId, String name) {
        Document doc = StardustXmlUtil.createTopic(topicId, "Code Inspection: " + name);
        Element root = doc.getDocumentElement();
        root.appendChild(StardustXmlUtil.createInclude(STATIC_CHUNKS, "inspection_header", doc, true));
        root.appendChild(doc.adoptNode(content));
        root.appendChild(StardustXmlUtil.createInclude(STATIC_CHUNKS, topicId, doc, true));
        root.appendChild(StardustXmlUtil.createInclude(STATIC_CHUNKS, "inspection_footer", doc, true));

        StardustXmlUtil.saveTopicToFile(doc, "Inspections", "InspectionTopics");
    }

    private static void addTableRowThreeCol(Document doc, Element table, Node left, Node middle, Node right) {
        Element tr = doc.createElement("tr");
        for (Node content : new Node[]{left, middle, right}) {
            Element td = doc.createElement("td");
            td.appendChild(content);
            tr.appendChild(td);
        }
        table.appendChild(tr);
    }

    private static Node getSeverityLink(InspectionToolWrapper<?, ?> wrapper, Document doc) {
        String chunkId = !wrapper.isEnabledByDefault() ? "severity_disabled" : switch (wrapper.getDefaultLevel().getName()) {
            case "ERROR" -> "severity_error";
            case "WARNING" -> "severity_warning";
            case "WEAK WARNING" -> "severity_weak_warning";
            case "INFORMATION" -> "severity_information";
            default -> null;
        };
        return chunkId == null
                ? doc.createTextNode("")
                : StardustXmlUtil.createInclude(STATIC_CHUNKS, chunkId, doc, false);
    }
}
