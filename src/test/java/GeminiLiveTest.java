
import com.kinnara.kecakplugins.aiagent.GenAI;
import com.kinnara.kecakplugins.aiagent.model.Gemini;
import com.kinnara.kecakplugins.aiagent.helper.StreamCallback;
import com.kinnara.kecakplugins.aiagent.helper.ThinkingResult;
import org.junit.Test;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class GeminiLiveTest {

    public final static String PROPERTIES_FILE = "test.properties";

    private final String apiKey;
    private final String model;
    private final String systemPrompt;
    private final GenAI gemini;

    // Constructor ini akan otomatis membaca file test.properties saat test dijalankan
    public GeminiLiveTest() {
        final Properties properties = getProperties(PROPERTIES_FILE);
        this.apiKey = properties.getProperty("apiKey");
        this.model = properties.getProperty("model", Gemini.MODEL_GEMINI_2_5_FLASH);
        this.systemPrompt = properties.getProperty("systemPrompt");

        // Membangun objek Gemini asli dengan API Key riil
        this.gemini = GenAI.builder()
                .apiKey(apiKey)
                .model(model)
                .systemPrompt(systemPrompt)
                .temperature(0.7)
                .build();
    }

    @Test
    public void testLiveGenerateSinglePrompt() {
        System.out.println("=== LIVE TEST: GENERATE SINGLE PROMPT ===");
        String prompt = "Berikan satu baris pantun tentang Hanni Newjeans!";
        System.out.println("User Prompt: " + prompt);
        System.out.println(model);

        try {
            String response = gemini.generate(prompt);
            System.out.println("\nGemini Response:\n" + response);
        } catch (Exception e) {
            System.out.println("Error saat memanggil API: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("=========================================\n");
    }

    @Test
    public void testLiveGenerateStream() {
        System.out.println("=== LIVE TEST: GENERATE STREAM ===");
        String prompt = "Ceritakan fabel pendek tentang kura-kura yang suka coding.";
        System.out.println("User Prompt: " + prompt);
        System.out.print("Streaming Response: ");

        try {
            gemini.generateStream(prompt, new StreamCallback() {
                @Override
                public void onChunk(String chunk) {
                    // Cetak langsung per kata/karakter tanpa pindah baris agar efek streaming terasa
                    System.out.print(chunk);
                }

                @Override
                public void onComplete() {
                    System.out.println("\n\n[Stream Selesai!]");
                }
            });
        } catch (Exception e) {
            System.out.println("\nError saat streaming: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("==================================\n");
    }

    @Test
    public void testLiveGenerateWithThinking() {
        System.out.println("=== LIVE TEST: GENERATE WITH THINKING ===");

        // Buat instance khusus dengan model 2.5-flash dan nyalakan Thinking Mode AUTO
        GenAI geminiWithThinking = GenAI.builder()
                .apiKey(apiKey)
                .model(model)
                .thinkingMode("true")
                .build();

        String prompt = "Jika ada 5 baju dijemur kering dalam 5 jam, berapa lama 20 baju akan kering?";
        System.out.println("User Prompt: " + prompt);

        try {
            ThinkingResult result = geminiWithThinking.generateWithThinking(prompt);

            // Mencetak hasil menggunakan toString() bawaan ThinkingResult Anda
            System.out.println("\n" + result.toString());
        } catch (Exception e) {
            System.out.println("Error saat memanggil Thinking API: " + e.getMessage());
            e.printStackTrace();
        }
        System.out.println("=========================================\n");
    }

    // Helper method untuk load file properties dari folder resources
    protected Properties getProperties(String file) {
        Properties prop = new Properties();
        // Mencari file di classpath resources
        try (InputStream inputStream = GeminiLiveTest.class.getClassLoader().getResourceAsStream(file)) {
            if (inputStream == null) {
                throw new RuntimeException("File " + file + " tidak ditemukan di folder src/test/resources!");
            }
            prop.load(inputStream);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return prop;
    }
}