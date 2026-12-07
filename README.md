# PATHS — Game Hành động Nhập vai 2D (2D Top-down Action RPG)

> **Bài tập lớn học phần Lập trình Hướng đối tượng (`IT3100`) — Kỳ 2026.1**  
> **Đại học Bách khoa Hà Nội — Trường Công nghệ Thông tin và Truyền thông (SoICT)**  
> **Giảng viên hướng dẫn:** Thầy Trần Nhật Hóa  
> **Nhóm thực hiện:** Nhóm 15 (PATHS)

---

## 1. Giới thiệu

**PATHS** là tựa game hành động nhập vai 2D nhìn từ trên xuống (*2D Top-down Action RPG*) được xây dựng hoàn toàn bằng **Java thuần (Swing/AWT)**, không sử dụng game engine hay thư viện bên ngoài.

Dự án được thực hiện nhằm vận dụng toàn diện các nguyên lý Lập trình Hướng đối tượng (đóng gói, kế thừa, đa hình, trừu tượng, interface và các mẫu thiết kế phổ biến) vào một sản phẩm game hoàn chỉnh, đồng thời rèn luyện quy trình làm việc nhóm chuyên nghiệp với Git/GitHub.

### Cốt truyện
Người chơi vào vai một chiến binh khám phá vùng đất ngoài trời, trò chuyện nhận nhiệm vụ từ **Già làng (NPC)**, chiến đấu với quái vật, mở rương kho báu để thu thập vật phẩm và trang bị kiếm mạnh hơn. Sau đó, người chơi bước qua cổng dịch chuyển xuống hầm ngục mê cung tối tăm để đối đầu và đánh bại **Chúa tể Bóng tối (Boss)** nhằm giành chiến thắng.

---

## 2. Tính năng chính

- **Nhân vật (`Player`):** Di chuyển 8 hướng với hoạt ảnh đi bộ, tấn công bằng kiếm (vùng chém theo hướng nhìn, sát thương phụ thuộc vũ khí đang trang bị), kỹ năng lướt né đòn (*dash*), cơ chế nhận sát thương và bất tử tạm thời sau khi bị đánh, tương tác và tự nhặt vật phẩm.
- **Quái vật & Boss AI:** Gồm **Slime**, **Skeleton** và **Boss Chúa tể Bóng tối (2 phase — nổi giận khi máu thấp)**. Quái sử dụng AI chuyển đổi linh hoạt giữa trạng thái tuần tra (*Patrol*) và rượt đuổi (*Chase*), có hiệu ứng chết và rơi vật phẩm theo bảng tỉ lệ (`LootTable`).
- **Thế giới & Môi trường:** 2 bản đồ (*Ngoài trời* và *Hầm ngục Mê cung*), camera bám nhân vật kèm hiệu ứng rung màn hình, xử lý va chạm tường, hiệu ứng nước gợn sóng, ánh sáng động trong bóng tối hầm ngục (`LightingEffect`) và các đối tượng môi trường (`WorldFeature`: cổng dịch chuyển, bẫy gai, đài hồi máu, đuốc tường, biển báo cốt truyện).
- **Vật phẩm & Rương kho báu:** 3 loại rương (`Chest`), các vật phẩm gồm Bình máu, Túi vàng, Ngọc quý, Kiếm sắt, Kiếm hiệp sĩ…
- **Nhiệm vụ & NPC:** NPC Già làng kèm hộp hội thoại tương tác, hệ thống theo dõi 3 nhiệm vụ (*Diệt Slime*, *Mở rương*, *Diệt Skeleton*) và thưởng khi hoàn thành.
- **Giao diện & Âm thanh:** HUD (thanh máu, bảng trạng thái, thông báo), bản đồ nhỏ (`MiniMap`), thanh máu Boss, túi đồ (`Inventory`), các màn hình *Menu / Chơi / Tạm dừng / Thua / Thắng*, chế độ toàn màn hình không viền, chế độ Debug, nhạc nền và hiệu ứng âm thanh (`.wav`).

---

## 3. Công nghệ & Công cụ

| Hạng mục | Chi tiết |
| :--- | :--- |
| **Ngôn ngữ** | Java 17 trở lên |
| **Thư viện đồ họa & âm thanh** | Java Swing/AWT (`JPanel`, `Graphics2D`, `BufferedImage`), `javax.sound.sampled` (chỉ dùng JDK chuẩn) |
| **IDE** | IntelliJ IDEA (project Java thuần, không dùng Maven/Gradle) |
| **Quản lý mã nguồn** | Git & GitHub (Git Flow: `master`, `develop`, `feature/devN-gdX`, Pull Request review, `CODEOWNERS`) |

---

## 4. Kiến trúc & Ứng dụng OOP

### 4.1. Cấu trúc thư mục & Package

