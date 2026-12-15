package villagermod.manager;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import villagermod.data.AffinityLevel;
import villagermod.data.Personality;

import java.util.Random;

public class DialogueManager {
    private static JsonObject dialogueData;
    private static final Random RANDOM = new Random();

    public static void loadDialogues() {
        try {
            System.out.println("[VillagerMod] Đang tìm file dialogue.json bằng Fabric API...");

            // Gọi thẳng hệ thống quản lý của Fabric để tìm file trong thư mục mod "villagervjp"
            java.util.Optional<java.nio.file.Path> pathOpt = net.fabricmc.loader.api.FabricLoader.getInstance()
                    .getModContainer("villagervjp")
                    .flatMap(mod -> mod.findPath("assets/villagervjp/dialogue.json"));

            // Kiểm tra xem file có thực sự tồn tại trong thư mục hay không
            if (pathOpt.isEmpty()) {
                System.err.println("[VillagerMod] LỖI FATAL: File dialogue.json KHÔNG TỒN TẠI trong assets/villagervjp!");
                System.err.println("-> CÁCH SỬA 1: Kiểm tra lại xem có gõ sai chính tả tên thư mục không.");
                System.err.println("-> CÁCH SỬA 2: Đảm bảo file không bị dính lỗi 2 đuôi mở rộng (dialogue.json.json).");
                return;
            }

            // Nếu tìm thấy, tiến hành mở file và đọc
            java.io.InputStream stream = java.nio.file.Files.newInputStream(pathOpt.get());
            dialogueData = com.google.gson.JsonParser.parseReader(
                    new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)
            ).getAsJsonObject();

            System.out.println("[VillagerMod] TẢI JSON THÀNH CÔNG! Đã nạp xong bộ từ vựng vào não Dân làng.");

        } catch (Exception e) {
            System.err.println("[VillagerMod] LỖI: Tìm thấy file nhưng cấu trúc JSON bị hỏng (Sai cú pháp, thiếu ngoặc, dư phẩy).");
            e.printStackTrace();
        }
    }

    public static String getDialogue(String situation, AffinityLevel level, Personality personality) {
        if (dialogueData == null || !dialogueData.has(situation)) return "...";
        try {
            JsonObject situationObj = dialogueData.getAsJsonObject(situation);
            if (situationObj == null) return "...";

            String levelKey = level.name().toLowerCase();
            if (!situationObj.has(levelKey)) {
                if (level == AffinityLevel.DISLIKED && situationObj.has("dislike")) {
                    levelKey = "dislike";
                } else {
                    return "...";
                }
            }

            JsonObject levelObj = situationObj.getAsJsonObject(levelKey);
            if (levelObj == null || levelObj.size() == 0) return "...";

            String personalityKey = personality.name().toLowerCase();
            if (!levelObj.has(personalityKey)) {
                personalityKey = levelObj.keySet().iterator().next();
            }

            JsonArray lines = levelObj.getAsJsonArray(personalityKey);
            if (lines == null || lines.isEmpty()) return "...";

            return lines.get(RANDOM.nextInt(lines.size())).getAsString();
        } catch (Exception e) {
            return "...";
        }
    }

    /**
     * Lấy thoại theo category và tính cách (ví dụ: react_emerald, ambient_thought).
     */
    public static String getPersonalityDialogue(String category, Personality personality) {
        if (dialogueData == null || !dialogueData.has(category) || personality == null) return "...";
        return getGossip(category, personality.name().toLowerCase());
    }

    // Lấy ngẫu nhiên 1 câu thoại hoảng loạn khi thấy người chơi đánh người/giết người
    public static String getPanicDialogue() {
        if (dialogueData == null || !dialogueData.has("panic")) return "Help!";
        try {
            JsonArray lines = dialogueData.getAsJsonArray("panic");
            if (lines == null || lines.isEmpty()) return "Help!";
            return lines.get(RANDOM.nextInt(lines.size())).getAsString();
        } catch (Exception e) {
            return "Help!";
        }
    }
    // Hàm bốc câu thoại Bà Tám (Gossip)
    public static String getGossip(String category, String subcategory) {
        if (dialogueData == null || !dialogueData.has(category)) return "...";
        try {
            JsonObject categoryObj = dialogueData.getAsJsonObject(category);
            if (categoryObj == null || categoryObj.size() == 0) return "...";
            if (!categoryObj.has(subcategory)) {
                // Lấy đại mảng đầu tiên nếu không tìm thấy subcategory
                subcategory = categoryObj.keySet().iterator().next();
            }
            JsonArray lines = categoryObj.getAsJsonArray(subcategory);
            if (lines == null || lines.isEmpty()) return "...";
            return lines.get(RANDOM.nextInt(lines.size())).getAsString();
        } catch (Exception e) {
            return "...";
        }
    }
    // 1. Lấy thoại dành riêng cho Trẻ em (child) hoặc Hoảng loạn (panic)
    public static String getSimpleDialogue(String category) {
        if (dialogueData == null || !dialogueData.has(category)) return "...";
        try {
            com.google.gson.JsonArray lines = dialogueData.getAsJsonArray(category);
            if (lines == null || lines.isEmpty()) return "...";
            return lines.get(RANDOM.nextInt(lines.size())).getAsString();
        } catch (Exception e) { return "..."; }
    }

    // 2. Lấy thoại theo Tên Nghề Nghiệp (level_up hoặc gossip_profession)
    public static String getProfessionDialogue(String category, String profession) {
        if (dialogueData == null || !dialogueData.has(category) || profession == null) return "...";
        try {
            com.google.gson.JsonObject categoryObj = dialogueData.getAsJsonObject(category);
            if (categoryObj == null) return "...";

            String normalized = profession.replace("minecraft:", "").replace("villagervjp:", "");
            if ("none".equals(normalized) && !categoryObj.has("none") && categoryObj.has("unemployed")) {
                normalized = "unemployed";
            } else if ("unemployed".equals(normalized) && !categoryObj.has("unemployed") && categoryObj.has("none")) {
                normalized = "none";
            }

            // Kiểm tra xem nghề này có trong JSON không (vd: "armorer", "butcher", "knight")
            if (categoryObj.has(normalized)) {
                com.google.gson.JsonArray lines = categoryObj.getAsJsonArray(normalized);
                if (lines != null && !lines.isEmpty()) {
                    return lines.get(RANDOM.nextInt(lines.size())).getAsString();
                }
            }
            return "..."; // Trả về ... nếu nghề chưa có dữ liệu
        } catch (Exception e) { return "..."; }
    }
}