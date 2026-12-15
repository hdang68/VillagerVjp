# VillagerVjp

Mod làm lại dân làng cho **Minecraft 1.21.1** (Fabric, Java 21): thêm nghề Knight, hệ thống điểm thiện cảm, hội thoại JSON theo tính cách, máng ăn gia súc và trộn thuốc cộng hưởng.

## Tính năng chính

- **Điểm thiện cảm (`AffinityManager`):** Lưu điểm riêng theo từng người chơi từ `-100` đến `+100` (5 mức từ thù địch tới bạn thân). Chặn cày điểm trade/đánh quái quá `+50` và chặn lỗi vặt ở mức `-49` để dân làng không tự dưng hóa thù địch.
- **Tính cách & Hội thoại (`Personality`, `DialogueManager`):** Đọc lời thoại từ `assets/villagervjp/dialogue.json` theo tình huống, mức thiện cảm và tính cách; hiển thị trực tiếp trên đầu NPC (`TextDisplayManager`).
- **Nghề Knight & Ngoại hình:** Thêm nghề `Knight` cầm thương `LanceItem` (mua từ Weaponsmith cấp 5), 5 bộ skin theo cấp độ, 11 biểu tượng tính chất riêng và điều chỉnh AI/skin của Iron Golem (`IronGolemFriendlyFireMixin`).
- **Trộn thuốc & Đặt bình 3D (`PotionMixer`, `FlaskBlock`):** Trộn nhiều bình thuốc nhỏ qua `LargeFlaskItem` và bàn pha thuốc (cộng hưởng thời gian hiệu ứng, giảm cấp thuốc tức thời để cân bằng). `Shift + Click` để đặt bình thuốc ra đất.
- **Trạm nghề & Máng ăn:** Hỗ trợ phủ sáp cố định Job Site (`WaxedJobSiteManager`) và máng ăn cho gia súc (`TroughBlock` + `EatFromTroughGoal`).

## Kỹ thuật

- `50` file Java (`6,713` dòng), `22` file Mixin, `96` file resource.
- Lưu trữ dữ liệu thiện cảm và tài năng trực tiếp vào `VillagerEntity` qua Mixin và Accessor.

## Build

Yêu cầu Java 21:

```bash
./gradlew build
```

Tác giả: Hai Dang (`Brynden`) — CC0-1.0.