```text
PATHS_Project/
├── res/                            # Resources Root (sprite, tiles, maps, âm thanh WAV)
└── src/com/paths/
    ├── main/                       # Entry point (Main)
    ├── core/                       # GamePanel (60 FPS), World, AssetManager, Sprites, Sound, KeyHandler
    │   └── state/                  # GameState, GameStateManager, Menu/Play/Pause/GameOver/VictoryState
    ├── interfaces/                 # IDamageable, IInteractable
    ├── entity/                     # Lớp nền GameObject, Entity, Direction
    │   ├── player/                 # Player, PlayerAnimator
    │   ├── monster/                # Monster, Slime, Skeleton, Boss
    │   │   └── ai/                 # AIState, PatrolBehavior, ChaseBehavior
    │   └── object/                 # Item, ItemType, Chest, LootTable
    ├── world/                      # Tile, TileManager, Camera, CollisionChecker, LightingEffect, WorldFeature
    ├── ui/                         # UIManager, HealthBar, MiniMap, DialogueBox
    ├── inventory/                  # Inventory
    └── quest/                      # Quest, QuestManager, QuestGiverNpc
```

### 4.2. Sơ đồ phân cấp lớp & Interface

```mermaid
classDiagram
    class IDamageable {
        <<interface>>
        +takeDamage()
        +isDead()
    }
    class IInteractable {
        <<interface>>
        +onInteract()
        +getInteractionPrompt()
    }
    class GameObject {
        <<abstract>>
        #x, y, width, height
        +update()*
        +draw()*
        +getBounds()
    }
    class Entity {
        <<abstract>>
        #maxHp, speed
        +takeDamage()
        +attack()*
    }
    class Monster {
        <<abstract>>
        +drawBody()*
        +getKind()*
        +getLootTable()*
    }
    class WorldFeature {
        <<abstract>>
    }

    GameObject <|-- Entity
    IDamageable <|.. Entity
    Entity <|-- Player
    Entity <|-- Monster
    Monster <|-- Slime
    Monster <|-- Skeleton
    Monster <|-- Boss

    GameObject <|-- Item
    GameObject <|-- Chest
    GameObject <|-- QuestGiverNpc
    IInteractable <|.. Item
    IInteractable <|.. Chest
    IInteractable <|.. QuestGiverNpc

    WorldFeature <|-- HealingFountain
    WorldFeature <|-- MapPortal
    WorldFeature <|-- SpikeTrap
    WorldFeature <|-- StorySign
    WorldFeature <|-- WallTorch
```

### 4.3. Quan hệ giữa các đối tượng khi chạy

```mermaid
flowchart TD
    Main["Main"] --> GamePanel["GamePanel (JPanel + Runnable 60 FPS)"]
    GamePanel --> GSM["GameStateManager"]
    GSM --> PlayState["PlayState"]
    PlayState --> World["World (Facade / Mediator)"]
    World --> Player["Player"]
    World --> Monsters["List&lt;Monster&gt;"]
    World --> Objects["Item / Chest"]
    World --> MapSys["TileManager / Camera / CollisionChecker"]
    World --> QuestSys["QuestManager / QuestGiverNpc"]
    World --> UISys["UIManager / Inventory"]
```

### 4.4. Các kỹ thuật OOP & Design Pattern áp dụng

| Khái niệm / Pattern | Áp dụng trong dự án |
| :--- | :--- |
| **Đóng gói (Encapsulation)** | Thuộc tính `private`/`protected` (`maxHp`, `currentHp`, `speed`, `attackTimer`…), thao tác và kiểm tra ràng buộc qua phương thức (`takeDamage()`, `heal()`, `applyKnockback()`). |
| **Kế thừa & Trừu tượng** | Cây kế thừa `GameObject` → `Entity` → `Player` / `Monster` → `Slime`, `Skeleton`, `Boss`; `WorldFeature` và 5 lớp con tính năng bản đồ. |
| **Interface & Đa hình** | `IDamageable`, `IInteractable`, `GameState`, `AIState`; duyệt `List<Monster>` gọi `update()/draw()/attack()` đa hình; `Boss` ghi đè hành vi 2 phase. |
| **Enum & Lớp lồng nhau** | `Direction`, `ItemType`, `Chest.Tier`, lớp lồng `LevelEntities` trong `World`. |
| **Singleton Pattern** | `AssetManager.getInstance()` nạp và cache tài nguyên hình ảnh dùng chung toàn game. |
| **State Pattern** | `GameStateManager` chuyển đổi giữa `MenuState`, `PlayState`, `PauseState`, `GameOverState`, `VictoryState`. |
| **Strategy / State cho AI** | `Monster` thay đổi hành vi tuần tra (`PatrolBehavior`) và rượt đuổi (`ChaseBehavior`) qua `AIState`. |
| **Facade / Mediator** | `World` đóng vai trò trung gian gom toàn bộ module của một ván chơi, giảm phụ thuộc chéo giữa các package. |

---

## 5. Hướng dẫn cài đặt và chạy game

