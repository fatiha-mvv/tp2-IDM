package xmi.parser;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class XMItoSVG {

    private static final String XMI_FILE = "model/processus.xmi";
    private static final String SVG_OUTPUT_DIR = "svg_generated";
    private static final String SVG_FILE = SVG_OUTPUT_DIR + "/processus.svg";

    public static void main(String[] args) {
        System.out.println("Starting XMI to SVG transformation...");

        try {
            // Step 1: Parse XMI using DOM
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new File(XMI_FILE));
            document.getDocumentElement().normalize();

            Element root = document.getDocumentElement();
            NodeList activityNodes = root.getElementsByTagName("activites");
            Element startNode = (Element) root.getElementsByTagName("debut").item(0);
            Element endNode = (Element) root.getElementsByTagName("fin").item(0);

            if (startNode == null || endNode == null) {
                System.err.println("Error: 'debut' or 'fin' element not found in XMI!");
                return;
            }

            // Step 2: Map activities by their XMI ID
            Map<String, Element> activityById = new HashMap<>();
            for (int i = 0; i < activityNodes.getLength(); i++) {
                Element activity = (Element) activityNodes.item(i);
                String id = "@activites." + i;
                activityById.put(id, activity);
            }

            // Step 3: Build execution sequence from 'debut' → 'suivante'
            List<String> sequence = new ArrayList<>();
            sequence.add("Start");

            String currentId = startNode.getAttribute("reference").replace("//", "");
            while (currentId != null && activityById.containsKey(currentId)) {
                sequence.add(currentId);
                Element current = activityById.get(currentId);
                String nextRef = current.getAttribute("suivante");
                currentId = (nextRef != null && !nextRef.isEmpty()) ? nextRef.replace("//", "") : null;
            }
            sequence.add("End");

            // Step 4: Generate SVG diagram
            StringBuilder svg = new StringBuilder();
            svg.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            svg.append("<svg width=\"1400\" height=\"320\" xmlns=\"http://www.w3.org/2000/svg\" style=\"background:#f8f9fa\">\n");
            svg.append("  <defs>\n");
            svg.append("    <marker id=\"arrowhead\" markerWidth=\"12\" markerHeight=\"12\" refX=\"10\" refY=\"3.5\" orient=\"auto\" markerUnits=\"strokeWidth\">\n");
            svg.append("      <path d=\"M0,0 L0,7 L10,3.5 z\" fill=\"#2c3e50\"/>\n");
            svg.append("    </marker>\n");
            svg.append("  </defs>\n");

            int xPos = 100;
            int yPos = 160;
            int nodeSpacing = 210;

            for (int i = 0; i < sequence.size(); i++) {
                String nodeId = sequence.get(i);
                String label = nodeId;
                String fillColor = "#ffffff";
                boolean isCircle = false;

                if ("Start".equals(nodeId)) {
                    label = "Start";
                    fillColor = "#1abc9c"; // Teal
                    isCircle = true;
                } else if ("End".equals(nodeId)) {
                    label = "End";
                    fillColor = "#e74c3c"; // Red
                    isCircle = true;
                } else {
                    Element activity = activityById.get(nodeId);
                    label = activity.getAttribute("nom");
                    fillColor = "#f1c40f"; // Yellow
                }

                // Draw node
                if (isCircle) {
                    svg.append(String.format("  <circle cx=\"%d\" cy=\"%d\" r=\"42\" fill=\"%s\" stroke=\"#2c3e50\" stroke-width=\"3\"/>\n", xPos, yPos, fillColor));
                    svg.append(String.format("  <text x=\"%d\" y=\"%d\" font-family=\"Arial, sans-serif\" font-size=\"16\" font-weight=\"bold\" text-anchor=\"middle\" fill=\"white\">%s</text>\n", xPos, yPos + 6, label));
                } else {
                    int rectX = xPos - 70;
                    int rectY = yPos - 35;
                    svg.append(String.format("  <rect x=\"%d\" y=\"%d\" width=\"140\" height=\"70\" rx=\"16\" fill=\"%s\" stroke=\"#2c3e50\" stroke-width=\"3\"/>\n", rectX, rectY, fillColor));
                    svg.append(String.format("  <text x=\"%d\" y=\"%d\" font-family=\"Arial, sans-serif\" font-size=\"16\" font-weight=\"bold\" text-anchor=\"middle\" fill=\"#2c3e50\">%s</text>\n", xPos, yPos + 6, label));
                }

                // Draw curved arrow to next node
                if (i < sequence.size() - 1) {
                    int nextX = xPos + nodeSpacing;
                    int startX = isCircle ? xPos + 42 : xPos + 70;
                    int endX = nextX - (sequence.get(i + 1).equals("Start") || sequence.get(i + 1).equals("End") ? 42 : 70);
                    svg.append(String.format("  <path d=\"M%d,%d Q%d,%d %d,%d\" stroke=\"#2c3e50\" stroke-width=\"3\" fill=\"none\" marker-end=\"url(#arrowhead)\"/>\n",
                            startX, yPos, (xPos + nextX) / 2, yPos - 55, endX, yPos));
                }

                xPos += nodeSpacing;
            }

            svg.append("</svg>\n");

            // Step 5: Save SVG to 'svg_generated' folder
            File outputDir = new File(SVG_OUTPUT_DIR);
            if (!outputDir.exists()) {
                outputDir.mkdirs();
            }

            try (FileWriter writer = new FileWriter(SVG_FILE)) {
                writer.write(svg.toString());
            }

            System.out.println("SVG successfully generated: " + SVG_FILE);
            System.out.println("Open it in any browser to view the process diagram.");

        } catch (ParserConfigurationException | SAXException | IOException e) {
            System.err.println("Error during XMI parsing or SVG generation:");
            e.printStackTrace();
        }
    }
}