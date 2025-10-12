package com.ipter.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ipter.dto.ContainerExtractionResultDTO;
import com.ipter.dto.GeminiRequestDTO;
import com.ipter.dto.GeminiResponseDTO;
import com.ipter.dto.OCRResultDTO;
import com.ipter.util.ImageProcessingUtil;

/**
 * Service for integrating with Google Gemini API
 * Handles container number extraction from images using Gemini 2.0 Flash model
 */
@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final ObjectMapper objectMapper;

    public GeminiService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Extract container numbers from image using Gemini API
     */
    public OCRResultDTO extractContainerNumbers(byte[] imageBytes, String filename, String mimeType) {
        return extractContainerNumbers(imageBytes, filename, mimeType, null);
    }

    /**
     * Extract container numbers from image using Gemini API with optional example number
     */
    public OCRResultDTO extractContainerNumbers(byte[] imageBytes, String filename, String mimeType, String exampleNumber) {
        try {
            logger.info("Starting container extraction for image: {} with example: {}", filename, exampleNumber);

            // Validate and normalize MIME type
            String geminiMimeType = ImageProcessingUtil.getGeminiCompatibleMimeType(mimeType);

            // Encode image to base64
            String base64Image = Base64.encodeBase64String(imageBytes);

            // Create Gemini request with example number
            GeminiRequestDTO request = createGeminiImageRequest(base64Image, geminiMimeType, exampleNumber);

            // Call Gemini API
            GeminiResponseDTO response = callGeminiAPI(request);

            // Process response and extract container numbers
            return processGeminiResponse(response, filename);

        } catch (Exception e) {
            logger.error("Error extracting container numbers from {}: {}", filename, e.getMessage());
            return createErrorResult(filename, "Container extraction failed: " + e.getMessage());
        }
    }

    /**
     * Extract container numbers directly from a PDF using Gemini API
     */
    public OCRResultDTO extractContainerNumbersFromPdf(byte[] pdfBytes, String filename) {
        return extractContainerNumbersFromPdf(pdfBytes, filename, null);
    }

    /**
     * Extract container numbers directly from a PDF using Gemini API with optional example number
     */
    public OCRResultDTO extractContainerNumbersFromPdf(byte[] pdfBytes, String filename, String exampleNumber) {
        try {
            logger.info("Starting container extraction for PDF: {} with example: {}", filename, exampleNumber);

            // Create Gemini request for PDF with example number
            GeminiRequestDTO request = createGeminiPdfRequest(pdfBytes, exampleNumber);

            // Call Gemini API
            GeminiResponseDTO response = callGeminiAPI(request);

            // Process response and extract container numbers
            return processGeminiPdfResponse(response, filename);

        } catch (Exception e) {
            logger.error("Error extracting container numbers from PDF {}: {}", filename, e.getMessage());
            return createErrorResult(filename, "PDF extraction failed: " + e.getMessage());
        }
    }

    /**
     * Create Gemini API request for image content
     */
    private GeminiRequestDTO createGeminiImageRequest(String base64Image, String mimeType) {
        return createGeminiImageRequest(base64Image, mimeType, null);
    }

    /**
     * Create Gemini API request for image content with optional example number
     */
    private GeminiRequestDTO createGeminiImageRequest(String base64Image, String mimeType, String exampleNumber) {
        String prompt = createContainerExtractionPrompt(exampleNumber);

        GeminiRequestDTO.Part textPart = new GeminiRequestDTO.Part(prompt);
        GeminiRequestDTO.InlineData inlineData = new GeminiRequestDTO.InlineData(mimeType, base64Image);
        GeminiRequestDTO.Part imagePart = new GeminiRequestDTO.Part(inlineData);

        GeminiRequestDTO.ContentPart content = new GeminiRequestDTO.ContentPart(
            Arrays.asList(textPart, imagePart)
        );

        GeminiRequestDTO request = new GeminiRequestDTO(Arrays.asList(content));

        GeminiRequestDTO.GenerationConfig config = new GeminiRequestDTO.GenerationConfig();
        config.setTemperature(0.1);
        config.setMaxOutputTokens(8192); // Increased from 2048 to handle large grid responses with many containers
        config.setResponseMimeType("application/json");
        request.setGenerationConfig(config);

        request.setSafetySettings(createSafetySettings());
        return request;
    }

    /**
     * Create Gemini API request for PDF content
     */
    private GeminiRequestDTO createGeminiPdfRequest(byte[] pdfBytes) {
        return createGeminiPdfRequest(pdfBytes, null);
    }

    /**
     * Create Gemini API request for PDF content with optional example number
     */
    private GeminiRequestDTO createGeminiPdfRequest(byte[] pdfBytes, String exampleNumber) {
        String prompt = createPdfExtractionPrompt(exampleNumber);

        GeminiRequestDTO.Part textPart = new GeminiRequestDTO.Part(prompt);

        // Encode PDF to base64 (fallback inline)
        String base64Pdf = Base64.encodeBase64String(pdfBytes);
        GeminiRequestDTO.InlineData inlineData = new GeminiRequestDTO.InlineData("application/pdf", base64Pdf);
        GeminiRequestDTO.Part pdfPart = new GeminiRequestDTO.Part(inlineData);

        GeminiRequestDTO.ContentPart content = new GeminiRequestDTO.ContentPart(
            Arrays.asList(textPart, pdfPart)
        );

        GeminiRequestDTO request = new GeminiRequestDTO(Arrays.asList(content));

        GeminiRequestDTO.GenerationConfig config = new GeminiRequestDTO.GenerationConfig();
        config.setTemperature(0.1);
        config.setMaxOutputTokens(32768); // Increased for Gemini 2.5 Flash to handle large PDFs with 200+ serials
        config.setResponseMimeType("application/json");
        request.setGenerationConfig(config);

        request.setSafetySettings(createSafetySettings());
        return request;
    }

    /**
     * Prompt specialized for PDF container extraction as a flat list
     */
    private String createPdfExtractionPrompt() {
        return createPdfExtractionPrompt(null);
    }

    /**
     * Prompt specialized for PDF container extraction as a flat list with optional example
     */
    private String createPdfExtractionPrompt(String exampleNumber) {
    StringBuilder prompt = new StringBuilder();
    prompt.append("""
        CRITICAL: Extract ONLY medication numbers/container numbers from clinical trial shipping documents.
        
        SPECIFIC TARGET SECTIONS - ONLY EXTRACT FROM:
        1. Sections explicitly labeled "Medication Numbers" 
        2. Tables with "Serial No." column headers
        3. Packing lists with medication number blocks
        4. "Container Number" columns in drug transfer forms
        
        MEDICATION NUMBER PATTERNS TO EXTRACT:
        - 6-digit numbers (like 529764, 248415)
        - 7-digit numbers (like 2412849, 2413064)  
        - 9-digit numbers with hyphens (like 153-057-286, 120-296-208)
        - Numbers in sequential ranges/patterns
        
        STRICT EXCLUSIONS - IGNORE THESE COMPLETELY:
        - Shipment references (12848591, 12666755)
        - Airway bill numbers (210161059W, 600X33914725)
        - Lot numbers (P228817-0020L001, E242681-0027L002)
        - Temperature logger IDs (72140325453, 9204203177)
        - Phone numbers, dates, weights, prices
        - Page numbers, document references
        - Protocol numbers (TAK-620-2004, 1305-0031)
        - Customer references (TAK6200204300002470)
        
        CONTEXT-AWARE EXTRACTION:
        """);

    if (exampleNumber != null && !exampleNumber.trim().isEmpty()) {
        prompt.append("Use this example pattern: ").append(exampleNumber.trim())
              .append(" - look for numbers with similar format and context\n");
    }

    prompt.append("""
        
        DOCUMENT STRUCTURE ANALYSIS:
        - In ALMAC packing lists: Look for "Medication Numbers" blocks with grids of numbers
        - In CTM Receipt Forms: Look for "Serial No." column in tables  
        - In Drug Transfer forms: Look for "Container Number" columns
        - In MSD packing slips: Look for "CID" blocks with sequential numbers
        
        EXTRACTION RULES:
        1. Only extract from medication-specific sections
        2. Look for numbers in organized blocks/grids/columns
        3. Extract sequential ranges as individual numbers
        4. Skip any numbers that appear in headers, footers, or reference sections
        5. Focus on bulk listings (10+ numbers in sequence)
        
        CONFIDENCE SCORING:
        - 95-99%: Clear medication numbers from labeled sections
        - 90-94%: Numbers from appropriate medication contexts
        - Below 90%: Any uncertainty about being medication numbers
        
        Return a JSON object with an array of items. Each item must include the container number and confidence percentage.
        
        Respond strictly in this JSON format:
        {
          "items": [
            { "number": "123456", "confidence": "95%" },
            { "number": "234567", "confidence": "96%" }
          ]
        }
        
        If no medication numbers are found, return: { "items": [] }
        
        CRITICAL: Only extract numbers that are clearly medication/container serial numbers from appropriate bulk listing sections.
    """);

    return prompt.toString();
}

    /**
     * Create the prompt for container number extraction
     */
    private String createContainerExtractionPrompt() {
        return createContainerExtractionPrompt(null);
    }

    /**
     * Create the prompt for container number extraction with optional example
     */
    private String createContainerExtractionPrompt(String exampleNumber) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("""
Title: Image Grid Serial Extraction (STRICT JSON)

Core Task
- Analyze the provided image of pharmaceutical products arranged in a grid.
- Your task is to detect the grid layout and extract the serial number for each container.
""");

        if (exampleNumber != null && !exampleNumber.trim().isEmpty()) {
            prompt.append("\nOptional Context\n- If provided, use this example to bias recognition toward the expected pattern: EXAMPLE_NUMBER: ")
                  .append(exampleNumber.trim())
                  .append("\n");
        }

        prompt.append("""

## 🎯 Grid Analysis (Do this first)
1) Scan the entire image top-to-bottom, left-to-right.
2) Count the exact number of physical rows and columns based on container positions (not text).
3) Maximum supported dimensions: up to 8 rows and up to 8 columns.
4) The count must reflect the physical layout you actually see.
5) Do not skip bottom or edge rows; include partially visible rows if clearly part of the grid.

## 🗺️ Row Numbering System (CRITICAL)
- row1 = TOP-MOST row of containers in the image
- row2 = SECOND row from the top
- row3 = THIRD row from the top
- Continue this pattern: row4, row5, etc.
- NEVER count from bottom-up. Always count from TOP to BOTTOM.
- The BOTTOM-MOST row gets the HIGHEST row number.

Report (in the output JSON):
- grid_structure.rows = total rows detected
- grid_structure.columns = total columns detected
- grid_structure.total_products = rows × columns

## 🔢 Serial Number Extraction
- For each visible position in the grid, attempt to extract the container’s serial number.
- Extract only six-to-eight digit numeric codes (digits only). Ignore text like brand names, units, dates, words like lot/batch, or anything non-numeric.
- Each container should have a unique serial. Do not duplicate the same serial across positions.
- If a serial number is unreadable or does not meet the numeric rule, omit that position from the row data (do not guess, do not fabricate, do not return “N/A”).

## 🗺️ Position Numbering Within Rows (CRITICAL)
- Within each row, position "1" = LEFT-MOST container
- position "2" = SECOND container from the left
- position "3" = THIRD container from the left
- Continue this pattern: "4", "5", etc.
- NEVER count from right-to-left. Always count from LEFT to RIGHT.

## ✅ Confidence Scoring (simple rubric)
- 95–100%: Perfectly clear, sharp, straight-on, high contrast
- 85–94%: Clear with minor imperfections (slight angle, mild blur/glare)
- 70–84%: Readable but noticeable issues (blur, lighting, partial occlusion)
- 50–69%: Barely readable, high uncertainty
- Below 50%: Omit the position (do not include in output)

Represent confidence as a percentage string with “%” (e.g., "87%").

## ✅ Consistency & Completeness Checks (before output)
- Ensure grid_structure.rows × grid_structure.columns == grid_structure.total_products.
- Ensure you include ALL rows: row1..rowN where N = grid_structure.rows.
- In each row, use only keys "1".."M" where M = grid_structure.columns.
- If you detect 4 rows (e.g., layouts like 4×5), you MUST include row4 even if some positions are omitted.
- Do not return identical confidence scores for all positions; vary them based on actual visual quality.


## 📄 Output Format (STRICT – JSON only)
- Output must be a single valid JSON object, no Markdown, no comments, no extra keys.
- Use exactly this structure:
  - grid_structure: { rows, columns, total_products }
  - row1, row2, … rowN objects (N = grid_structure.rows)
  - Within each row, positions are string keys "1"…"M" (M = grid_structure.columns)
  - Include only positions where a valid serial number was extracted

Example (for a 3×2 grid - 3 rows, 2 columns)
{
  "grid_structure": { "rows": 3, "columns": 2, "total_products": 6 },
  "row1": {
    "1": { "number": "123456", "confidence": "92%" },
    "2": { "number": "234567", "confidence": "89%" }
  },
  "row2": {
    "1": { "number": "345678", "confidence": "85%" },
    "2": { "number": "456789", "confidence": "78%" }
  },
  "row3": {
    "1": { "number": "567890", "confidence": "90%" },
    "2": { "number": "678901", "confidence": "88%" }
  }
}

VISUAL LAYOUT EXPLANATION:
For a 3×2 grid, the visual layout should be:
TOP ROW (row1):    [container 1:1] [container 1:2]
MIDDLE ROW (row2): [container 2:1] [container 2:2]
BOTTOM ROW (row3): [container 3:1] [container 3:2]

Strict Rules
- Return ONLY the JSON object described above.
- Do NOT wrap in code fences.
- Do NOT include commentary, explanations, or extra fields.
- Do NOT fabricate numbers.
- Omit positions you cannot read with at least 50% confidence.
""");

        return prompt.toString();
    }

    /**
     * Helper method to identify missing row names for validation
     */
    private String getMissingRowNames(int expectedRows, Set<String> actualRowNames) {
        List<String> missing = new ArrayList<>();
        for (int i = 1; i <= expectedRows; i++) {
            String rowName = "row" + i;
            if (!actualRowNames.contains(rowName)) {
                missing.add(rowName);
            }
        }
        return String.join(", ", missing);
    }

    /**
     * Create safety settings for Gemini API
     */
    private List<GeminiRequestDTO.SafetySetting> createSafetySettings() {
        return Arrays.asList(
            new GeminiRequestDTO.SafetySetting("HARM_CATEGORY_HARASSMENT", "BLOCK_MEDIUM_AND_ABOVE"),
            new GeminiRequestDTO.SafetySetting("HARM_CATEGORY_HATE_SPEECH", "BLOCK_MEDIUM_AND_ABOVE"),
            new GeminiRequestDTO.SafetySetting("HARM_CATEGORY_SEXUALLY_EXPLICIT", "BLOCK_MEDIUM_AND_ABOVE"),
            new GeminiRequestDTO.SafetySetting("HARM_CATEGORY_DANGEROUS_CONTENT", "BLOCK_MEDIUM_AND_ABOVE")
        );
    }

    /**
     * Call Gemini API using WebClient to better handle large JSON responses
     */
    private GeminiResponseDTO callGeminiAPI(GeminiRequestDTO request) throws Exception {
        try {
            String url = apiUrl + "?key=" + apiKey;

            org.springframework.web.reactive.function.client.WebClient webClient =
                org.springframework.web.reactive.function.client.WebClient.builder()
                    .codecs(cfg -> cfg.defaultCodecs().maxInMemorySize(100 * 1024 * 1024)) // 100MB
                    .build();

            return webClient.post()
                .uri(url)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), resp -> resp.bodyToMono(String.class)
                    .map(body -> new RuntimeException("Gemini API returned error: " + resp.statusCode() + " - " + body)))
                .bodyToMono(GeminiResponseDTO.class)
                .block();
        } catch (Exception e) {
            logger.error("Failed to call Gemini API: {}", e.getMessage());
            throw new RuntimeException("Gemini API call failed", e);
        }
    }

    /**
     * Process Gemini response and convert to OCRResultDTO
     */
    private OCRResultDTO processGeminiResponse(GeminiResponseDTO response, String filename) {
        try {
            if (response.getCandidates() == null || response.getCandidates().isEmpty()) {
                return createErrorResult(filename, "No response candidates from Gemini API");
            }

            GeminiResponseDTO.Candidate candidate = response.getCandidates().get(0);
            if (candidate.getContent() == null || candidate.getContent().getParts() == null ||
                candidate.getContent().getParts().isEmpty()) {
                return createErrorResult(filename, "No content in Gemini API response");
            }

            StringBuilder sb = new StringBuilder();
            if (candidate.getContent() != null && candidate.getContent().getParts() != null) {
                for (GeminiResponseDTO.Part part : candidate.getContent().getParts()) {
                    String t = part.getText();
                    if (t != null) sb.append(t);
                }
            }
            String jsonResponse = sb.toString();
            logger.info("Gemini API response length: {}", jsonResponse.length());
            logger.info("Raw Gemini response: {}", jsonResponse);

            // Parse the structured JSON response
            ContainerExtractionResultDTO extractionResult = parseContainerExtractionResult(jsonResponse);

            // Convert to OCRResultDTO
            return convertToOCRResult(extractionResult, filename, response);

        } catch (Exception e) {
            logger.error("Error processing Gemini response: {}", e.getMessage());
            return createErrorResult(filename, "Failed to process Gemini response: " + e.getMessage());
        }
    }

    /**
     * Parse container extraction result from JSON (image flow - rows/columns)
     */
    private ContainerExtractionResultDTO parseContainerExtractionResult(String jsonResponse) throws JsonProcessingException {
        String cleanJson = jsonResponse.trim();
        if (cleanJson.startsWith("```json")) cleanJson = cleanJson.substring(7);
        if (cleanJson.endsWith("```")) cleanJson = cleanJson.substring(0, cleanJson.length() - 3);
        cleanJson = cleanJson.trim();
        return parseGeminiJsonResponse(cleanJson);
    }

    /**
     * Parse Gemini's JSON response (rows/columns structure for images)
     */
    @SuppressWarnings("unchecked")
    private ContainerExtractionResultDTO parseGeminiJsonResponse(String jsonResponse) throws JsonProcessingException {
        try {
            Map<String, Object> jsonMap = objectMapper.readValue(jsonResponse, Map.class);
            ContainerExtractionResultDTO result = new ContainerExtractionResultDTO();
            Map<String, ContainerExtractionResultDTO.RowData> rows = new HashMap<>();

            // Extract and store grid structure information
            if (jsonMap.containsKey("grid_structure")) {
                Map<String, Object> gridStructure = (Map<String, Object>) jsonMap.get("grid_structure");
                logger.info("Grid structure detected: rows={}, columns={}, total_products={}",
                    gridStructure.get("rows"), gridStructure.get("columns"), gridStructure.get("total_products"));

                // Store grid structure in result for later use
                result.setGridStructure(gridStructure);
            }

            for (Map.Entry<String, Object> rowEntry : jsonMap.entrySet()) {
                String rowKey = rowEntry.getKey();
                if (rowKey.startsWith("row") && rowEntry.getValue() instanceof Map) {
                    Map<String, Object> rowMap = (Map<String, Object>) rowEntry.getValue();
                    ContainerExtractionResultDTO.RowData rowData = new ContainerExtractionResultDTO.RowData();

                    for (Map.Entry<String, Object> posEntry : rowMap.entrySet()) {
                        String posKey = posEntry.getKey();
                        Object posValue = posEntry.getValue();

                        try {
                            int position = Integer.parseInt(posKey);
                            // Increased from 5 to 8 to support larger grids
                            if (position >= 1 && position <= 8) {
                                String containerNumber = null;
                                String confidence = "75%"; // More realistic default instead of 95%

                                // Handle new format: {"number": "ABC123", "confidence": "87%"}
                                if (posValue instanceof Map) {
                                    Map<String, Object> posMap = (Map<String, Object>) posValue;
                                    Object numberObj = posMap.get("number");
                                    Object confObj = posMap.get("confidence");

                                    if (numberObj != null) {
                                        containerNumber = String.valueOf(numberObj).trim();
                                    }
                                    if (confObj != null) {
                                        confidence = String.valueOf(confObj);
                                    }
                                }
                                // Handle legacy format: direct string value
                                else if (posValue != null) {
                                    String value = String.valueOf(posValue);
                                    if (!value.trim().isEmpty() && !value.equals("null") && !value.equals("N/A")) {
                                        containerNumber = value.trim();
                                        // For legacy format, look for row-level confidence
                                        if (rowMap.containsKey("confidence")) {
                                            confidence = String.valueOf(rowMap.get("confidence"));
                                        }
                                    }
                                }

                                // Only add if we have a valid container number
                                if (containerNumber != null && !containerNumber.isEmpty()) {
                                    rowData.setEntry(position, containerNumber, confidence);
                                    logger.debug("Extracted container: {} at position {} with confidence {}",
                                        containerNumber, position, confidence);
                                }
                            }
                        } catch (NumberFormatException ignored) {
                            // Skip non-numeric keys (like "confidence" at row level)
                        }
                    }

                    // Only add row if it has at least one container
                    boolean hasContainers = false;
                    for (int i = 1; i <= 8; i++) { // Increased from 5 to 8
                        if (rowData.getEntry(i) != null && rowData.getEntry(i).getContainerNumber() != null) {
                            hasContainers = true;
                            break;
                        }
                    }

                    if (hasContainers) {
                        rows.put(rowKey, rowData);
                    }
                }
            }

            result.setRows(rows);

            // Validation: Check for missing rows based on grid structure
            if (result.getGridStructure() != null) {
                Map<String, Object> gridStructure = result.getGridStructure();
                Object rowsObj = gridStructure.get("rows");
                if (rowsObj != null) {
                    int expectedRows = Integer.valueOf(rowsObj.toString());
                    int actualRows = rows.size();

                    if (actualRows < expectedRows) {
                        logger.warn("MISSING ROWS DETECTED: Expected {} rows but only found {} rows. This indicates incomplete extraction!",
                                   expectedRows, actualRows);
                        logger.warn("Missing rows could be: {}", getMissingRowNames(expectedRows, rows.keySet()));
                    } else {
                        logger.info("Grid validation passed: Found all {} expected rows", expectedRows);
                    }
                }
            }

            logger.info("Successfully parsed {} rows from Gemini response", rows.size());
            return result;
        } catch (JsonProcessingException ex) {
            logger.error("Failed to parse Gemini JSON response: {}", ex.getMessage());
            logger.debug("Raw JSON response: {}", jsonResponse);

            // Attempt to salvage truncated/incomplete JSON by extracting valid prefix
            String repaired = tryRepairJsonArrayItems(jsonResponse);
            if (repaired != null) {
                ContainerExtractionResultDTO result = new ContainerExtractionResultDTO();
                result.setRows(new HashMap<>()); // no rows for image repair path
                logger.warn("Repaired Gemini JSON for image flow; items ignored. Length={}.", repaired.length());
                return result;
            }
            throw ex;
        }
    }

    // Attempt to salvage truncated/incomplete JSON by extracting the longest valid JSON object prefix
    private String tryRepairJsonArrayItems(String json) {
        // Simple heuristic: find last occurrence of '}' followed by ']' to close items, else null
        try {
            int itemsIdx = json.indexOf("\"items\"");
            if (itemsIdx < 0) return null;
            int lastBrace = json.lastIndexOf('}');
            int lastBracket = json.lastIndexOf(']');
            if (lastBracket < 0 || lastBrace < 0) return null;
            int end = Math.max(lastBrace, lastBracket);
            String candidate = json.substring(0, end + 1);
            // Ensure it ends with valid object: if ends with ']', add closing '}' for the outer object
            if (candidate.endsWith("]")) {
                candidate = candidate + "}";
            }
            // Basic sanity check by parsing
            objectMapper.readTree(candidate);
            return candidate;
        } catch (Exception ex) {
            logger.warn("Failed to repair Gemini JSON: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * Process PDF response (flat items list) and convert to OCRResultDTO
     */
    private OCRResultDTO processGeminiPdfResponse(GeminiResponseDTO response, String filename) throws JsonProcessingException {
        if (response.getCandidates() == null || response.getCandidates().isEmpty()) {
            return createErrorResult(filename, "No response candidates from Gemini API");
        }
        GeminiResponseDTO.Candidate candidate = response.getCandidates().get(0);
        if (candidate.getContent() == null || candidate.getContent().getParts() == null || candidate.getContent().getParts().isEmpty()) {
            return createErrorResult(filename, "No content in Gemini API response");
        }

        // Concatenate all parts text to build the full JSON
        StringBuilder sb = new StringBuilder();
        for (GeminiResponseDTO.Part part : candidate.getContent().getParts()) {
            String t = part.getText();
            if (t != null) sb.append(t);
        }
        String jsonResponse = sb.toString();
        logger.info("Full Gemini PDF response length: {} chars", jsonResponse.length());
        logger.info("Raw Gemini PDF response: {}", jsonResponse.length() > 1000 ? jsonResponse.substring(0, 1000) + "..." : jsonResponse);

        String cleanJson = jsonResponse.trim();
        if (cleanJson.startsWith("```json")) cleanJson = cleanJson.substring(7);
        if (cleanJson.endsWith("```")) cleanJson = cleanJson.substring(0, cleanJson.length() - 3);
        cleanJson = cleanJson.trim();

        Map<String, Object> map = null;
        List<Map<String, Object>> items = new ArrayList<>();
        try {
            map = objectMapper.readValue(cleanJson, Map.class);
            items = (List<Map<String, Object>>) map.getOrDefault("items", new ArrayList<>());
            logger.info("Successfully parsed JSON with {} items", items.size());
        } catch (JsonProcessingException ex) {
            logger.warn("JSON parse failed: {}", ex.getMessage());
            String repaired = tryRepairJsonArrayItems(cleanJson);
            if (repaired != null) {
                map = objectMapper.readValue(repaired, Map.class);
                items = (List<Map<String, Object>>) map.getOrDefault("items", new ArrayList<>());
                logger.info("Repaired JSON with {} items", items.size());
            } else {
                // Fallback: items-only extraction from raw text
                logger.warn("Repair failed, trying items-only extraction");
                items = extractItemsFromText(cleanJson);
            }
        }

        OCRResultDTO result = new OCRResultDTO();
        result.setFilename(filename);
        result.setSuccess(true);

        List<OCRResultDTO.ContainerNumberDTO> containerNumbers = new ArrayList<>();
        double totalConfidence = 0.0;
        int count = 0;
        StringBuilder text = new StringBuilder();

        for (Map<String, Object> item : items) {
            Object numObj = item.get("number");
            Object confObj = item.get("confidence");
            if (numObj == null) continue;
            String number = numObj.toString();
            String confStr = confObj != null ? confObj.toString() : "";
            double conf = parseConfidence(confStr);

            OCRResultDTO.ContainerNumberDTO dto = new OCRResultDTO.ContainerNumberDTO();
            dto.setNumber(number);
            dto.setConfidence(conf);
            dto.setValidationStatus(validateContainerNumber(number) ? "VALID" : "INVALID");
            containerNumbers.add(dto);

            if (text.length() > 0) text.append("\n");
            text.append(number).append(confStr.isEmpty() ? "" : " (" + confStr + ")");

            totalConfidence += conf;
            count++;
        }

        result.setContainerNumbers(containerNumbers);
        result.setExtractedText(text.toString());
        result.setConfidence(count > 0 ? totalConfidence / count : 0.0);

        logger.info("PDF Processing Summary - Total items parsed: {}, Valid container numbers extracted: {}",
                   items.size(), containerNumbers.size());
        logger.info("Final container numbers: {}", containerNumbers.size() > 10 ?
                   containerNumbers.subList(0, 10).stream().map(c -> c.getNumber()).toList() + "... (showing first 10 of " + containerNumbers.size() + ")" :
                   containerNumbers.stream().map(c -> c.getNumber()).toList());

        OCRResultDTO.ProcessingMetadataDTO metadata = new OCRResultDTO.ProcessingMetadataDTO();
        metadata.setEngine("Google Gemini 2.5 Flash");
        metadata.setEngineVersion("2.5");
        metadata.setTimestamp(java.time.LocalDateTime.now());
        if (response.getUsageMetadata() != null) {
            int totalTokens = response.getUsageMetadata().getTotalTokenCount();
            metadata.setProcessingTime(totalTokens * 0.001);
        }
        result.setProcessingMetadata(metadata);
        return result;
    }

    // Fallback extractor: pull {"number":"...","confidence":"..."} pairs from raw text
    private List<Map<String, Object>> extractItemsFromText(String text) {
        List<Map<String, Object>> items = new ArrayList<>();
        logger.info("Attempting items-only extraction from text length: {}", text.length());

        // Very permissive pattern to catch pairs even across newlines/spaces
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("\\{\\s*\"number\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"confidence\"\\s*:\\s*\"([^\"]+)\"\\s*\\}");
        java.util.regex.Matcher m = p.matcher(text.replace("\n", " "));

        int matchCount = 0;
        while (m.find()) {
            String number = m.group(1);
            String confidence = m.group(2);
            java.util.HashMap<String, Object> map = new java.util.HashMap<>();
            map.put("number", number);
            map.put("confidence", confidence);
            items.add(map);
            matchCount++;
        }

        logger.info("Items-only extraction found {} matches", matchCount);
        return items;
    }

    /**
     * Convert ContainerExtractionResultDTO (image rows/columns) to OCRResultDTO
     */
    private OCRResultDTO convertToOCRResult(ContainerExtractionResultDTO extractionResult,
                                            String filename, GeminiResponseDTO geminiResponse) {
        OCRResultDTO result = new OCRResultDTO();
        result.setFilename(filename);
        result.setSuccess(true);

        List<OCRResultDTO.ContainerNumberDTO> containerNumbers = new ArrayList<>();
        StringBuilder extractedText = new StringBuilder();
        double totalConfidence = 0.0;
        int containerCount = 0;

        // Convert grid structure if available
        if (extractionResult.getGridStructure() != null) {
            Map<String, Object> gridStructure = extractionResult.getGridStructure();
            OCRResultDTO.GridStructureDTO gridDTO = new OCRResultDTO.GridStructureDTO();

            if (gridStructure.get("rows") != null) {
                gridDTO.setRows(Integer.valueOf(gridStructure.get("rows").toString()));
            }
            if (gridStructure.get("columns") != null) {
                gridDTO.setColumns(Integer.valueOf(gridStructure.get("columns").toString()));
            }
            if (gridStructure.get("total_products") != null) {
                gridDTO.setTotalProducts(Integer.valueOf(gridStructure.get("total_products").toString()));
            }

            result.setGridStructure(gridDTO);
        }

        if (extractionResult.getRows() != null) {
            for (Map.Entry<String, ContainerExtractionResultDTO.RowData> rowEntry : extractionResult.getRows().entrySet()) {
                String rowName = rowEntry.getKey();
                ContainerExtractionResultDTO.RowData rowData = rowEntry.getValue();
                extractedText.append("Row ").append(rowName).append(":\n");
                for (int i = 1; i <= 8; i++) { // Updated from 5 to 8
                    ContainerExtractionResultDTO.ContainerEntry entry = rowData.getEntry(i);
                    if (entry != null && entry.getContainerNumber() != null && !entry.getContainerNumber().isEmpty()) {
                        String containerNumber = entry.getContainerNumber();
                        String confidenceStr = entry.getConfidence();
                        double confidence = parseConfidence(confidenceStr);
                        OCRResultDTO.ContainerNumberDTO containerDTO = new OCRResultDTO.ContainerNumberDTO();
                        containerDTO.setNumber(containerNumber);
                        containerDTO.setConfidence(confidence);
                        containerDTO.setValidationStatus(validateContainerNumber(containerNumber) ? "VALID" : "INVALID");
                        containerNumbers.add(containerDTO);
                        extractedText.append("  Position ").append(i).append(": ").append(containerNumber)
                                .append(" (").append(confidenceStr).append(")\n");
                        totalConfidence += confidence;
                        containerCount++;
                    }
                }
                extractedText.append("\n");
            }
        }

        result.setContainerNumbers(containerNumbers);
        result.setExtractedText(extractedText.toString());
        result.setConfidence(containerCount > 0 ? totalConfidence / containerCount : 0.0);



        OCRResultDTO.ProcessingMetadataDTO metadata = new OCRResultDTO.ProcessingMetadataDTO();
        metadata.setEngine("Google Gemini 2.5 Flash");
        metadata.setEngineVersion("2.5");
        metadata.setTimestamp(java.time.LocalDateTime.now());
        if (geminiResponse.getUsageMetadata() != null) {
            int totalTokens = geminiResponse.getUsageMetadata().getTotalTokenCount();
            metadata.setProcessingTime(totalTokens * 0.001);
        }
        result.setProcessingMetadata(metadata);
        return result;
    }

    /**
     * Parse confidence percentage string to double
     */
    private double parseConfidence(String confidenceStr) {
        if (confidenceStr == null || confidenceStr.isEmpty()) {
            return 0.0;
        }
        try {
            String numStr = confidenceStr.replace("%", "").trim();
            return Double.parseDouble(numStr);
        } catch (NumberFormatException e) {
            logger.warn("Failed to parse confidence: {}", confidenceStr);
            return 0.0;
        }
    }

    private boolean validateContainerNumber(String containerNumber) {
        return ImageProcessingUtil.isValidContainerNumberFlexible(containerNumber);
    }

    private OCRResultDTO createErrorResult(String filename, String errorMessage) {
        OCRResultDTO result = new OCRResultDTO();
        result.setFilename(filename);
        result.setSuccess(false);
        result.setErrorMessage(errorMessage);
        result.setContainerNumbers(new ArrayList<>());
        result.setExtractedText("");
        result.setConfidence(0.0);
        return result;
    }
}

