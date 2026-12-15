package villagermod.access;

import villagermod.data.Personality;
import java.util.Map;
import java.util.UUID;

public interface VillagerDataAccessor {
    Personality getPersonality();
    void setPersonality(Personality personality);

    int getAffinity(UUID playerUuid);
    void setAffinity(UUID playerUuid, int score);

    Map<UUID, Integer> getAllAffinities();
}