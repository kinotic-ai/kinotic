package org.kinotic.idl.internal.directory;

import org.kinotic.idl.api.annotations.McpTool;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.StandardLocation;
import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Annotation processor that extracts method Javadoc at compile time into a resource under
 * {@link #DOCS_RESOURCE_DIRECTORY}, one {@code methodName=description} line per documented method and one
 * {@code methodName.parameterIndex=description} line per parameter its {@code @param} tags document.
 * A method's description is the Javadoc main description, a parameter's the text of its tag, each with inline
 * tags resolved and HTML stripped. {@code DefaultSchemaService} reads these resources to describe the arguments
 * of service functions, and MCP tools whose {@link McpTool} declares no description.
 * Created by Navíd Mitchell 🤪 on 7/27/26.
 */
public class McpToolDocProcessor extends AbstractProcessor {

    /**
     * Classpath directory holding one {@code <binary-name>.properties} resource per extracted type.
     */
    public static final String DOCS_RESOURCE_DIRECTORY = "META-INF/kinotic/docs/";

    // a parameter's tag; a type parameter's, @param <T>, names no argument and does not match
    private static final Pattern PARAM_TAG = Pattern.compile("@param\\s+(\\w+)\\s*(.*)");
    private static final Pattern INLINE_TAG = Pattern.compile("\\{@(\\w+)(?:\\s+([^}]*))?}");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");

    /**
     * @param parameterIndex the parameter's zero based position, which every declaration of the function shares,
     *                       whatever name each gives the parameter
     * @return the key a type's resource holds the description of a function's parameter under
     */
    static String parameterKey(String functionName, int parameterIndex) {
        return functionName + "." + parameterIndex;
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of("*");
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getRootElements()) {
            if (element instanceof TypeElement typeElement) {
                try {
                    processType(typeElement);
                } catch (Exception e) {
                    // extraction is best effort; a failed type falls back to name-derived descriptions
                    processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING,
                                                             "Failed to extract Javadoc descriptions: " + e, typeElement);
                }
            }
        }
        return false;
    }

    private void processType(TypeElement typeElement) throws IOException {
        // every documented interface is captured, because a generic base (e.g. CrudService) cannot know at
        // its own compile time that a subtype will later be swept; classes matter only as @McpTool overrides
        boolean isInterface = typeElement.getKind() == ElementKind.INTERFACE;
        Map<String, String> docs = new TreeMap<>();
        for (Element enclosed : typeElement.getEnclosedElements()) {
            if (enclosed.getKind() == ElementKind.METHOD
                    && (isInterface || enclosed.getAnnotation(McpTool.class) != null)) {
                String docComment = processingEnv.getElementUtils().getDocComment(enclosed);
                if (docComment != null) {
                    // descriptions are looked up by function name, which is all a caller addresses
                    collectDescriptions((ExecutableElement) enclosed, docComment, docs);
                }
            }
        }
        if (!docs.isEmpty()) {
            write(typeElement, docs);
        }
    }

    /**
     * Adds the descriptions a Javadoc comment gives: the text before its first block tag under
     * the function's name, and the text of each {@code @param} tag under {@link #parameterKey}.
     */
    private static void collectDescriptions(ExecutableElement function, String docComment, Map<String, String> docs) {
        String functionName = function.getSimpleName().toString();
        List<String> parameterNames = function.getParameters()
                                              .stream()
                                              .map(parameter -> parameter.getSimpleName().toString())
                                              .toList();
        String key = functionName;
        StringBuilder text = new StringBuilder();
        for (String line : docComment.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("@")) {
                putDescription(key, text, docs);
                text.setLength(0);
                Matcher param = PARAM_TAG.matcher(trimmed);
                if (param.matches() && parameterNames.contains(param.group(1))) {
                    key = parameterKey(functionName, parameterNames.indexOf(param.group(1)));
                    text.append(param.group(2)).append(' ');
                } else {
                    key = null;
                }
            } else {
                text.append(trimmed).append(' ');
            }
        }
        putDescription(key, text, docs);
    }

    // the text of a tag that describes neither the function nor a parameter has no key
    private static void putDescription(String key, CharSequence text, Map<String, String> docs) {
        if (key != null) {
            String description = plainText(text.toString());
            if (!description.isEmpty()) {
                docs.put(key, description);
            }
        }
    }

    /**
     * Returns Javadoc text with inline tags resolved to their content, HTML removed, and whitespace collapsed.
     */
    private static String plainText(String javadoc) {
        String ret = resolveInlineTags(javadoc);
        ret = HTML_TAG.matcher(ret).replaceAll(" ");
        ret = ret.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ");
        return ret.replaceAll("\\s+", " ").trim();
    }

    private static String resolveInlineTags(String text) {
        Matcher matcher = INLINE_TAG.matcher(text);
        StringBuilder ret = new StringBuilder();
        while (matcher.find()) {
            String tag = matcher.group(1);
            String content = matcher.group(2) == null ? "" : matcher.group(2).trim();
            String replacement;
            if (tag.equals("link") || tag.equals("linkplain")) {
                replacement = linkText(content);
            } else if (tag.equals("code") || tag.equals("literal") || tag.equals("value")) {
                replacement = content;
            } else {
                // inheritDoc, docRoot, and unknown tags carry no readable text
                replacement = "";
            }
            matcher.appendReplacement(ret, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(ret);
        return ret.toString();
    }

    // "package.Class#member label" -> "label"; "package.Class#member" -> "member"; "package.Class" -> "Class"
    private static String linkText(String content) {
        String ret;
        int labelStart = content.indexOf(' ');
        if (labelStart >= 0) {
            ret = content.substring(labelStart + 1);
        } else {
            String reference = content;
            int member = reference.indexOf('#');
            if (member >= 0) {
                ret = reference.substring(member + 1);
            } else {
                ret = reference.substring(reference.lastIndexOf('.') + 1);
            }
        }
        return ret;
    }

    private void write(TypeElement typeElement, Map<String, String> docs) throws IOException {
        String binaryName = processingEnv.getElementUtils().getBinaryName(typeElement).toString();
        // written by hand instead of Properties.store, whose timestamp comment breaks reproducible jars
        try (Writer writer = processingEnv.getFiler()
                                          .createResource(StandardLocation.CLASS_OUTPUT,
                                                          "",
                                                          DOCS_RESOURCE_DIRECTORY + binaryName + ".properties",
                                                          typeElement)
                                          .openWriter()) {
            for (Map.Entry<String, String> doc : docs.entrySet()) {
                writer.write(doc.getKey());
                writer.write('=');
                writer.write(doc.getValue().replace("\\", "\\\\"));
                writer.write('\n');
            }
        }
    }

}
