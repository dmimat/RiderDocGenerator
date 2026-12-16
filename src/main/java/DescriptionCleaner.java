import org.jetbrains.annotations.NotNull;

/**
 * Converts the HTML of an inspection description into Writerside-flavoured markup,
 * which is then parsed by jsoup (so the result doesn't have to be well-formed XML).
 */
final class DescriptionCleaner {

    private DescriptionCleaner() {
    }

    static @NotNull String clean(@NotNull String rawDescription) {
        // Control characters are illegal in XML 1.0 and would make saving the whole topic fail.
        String description = rawDescription.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "").trim();
        if (!description.startsWith("<")) {
            return "<body>" + description + "</body>";
        }
        // Order matters: e.g. <b> must be stripped before <strong> is converted to <b>.
        description = description.replace("<br>", "<br/>");
        description = description.replace("<ul>", "<list>");
        description = description.replace("<ol>", "<list type=\"decimal\">");
        description = description.replace("</ul>", "</list>");
        description = description.replace("</ol>", "</list>");
        description = description.replace("<p id=\"footer\">", "<p>");
        description = description.replace("<p/>", "");
        // Escape '&' unless it already starts an entity such as &amp; &nbsp; &#160; &#x2026;
        description = description.replaceAll("&(?!(?:\\w+|#\\d+|#x\\p{XDigit}+);)", "&amp;");
        description = description.replaceAll("<pre>\\s*<code>", "<code style=\"block\">");
        description = description.replaceAll("</code>\\s*</pre>", "</code>");
        description = description.replace("<pre>", "<code style=\"block\">");
        description = description.replace("</pre>", "</code>");
        description = description.replace("<b>", "");
        description = description.replace("<div>", "");
        description = description.replace("</b>", "");
        description = description.replace("</div>", "");
        // Lazy quantifiers: a greedy ".*" would swallow everything between the first and the last tag on a line.
        description = description.replaceAll("<font color=\"[^\"]*\">(.*?)</font>", "$1");
        description = description.replaceAll("<span style=\"[^\"]*\">(.*?)</span>", "$1");
        description = description.replaceAll("<strong>(.*?)</strong>", "<b>$1</b>");
        description = description.replaceAll("<small>(.*?)</small>", "<emphasis>$1</emphasis>");
        description = description.replaceAll("<em>(.*?)</em>", "<control>$1</control>");
        description = description.replaceAll("<tt>(.*?)</tt>", "<code>$1</code>");
        return description;
    }
}
