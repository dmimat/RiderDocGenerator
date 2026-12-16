import com.intellij.openapi.diagnostic.Logger;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Created by Dmitry.Matveev on 27-Jan-17.
 */
final class StardustXmlUtil {

    private static final Logger LOG = Logger.getInstance(StardustXmlUtil.class);

    private StardustXmlUtil() {
    }

    static Element createChunk(String includeId, Document doc) {
        Element chunk = doc.createElement("snippet");
        chunk.setAttribute("id", includeId);
        return chunk;
    }

    static Element createInclude(String src, String includeId, Document doc, boolean nullable) {
        Element include = doc.createElement("include");
        include.setAttribute("src", src);
        include.setAttribute("include-id", includeId);
        if (nullable)
            include.setAttribute("nullable", "true");
        return include;
    }

    static Element createLink(String topicId, String text, String anchor, Document doc, boolean nullable) {
        Element link = doc.createElement("a");
        if (anchor != null && !anchor.isEmpty())
            link.setAttribute("anchor", anchor);
        link.setAttribute("href", topicId + ".xml");
        if (nullable)
            link.setAttribute("nullable", "true");
        if (text != null && !text.isEmpty())
            link.appendChild(doc.createTextNode(text));
        return link;
    }

    static Document createTopic(String topicId, String topicTitle) {
        Document doc = createXmlDocument();
        Comment comment = doc.createComment("This topic was generated automatically with the Documentation Generator plugin.");
        Element rootElement = doc.createElement("topic");
        rootElement.setAttribute("xsi:noNamespaceSchemaLocation",
                "https://resources.jetbrains.com/writerside/1.0/topic.v2.xsd");
        rootElement.setAttribute("xmlns:xsi",
                "http://www.w3.org/2001/XMLSchema-instance");
        rootElement.setAttribute("id", topicId);
        rootElement.setAttribute("title", topicTitle);
        rootElement.appendChild(comment);
        doc.appendChild(rootElement);
        return doc;
    }

    static Document createXmlDocument() {
        try {
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("Cannot create an XML document builder", e);
        }
    }

    static void saveXmlDocumentToFile(Document doc, Path path) {
        try {
            Files.createDirectories(path.getParent());
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            transformer.transform(new DOMSource(doc), new StreamResult(path.toFile()));
            LOG.info("XML file generated at " + path);
        } catch (IOException | TransformerException e) {
            LOG.error("Cannot save " + path, e);
        }
    }

    static void saveTopicToFile(Document topic, String... subfolders) {
        Path folder = StardustUtil.getDocRoot().resolve("topics").resolve("Generated");
        for (String subfolder : subfolders) {
            folder = folder.resolve(subfolder);
        }
        saveXmlDocumentToFile(topic, folder.resolve(topic.getDocumentElement().getAttribute("id") + ".topic"));
    }
}