### Cách 1: Chơi ngay bản phát hành sẵn (Khuyên dùng)
Tải bản phát hành tại [**Release v1.0.0**](https://github.com/minhtridz777-netizen/PATHS_Project/releases/tag/v1.0.0):
- **Windows (không cần cài Java):** Tải `PATHS-v1.0.0-Windows.zip`, giải nén và chạy trực tiếp `PATHS.exe`.
- **Chạy file JAR (yêu cầu JDK 17+):** Tải `PATHS-v1.0.0.jar` và chạy:
  ```bash
  java -jar PATHS-v1.0.0.jar
  ```

### Cách 2: Chạy từ mã nguồn trên IntelliJ IDEA
1. Cài đặt **JDK 17** trở lên.
2. Clone repository về máy:
   ```bash
   git clone https://github.com/minhtridz777-netizen/PATHS_Project.git
   ```
3. Mở thư mục dự án bằng **IntelliJ IDEA** (**Open**).
4. Kiểm tra thư mục `res/` đã được đánh dấu là **Resources Root** (chuột phải vào `res` → *Mark Directory as → Resources Root*) và Project SDK là JDK 17+.
5. Chạy lớp `com.paths.main.Main`.

---

## 6. Phím điều khiển

| Phím | Chức năng |
| :--- | :--- |
| `W` `A` `S` `D` hoặc `↑` `↓` `←` `→` | Di chuyển 8 hướng / Chọn mục trong Menu & Túi đồ |
| `SPACE` | Tấn công (chém kiếm) |
| `SHIFT` | Lướt nhanh né đòn (*Dash*) |
| `E` | Tương tác (mở rương, nói chuyện với NPC, đọc biển báo) |
| `I` | Mở / đóng Túi đồ (*Inventory*) |
| `H` | Uống bình máu hồi HP |
| `ENTER` | Xác nhận / Trang bị hoặc dùng vật phẩm trong Túi đồ |
| `P` hoặc `ESC` | Tạm dừng game / Đóng bảng hiện tại |
| `F11` | Bật / tắt chế độ toàn màn hình không viền |
| `F3` | Bật / tắt chế độ Debug |

---

## 7. Thành viên nhóm & Phân công

| STT | Họ và tên | MSSV | Vai trò & GitHub | Package phụ trách | Công việc chính |
| :---: | :--- | :---: | :--- | :--- | :--- |
| 1 | **Nguyễn Minh Trí** | `202516273` | Dev 1 – Nhóm trưởng (`MTriiN`) | `main`, `core`, `core/state`, `interfaces`, `entity` (lớp nền) | Bộ khung & lớp nền, Game Loop 60 FPS, State Pattern các màn hình, `World`, đặt thực thể, debug `F3`, âm thanh/nhạc nền, ghép PR & đóng gói JAR. |
| 2 | **Nguyễn Đình Sơn** | `202516245` | Dev 2 – Nhân vật (`sonphamay`) | `entity/player`, `core/KeyHandler` | Nhân vật `Player` (di chuyển 8 hướng, hoạt ảnh, chém, bị đánh, bất tử tạm thời, lướt dash, tương tác `E`, tự nhặt đồ, đổi kiếm theo cấp), sprite & âm thanh nhân vật. |
| 3 | **Vũ Thành Hưng** | `202516112` | Dev 3 – Bản đồ & Môi trường (`JustHungg007`) | `world` | Đọc/vẽ bản đồ (`TileManager`), `Camera` & rung màn hình, va chạm tường (`CollisionChecker`), nước gợn sóng, bóng tối hầm ngục (`LightingEffect`), hệ thống `WorldFeature`. |
| 4 | **Đinh Thanh Phong** | `20251233E` | Dev 4 – Quái vật & Vật phẩm (`PhongDinh678`) | `entity/monster`, `entity/monster/ai`, `entity/object` | Quái `Slime`, `Skeleton`, `Boss` 2 phase, AI tuần tra & rượt đuổi, hiệu ứng chết, `Item`, `ItemType`, 3 loại `Chest`, `LootTable`, sprite & âm thanh quái/vật phẩm. |
| 5 | **Lê Đức Anh** | `202515993` | Dev 5 – Giao diện, Nhiệm vụ & NPC (`lda94`) | `ui`, `inventory`, `quest` | Thanh máu, bảng trạng thái, thông báo, `MiniMap`, thanh máu Boss, túi đồ (`Inventory`), hệ thống nhiệm vụ (`Quest`, `QuestManager`), `QuestGiverNpc`, hội thoại & banner. |

---

## 8. Tài liệu & Tài nguyên tham khảo

- [Oracle Java SE Documentation — Swing/AWT](https://docs.oracle.com/en/java/javase/17/docs/api/java.desktop/module-summary.html)
- Video hướng dẫn làm game 2D Java: [RyiSnow — How to Make a 2D Game in Java](https://www.youtube.com/playlist?list=PL_QPQmz5C6WUF-pOQDsbsKbaBZqXj4qSq)
- Tài nguyên hình ảnh: [itch.io (top-down)](https://itch.io/game-assets/tag-top-down), [Kenney.nl](https://kenney.nl/) *(chi tiết nguồn nằm trong các file `NGUON.txt` thuộc thư mục `res/`)*
- Tài nguyên âm thanh: [Freesound.org](https://freesound.org/)
