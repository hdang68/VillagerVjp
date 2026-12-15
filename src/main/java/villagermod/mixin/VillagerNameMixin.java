package villagermod.mixin;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillagerEntity.class)
public class VillagerNameMixin {

    // Danh sách tên có sẵn
    private static final String[] AVAILABLE_NAMES = {
            "Minh", "Sakura", "Hikaru", "Mei-Ling", "Aravind", "Priya", "Siti", "Somchai", "Thiri", "Kenji", "Alexander", "Chloé", "Matteo", "Freja", "Santiago", "Amélie", "Dmitry", "Saoirse", "Lukas", "Elena", "Amara", "Kwame", "Zendaya", "Tariq", "Fatima", "Zane", "Nia", "Malik", "Amina", "Kofi", "Diego", "Valentina", "Kai", "Leilani", "Mateo", "Cheyenne", "Xochitl", "Maya", "Logan", "Harper", "Aroha", "Tāne", "Sione", "Malie", "Kaelen", "Iluka", "Talia", "Akira", "Zuri", "Leo", "Lâm", "Haruto", "Yuna", "Siddharth", "Ananya", "Xiulan", "Aris", "Kanda", "Sovan", "Reyansh", "Giovanni", "Björn", "Astrid", "Nikolai", "Ines", "Liam", "Luka", "Callista", "Idris", "Layla", "Farhan", "Zola", "Sekai", "Tunde", "Youssef", "Nala", "Iman", "Camila", "Koa", "Malila", "Isla", "Nova", "Emiliano", "Sierra", "Matias", "Manaia", "Kiri", "Sefa", "Tulia", "Jirra", "Bindi", "Tevita", "Lani", "Aari", "Cyrus", "Semiramis", "Adonis", "Ziva", "Darius", "Lilith", "Osiris", "Astarte", "Cassander", "Zenobia", "Inti", "Nayeli", "Kallpa", "Anacaona", "Yaritza", "Sisa", "Atahualpa", "Itzel", "Wayra", "Tayanna", "Temür", "Altyn", "Anar", "Batbayar", "Zara", "Sanzhar", "Aisulu", "Chingis", "Guzel", "Ruslan", "Lado", "Saule", "Davor", "Laima", "Zoran", "Vesna", "Goran", "Kalina", "Tariel", "Milena", "Iker", "Amaia", "Tenzin", "Pema", "Ronan", "Rhiannon", "Cillian", "Elowen", "Ander", "Maeve", "Da Vinci", "Cleopatra", "Joan", "Tesla", "Napoleon", "Ada", "Amelia", "Lincoln", "Arthur", "Sherlock", "Gatsby", "Athena", "Valjean", "Eowyn", "Ariel", "Neo", "Indiana", "Zorro", "Leia", "Rocky", "Spock", "Geralt", "Kratos", "Artorias", "Lara", "Sylvanas", "Malenia", "Dante", "Zelda", "Arthas", "Gwyn", "Hunter", "Sekiro", "Aethelgard", "Tarnished", "Ashen", "Ranni", "Miquella", "Radagon", "Illidan", "Jaina", "Marika", "Ragnar", "Sora", "Alucard", "Alois", "Vane", "Ezio", "Ciri", "Ynnel", "Kael", "Lyra", "Soren", "Elora", "Zephyr", "Thalia", "Kiran", "Nesta", "Azriel", "Cassian", "Yvaine", "Bastian", "Freya", "Gideon", "Isolde", "Rowan", "Seraphina", "Evander", "Maeve", "Cian", "Aethelgard", "Vesper", "Liora", "Dorian", "Ayla", "Ronan", "Selene", "Caelum", "Iris", "Valerius", "Jon", "Daenerys", "Tyrion", "Arya", "Sansa", "Bran", "Robb", "Cersei", "Jaime", "Joffrey", "Stannis", "Renly", "Rhaegar", "Viserys", "Aegon", "Arianne", "Euror", "Victarion", "Theon", "Mance", "Aurelia", "Kael", "Niamh", "Yuki", "Arden", "Liora", "Riven", "Sakura", "Amara", "Elias", "Noor", "Thalia", "Kairo", "Ayla", "Orion", "Freya", "Zayn", "Mirei", "Cassian", "Inara", "Dorian", "Anouk", "Rhea", "Lucian", "Mei", "Aster", "Nahla", "Evren", "Isolde", "Kian", "Soraya", "Ren", "Elian", "Zoya", "Tariq", "Lyra", "Ari", "Celine", "Kenji", "Veda", "Rowan", "Samira", "Luca", "Eira", "Niko", "Amaya", "Jasper", "Zara", "Akira", "Selene", "Rohan", "Mila", "Caelum", "Nara", "Atlas", "Yara", "Emrys", "Alina", "Santiago", "Neris", "Ilya", "Aiko", "Valen", "Esme", "Khalil", "Elowen", "Zarek","Aziel", "Veyra", "Oryn", "Calix", "Zelia", "Eryx", "Nivara", "Tavian", "Elara", "Vaelis", "Ophira", "Zorin", "Maelis", "Cyra", "Aven", "Ivara", "Zephyra", "Kaelis", "Nox", "Seraphine", "Elyon", "Virel", "Oriana", "Xavian", "Neriah", "Azel", "Evania", "Rivena", "Caelia", "Zyra", "Orel", "Nyx", "Valora", "Eiren", "Savia", "Aureon", "Vanya", "Zevian", "Elvian", "Orlaith","Vaelor", "Aelarra", "Rhaevon", "Nymeria", "Zhaelor", "Qavo", "Daeryn", "Syrio", "Maelyra", "Kezan", "Ashaara", "Vezarys", "Illyrio", "Xaro", "Tyanna", "Belicho", "Rhaella", "Jhogo", "Myriah", "Zaldris"
    };

    /**
     * Inject vào hàm initialize - chạy khi dân làng được sinh ra lần đầu tiên trong thế giới
     */
    @Inject(
            method = "initialize(Lnet/minecraft/world/ServerWorldAccess;Lnet/minecraft/world/LocalDifficulty;Lnet/minecraft/entity/SpawnReason;Lnet/minecraft/entity/EntityData;)Lnet/minecraft/entity/EntityData;",
            at = @At("TAIL")
    )
    private void assignRandomNameOnSpawn(
            ServerWorldAccess world,
            LocalDifficulty difficulty,
            SpawnReason spawnReason,
            EntityData entityData,
            CallbackInfoReturnable<EntityData> cir
    ) {
        VillagerEntity villager = (VillagerEntity) (Object) this;

        // Tính toán tên ngẫu nhiên dựa trên UUID cố định
        long uuidBits = villager.getUuid().getMostSignificantBits();
        int nameIndex = Math.abs((int) (uuidBits % AVAILABLE_NAMES.length));
        String selectedName = AVAILABLE_NAMES[nameIndex];

        // Đặt tên và bật hiển thị bảng tên
        villager.setCustomName(Text.literal(selectedName));
        villager.setCustomNameVisible(true);
    }
}