package compliancetool;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public final class SpreadsheetRows {

    private static final int MAX_FILE_BYTES = 25 * 1024 * 1024;

    private SpreadsheetRows() {
    }

    public static List<List<String>> read(Path path) throws IOException {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return readCsv(path);
        }
        if (name.endsWith(".xlsx")) {
            return readXlsx(path);
        }
        throw new IOException("Choose a CSV or Excel .xlsx file.");
    }

    private static List<List<String>> readCsv(Path path) throws IOException {
        if (Files.size(path) > MAX_FILE_BYTES) {
            throw new IOException("The spreadsheet is larger than 25 MB.");
        }
        String content = Files.readString(path, StandardCharsets.UTF_8);
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        boolean afterQuote = false;
        char delimiter = detectDelimiter(content);
        for (int index = 0; index < content.length(); index++) {
            char current = content.charAt(index);
            if (quoted) {
                if (current == '"') {
                    if (index + 1 < content.length() && content.charAt(index + 1) == '"') {
                        cell.append('"');
                        index++;
                    } else {
                        quoted = false;
                        afterQuote = true;
                    }
                } else {
                    cell.append(current);
                }
            } else if (current == '"' && cell.isEmpty() && !afterQuote) {
                quoted = true;
            } else if (current == delimiter) {
                row.add(cell.toString());
                cell.setLength(0);
                afterQuote = false;
            } else if (current == '\n' || current == '\r') {
                if (current == '\r' && index + 1 < content.length()
                        && content.charAt(index + 1) == '\n') {
                    index++;
                }
                row.add(cell.toString());
                cell.setLength(0);
                addNonEmptyRow(rows, row);
                row = new ArrayList<>();
                afterQuote = false;
            } else {
                if (afterQuote && !Character.isWhitespace(current)) {
                    throw new IOException("Unexpected character after a quoted CSV field.");
                }
                if (!afterQuote) {
                    cell.append(current);
                }
            }
        }
        if (quoted) {
            throw new IOException("The CSV file contains an unclosed quoted field.");
        }
        if (!row.isEmpty() || !cell.isEmpty()) {
            row.add(cell.toString());
            addNonEmptyRow(rows, row);
        }
        return rows;
    }

    private static List<List<String>> readXlsx(Path path) throws IOException {
        if (Files.size(path) > MAX_FILE_BYTES) {
            throw new IOException("The spreadsheet is larger than 25 MB.");
        }
        try (ZipFile zip = new ZipFile(path.toFile())) {
            List<String> sharedStrings = readSharedStrings(zip);
            ZipEntry sheet = zip.getEntry("xl/worksheets/sheet1.xml");
            if (sheet == null) {
                throw new IOException("The Excel workbook does not contain a first worksheet.");
            }
            Document document = parseXml(readEntry(zip, sheet));
            NodeList rowNodes = document.getElementsByTagNameNS("*", "row");
            List<List<String>> rows = new ArrayList<>();
            for (int rowIndex = 0; rowIndex < rowNodes.getLength(); rowIndex++) {
                Element rowElement = (Element) rowNodes.item(rowIndex);
                List<String> row = new ArrayList<>();
                NodeList cells = rowElement.getElementsByTagNameNS("*", "c");
                for (int cellIndex = 0; cellIndex < cells.getLength(); cellIndex++) {
                    Element cell = (Element) cells.item(cellIndex);
                    int column = columnIndex(cell.getAttribute("r"));
                    while (row.size() <= column) {
                        row.add("");
                    }
                    String value = cellValue(cell, sharedStrings);
                    row.set(column, value);
                }
                addNonEmptyRow(rows, row);
            }
            return rows;
        } catch (javax.xml.parsers.ParserConfigurationException
                | org.xml.sax.SAXException exception) {
            throw new IOException("Could not read the Excel workbook.", exception);
        }
    }

    private static List<String> readSharedStrings(ZipFile zip) throws IOException,
            javax.xml.parsers.ParserConfigurationException, org.xml.sax.SAXException {
        ZipEntry entry = zip.getEntry("xl/sharedStrings.xml");
        if (entry == null) {
            return List.of();
        }
        Document document = parseXml(readEntry(zip, entry));
        NodeList items = document.getElementsByTagNameNS("*", "si");
        List<String> values = new ArrayList<>(items.getLength());
        for (int index = 0; index < items.getLength(); index++) {
            NodeList textNodes = ((Element) items.item(index)).getElementsByTagNameNS("*", "t");
            StringBuilder value = new StringBuilder();
            for (int textIndex = 0; textIndex < textNodes.getLength(); textIndex++) {
                value.append(textNodes.item(textIndex).getTextContent());
            }
            values.add(value.toString());
        }
        return values;
    }

    private static Document parseXml(byte[] bytes) throws IOException,
            javax.xml.parsers.ParserConfigurationException, org.xml.sax.SAXException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
    }

    private static byte[] readEntry(ZipFile zip, ZipEntry entry) throws IOException {
        if (entry.getSize() > MAX_FILE_BYTES) {
            throw new IOException("An Excel workbook component is larger than 25 MB.");
        }
        try (InputStream input = zip.getInputStream(entry);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            for (int read; (read = input.read(buffer)) != -1;) {
                total += read;
                if (total > MAX_FILE_BYTES) {
                    throw new IOException("An Excel workbook component is larger than 25 MB.");
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private static String cellValue(Element cell, List<String> sharedStrings) throws IOException {
        String type = cell.getAttribute("t");
        if (type.equals("inlineStr")) {
            NodeList text = cell.getElementsByTagNameNS("*", "t");
            return text.getLength() == 0 ? "" : text.item(0).getTextContent();
        }
        NodeList values = cell.getElementsByTagNameNS("*", "v");
        if (values.getLength() == 0) {
            return "";
        }
        String value = values.item(0).getTextContent();
        if (type.equals("s")) {
            try {
                return sharedStrings.get(Integer.parseInt(value));
            } catch (IndexOutOfBoundsException | NumberFormatException exception) {
                throw new IOException("The Excel workbook contains an invalid shared-string reference.", exception);
            }
        }
        return value;
    }

    private static int columnIndex(String cellReference) throws IOException {
        int column = 0;
        int characters = 0;
        for (int index = 0; index < cellReference.length(); index++) {
            char current = Character.toUpperCase(cellReference.charAt(index));
            if (current < 'A' || current > 'Z') {
                break;
            }
            column = column * 26 + current - 'A' + 1;
            characters++;
        }
        if (characters == 0) {
            throw new IOException("The Excel workbook contains an invalid cell reference.");
        }
        return column - 1;
    }

    private static char detectDelimiter(String content) {
        int commas = 0;
        int semicolons = 0;
        int tabs = 0;
        for (int index = 0; index < content.length() && content.charAt(index) != '\n'
                && content.charAt(index) != '\r'; index++) {
            if (content.charAt(index) == ',') {
                commas++;
            } else if (content.charAt(index) == ';') {
                semicolons++;
            } else if (content.charAt(index) == '\t') {
                tabs++;
            }
        }
        return tabs > commas && tabs > semicolons ? '\t'
                : semicolons > commas ? ';' : ',';
    }

    private static void addNonEmptyRow(List<List<String>> rows, List<String> row) {
        if (row.stream().anyMatch(value -> !value.isBlank())) {
            rows.add(List.copyOf(row));
        }
    }
}
