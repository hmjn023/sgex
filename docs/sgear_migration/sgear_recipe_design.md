# TiCEX → Silent Gear (1.21.1 NeoForge) レシピ構想書

確定したコンテンツ方針（ハイブリッド型・Productive Metalworks 任意連携・別種無制限の `Core` 枠・全 15 Mod 対応）に基づく、全体のクラフト導線・レシピ構想です。

---

## 1. 全体プログレッションとデュアル導線

Silent Gear 単体でも完結しつつ、**Productive Metalworks (PMW)** 導入時は旧 TiCEX らしい「溶融・合金・鋳造」体験へ自然に接続する 2 系統の導線を設計します。

```mermaid
flowchart TD
    A["Silent Gear 中盤素材<br>(Crimson Steel / Azure Electrum)"] --> B["Reconstruction Core<br>(すべての起点)"]
    B --> C1["PMW 導入時:<br>Foundry で溶融<br>(molten_reconstruction_core)"]
    B --> C2["PMW 未導入時:<br>鍛冶台 / Metal Alloyer で直接加工"]

    C1 --> D1["Foundry 合金<br>(Astral / Etheric / Od)"]
    C2 --> D2["Metal Alloyer 合金<br>(Astral / Etheric / Od)"]
    D1 --> E["SGear 加工<br>(Grading / Starlight Charger)"]
    D2 --> E

    C1 --> F1["Casting Table 鋳造<br>(他Mod装備 → Catalyst)"]
    C2 --> F2["鍛冶台合成<br>(他Mod装備 + Core → Catalyst)"]
    F1 -->|専用装備用| G["専用 Blueprint + パーツで<br>再構築装備を組み立て"]
    F2 -->|専用装備用| G
    F1 -->|MekaSuit 用| K["同じ部位の SGear 防具に<br>Mekanic Core を装着"]
    F2 -->|MekaSuit 用| K
    F1 -->|Gem 防具用| L["対応する Gem Core を生成し<br>SGear 防具に装着"]
    F2 -->|Gem 防具用| L

    B --> H["各外部Modの専用クラフト機構<br>(Fusion / PRC / Apparatus 等)"]
    H --> I["各種特殊 Core 生成"]
    I --> J["SGear 装備へ Core 装着<br>(別種無制限・Salvager 回収可)"]
    E --> G
    G --> J
```

---

## 2. 基幹アイテム・独自合金レシピ

旧 TiCEX で Tinkers' Construct 固有素材（Cobalt / Slimesteel / Hepatizon / Blaze Blood）を使っていた箇所を、**Silent Gear 標準の中〜高ティア素材**へ置き換えます。

### 2.1 基幹コア
| アイテム | 作成手段 | 素材構成案 | 意図・位置づけ |
| :--- | :--- | :--- | :--- |
| **`reconstruction_core`** | 作業台（定形） | **Azure Electrum インゴット ×1**（中央）<br>アメジスト欠片 ×4（四隅）<br>シュルカーの殻 ×2（左右）<br>ブレイズパウダー ×2（上下） | 旧コバルト枠を SGear ティア3の Azure Electrum に置換。エンド到達直後から着手可能。 |
| **`molten_reconstruction_core`** | PMW Foundry *(任意)* | `reconstruction_core` ×1 → 1000 mB（1000℃） | PMW 導入時のみ使用。カタリスト鋳造・合金の共通媒体。 |
| **`reconstruction_template`** *(新規・鍛冶型)* | 作業台（定形） | 紙/Blueprint Paper ＋ `reconstruction_core` ＋ ダイヤモンド等（バニラ鍛冶型と同様に複製可） | PMW 未導入時に鍛冶台でカタリスト化・エンボス等を行うためのテンプレート。 |

### 2.2 独自合金 3 種（PMW / SGear デュアル導線）

| 合金（ティア） | PMW 導入時（Foundry 合金） | PMW 未導入時（SGear Metal Alloyer） | 備考 |
| :--- | :--- | :--- | :--- |
| **`astral`** (Tier 4〜5) | 溶融マグマ 250mB ＋ 溶融 Crimson Iron 90mB ＋ 溶融 Azure Silver 90mB ＋ 溶融再構築コア 250mB → 270mB (1500℃) | Crimson Iron ×1 ＋ Azure Silver ×1 ＋ マグマクリーム ×1 ＋ `reconstruction_core` ×1 → `astral_ingot` ×3 | 入口合金。作成後に **Starlight Charger** で強化する導線が主役。 |
| **`etheric`** (Tier 5) | 溶融 Crimson Steel 90mB ＋ 溶融 Azure Electrum 90mB ＋ 溶融金 90mB ＋ 溶融再構築コア 250mB → 270mB (2500℃) | Crimson Steel ×1 ＋ Azure Electrum ×1 ＋ 金インゴット ×1 ＋ `reconstruction_core` ×1 → `etheric_ingot` ×3 | 旧スライムスチール＋ヘパティゾン枠を SGear 上位合金 2 種へ置換。 |
| **`od`** (Tier 5) | 溶融 Crimson Steel 90mB ＋ 溶融アメジスト 100mB ＋ ブレイズ系 250mB ＋ 溶融再構築コア 250mB → 270mB (2500℃) | Crimson Steel ×1 ＋ アメジスト欠片 ×2 ＋ ブレイズロッド ×1 ＋ `reconstruction_core` ×1 → `od_ingot` ×3 | 探検・対人特化合金。 |

※各合金はインゴット / 塊 / ブロックの相互変換、および PMW 導入時はインゴット・ブロック鋳造に対応。

---

## 3. セラムカタリスト & 専用 Blueprint レシピ

### 3.1 カタリスト生成（全 14 種）

対象装備を消費し、その全 NBT（モジュール・エンチャント・エネルギー・殺害数等）を Catalyst パーツに保存するのが基本です。抜刀剣の消費と保存範囲は、下記の `shouldConsumeSlashblade` 設定で決まります。

- **PMW 導入時（Casting Table）**:
  - 鋳型スロット: 対象の外部 Mod 装備
  - 注入流体: `molten_reconstruction_core` 1000 mB
  - 出力: 対応する `catalyst_*`
- **PMW 未導入時（鍛冶台）**:
  - テンプレート: `reconstruction_template`
  - ベース: 対象の外部 Mod 装備
  - 追加素材: `reconstruction_core` ×1
  - 出力: 対応する `catalyst_*`

鍛冶台のベースと Casting Table の鋳型に、同じ `shouldConsumeSlashblade` 設定を適用します。設定はカタリスト生成時に参照し、`Koshirae` は生成された `catalyst_slashblade` に保存された項目を転写します。

| `shouldConsumeSlashblade` | 元の抜刀剣 | `catalyst_slashblade` に保存するデータ |
| :--- | :--- | :--- |
| `false`（既定） | 残す | 見た目（モデル・テクスチャ）と SA・SE のみ |
| `true` | 消費する | 見た目（モデル・テクスチャ）、SA・SE、ProudSoul・Refine・エンチャント |

### 3.2 専用 Blueprint（Silent Gear 標準ルール準拠）
Blueprint Paper（または Template Board）＋ 各 Mod の象徴素材で作業台作成します。

| 再構築装備 | Blueprint 素材案（Blueprint Paper ＋ 以下） | 組み立てパーツ構成 |
| :--- | :--- | :--- |
| **`MekaEdge`** | Atomic Alloy ×2 + Ultimate Control Circuit | Sword Blade + Rod + `catalyst_meka_tool` |
| **`Revival Spellbook`** | Arcane Essence ×2 + 革 | Plate(Main) + Binding + `catalyst_irons_spellbook` |
| **`Reforged SlashBlade`** | ProudSoul ×2（＋刀身・鞘用 Blueprint も用意） | `slashblade_blade` + `slashblade_saya` + Rod（＋`catalyst_slashblade` は Koshirae で転写） |
| **`Blitz Gun`** | 鉄/鋼インゴット ×2 + 火薬 | Plate(Main) + Grip/Rod + `catalyst_kinetic_gun` |
| **`Resonance Gauntlet`** | *(Blueprint 不要・直接変換)* | `exhausted_glove` ＋ 任意金属 8 個分（PMW 時は 720mB 鋳造、未導入時は作業台/鍛冶台） |

### 3.3 Mekanic Core の生成と装着

MekaSuit の各部位を 3.1 の手順でカタリスト化します。鋳造では MekaSuit を鋳型に、鍛冶台ではベースに使います。どちらの経路でも元の MekaSuit を消費し、モジュール構成・蓄電量などのデータを対応する `catalyst_mekaplate_{helmet,chestplate,leggings,boots}` に保存します。

生成したカタリスト自体が **Mekanic Core** です。共通の Core 装着レシピで同じ部位の既存 SGear 防具に取り付けると、素材構成や Grade、Starcharged を引き継いだまま `mekanic` が有効になります。頭は頭、胴は胴、脚は脚、靴は靴の組み合わせで装着します。

### 3.4 Gem Core の生成と装着

ProjectE の Gem 防具を 3.1 の手順で各部位の `catalyst_gem_*` に変換し、カタリスト、Red Matter、`reconstruction_core` を作業台で合成して対応する Core を作ります。頭に `abyssal_core`、胸に `infernal_core`、脚に `gravity_core`、靴に `hurricane_core` を装着します。同じ防具に対応部位の Mekanic Core も、どちらの順でも装着できます。

---

## 4. 各外部 Mod 専用コア・素材レシピ（全15 Mod）

旧 TiCEX の醍醐味である「**各外部 Mod 固有のクラフト機構を攻略してコアを得る**」導線を維持します。

| Mod | 生成物 | クラフト機構 | レシピ概要（旧 TiCEX 準拠＋1.21.1 調整） |
| :--- | :--- | :--- | :--- |
| **Mekanism** | `radiation_shielding_core` | **Pressurized Reaction Chamber** | `reconstruction_core` ＋ ポロニウムペレット ＋ 水 |
| **Draconic Evolution** | `draconium` 〜 `chaotic_crystal` (4種) | **PMW 鋳造 / Recrystallizer・鍛冶台** | 各段階 DE コア ＋ `molten_reconstruction_core` 500mB（未導入時は `reconstruction_core`） |
| **Draconic Evolution** | `*_evolved_core` (4種) | **Fusion Crafting** | 前段階コア（Lv1 は `reconstruction_core`）＋ DE 各段階コア・エネルギーコア（16M 〜 1024M OP） |
| **Draconic Evolution** | `inject_core`（グリッド拡張） | **Fusion Crafting** | `reconstruction_core` ＋ Draconic 帯素材（256M OP） |
| **Re:Avaritia** | `celestial_core` | **Extreme Crafting (9×9)** | `reconstruction_core` ＋ Infinity Catalyst / Neutronium 系 |
| **Re:Avaritia** | `eternity_core` *(旧 `eternity` 適用用)* | **Extreme Crafting (9×9)** | `reconstruction_core` ＋ Infinity Ingot / Singularity 系（Grade/Starcharge 限界突破） |
| **Botania Revived** | `nectar_core` | **Mana Infusion** | `reconstruction_core` ＋ 触媒（焼成レンガ系）＋ 2000 マナ |
| **Botania Revived** | 古代の遺志 6 種 | *(Botania 既存ドロップ品)* | ボスドロップの 6 種の遺志をそのまま頭防具の `Adornment` / `Core` として装着 |
| **Apotheosis** | `overload_core` | **Apotheosis Enchanting Table** | `reconstruction_core` に高 Eterna / Quanta / Arcana 条件でエンチャント |
| **Apotheosis** | `override_core` | **Apotheosis Enchanting Table** | `overload_core` にさらに極限の Eterna / Quanta / Arcana 条件で強化 |
| **Ars Nouveau** | `alterative_core` | **Enchanting Apparatus** | `reconstruction_core` ＋ Source Gem / Ars 防具強化素材 |
| **Ars Nouveau** | `reactive_core` | **Enchanting Apparatus (`Reactive`)** | `reconstruction_core` に Reactive エンチャント＋スペルを付与 |
| **Create** | `cardboard_core` | **5×5 Mechanical Crafter** | 中央に `reconstruction_core`、周囲 24 マスに段ボール（Cardboard） |
| **Psi** | `psionizing_radiation_core` | **Trick: Greater Infusion** | Psimetal CAD で `reconstruction_core` を変換 |
| **Psi** | `socket` 拡張 | 作業台 / 鍛冶台 | `cad_socket_basic` を `psionizing_radiation` 装着済み装備へ追加入力（最大 5 回） |
| **SlashBlade: Resharped** | `konpaku_core` | 作業台（定形） | `reconstruction_core` ＋ ProudSoul (Tiny) ×4 |
| **CC: Tweaked** | `modem_core` *(新規アイテム化)* | 作業台（定形） | `reconstruction_core` ＋ Ender Modem（または Wireless Modem） |
| **ProjectE** | `abyssal_core`〜`hurricane_core` | 作業台（不定形） | 各部位の Gem 防具カタリスト ＋ Red Matter ＋ `reconstruction_core` |

---

## 5. `Core` 装着・合成・回収レシピ

別種無制限で装着できる `Core` 枠の運用レシピです。

### 5.1 基本の装着レシピ（作業台 or 鍛冶台）
- **単体 Core 装着**: `[SGear 装備] ＋ [各種 Core アイテム]` → 装備に Core を追加（例: `celestial_core`, `cardboard_core`, `radiation_shielding_core`, `modem_core`, `alterative_core`, `psionizing_radiation_core`, `endest_pearl`, `*_evolved_core`, `inject_core`, `nectar_core`, `eternity_core`）
  - **Mekanic Core** は `[SGear 防具] ＋ [同じ部位の MekaSuit カタリスト]` で装着する（3.3 参照）。
  - **Gem Core** は対応する部位の防具に装着し、Mekanic Core と同じ防具で併用できる（3.4 参照）。
  - ※段階制の `*_evolved_core`（Lv1→Lv4）や `alterative_core`（Lv1→Lv3）は、下位段階が装着済みであることを前提に上位へアップグレード。
- **媒体併用 Core 装着（特殊合成・鍛冶台または作業台）**:
  - **`embossment`**: `[SGear 装備] ＋ [4種ジオード/高ティア結晶] ＋ [任意素材の SGear パーツ ×1]` → パーツのステータスを入れず、トレイト 1 種のみ純粋抽出して `Embossment Core` として付与（再実行で上書き）。
  - **`overload`**（競合エンチャント解禁）: `[SGear 装備] ＋ [overload_core]` で解禁後、金床／専用レシピで競合エンチャント本を適用（または `[装備] ＋ [overload_core] ＋ [エンチャント本]` で直接合成）。
  - **`override`**（上限突破）: `[SGear 装備] ＋ [override_core] ＋ [エンチャント本]` → 最大 Lv 上限を突破して合成（上限はコンフィグ `overrideLevelLimit`）。
  - **`reactive`**: `[SGear 装備] ＋ [スペル付与済み reactive_core]` → Reactive スペルを転写。
  - **`sensor`** (Psi): `[Psi 化済みヘルメット] ＋ [Exosuit Sensor]` → 自動詠唱トリガーを登録。
  - **`konpaku` / `koshirae` / `hidden_proud`** (SlashBlade): 抜刀剣に対してそれぞれ `[konpaku_core + 本]` / `[catalyst_slashblade]` / `[#slashblade:proudsouls]` を適用。`koshirae` で引き継ぐ項目は 3.1 のカタリスト生成ルールに従う。

### 5.2 装備整備台と解体機

装備整備台（`sgex:gear_workbench`）は次の配置で作業台から製作できる。

| 左 | 中央 | 右 |
| --- | --- | --- |
| 鉄インゴット | ハサミ | 鉄インゴット |
| 銅インゴット | 作業台 | 銅インゴット |
| 磨かれた深層岩 | 空欄 | 磨かれた深層岩 |

左上に装備を入れ、一覧で対象を選択して「取り外す」を押す。返却品は左下に1個ずつ出る。画面を閉じると両方のスロットの中身がプレイヤーに戻る。所持品が満杯の場合は足元に落ちる。各プレイヤーの作業中のアイテムは共有されず、ホッパーには接続できない。

- 同じコアの重ね付けは1段階ずつ戻す。ティア固有のコアは現ティアのものを1個返す。
- DE は列と行でモジュールを選べる。拡張列にかかるモジュールがあれば Inject は外せない。Evolved を外す前には全モジュールを外す。
- Mekanism はユニット単体を指定できる。Mekanic コアを先に外す場合は残っているモジュールと充電量が触媒に移る。容量を超える場合は先に放電する。
- Ars Nouveau の糸は位置を指定して外す。魔導防具コアを外すと残りの糸はコア内の元防具に戻る。Psi は弾を抜いてからソケットを外す。
- Tip、Coating、Grip、Lining、追加の Binding などを取り外すと装備の性能が再計算される。主部品、柄、魔導書の Binding などの構造部品は残る。
- SGEX コアや連携モジュールなどの強化が残る装備は Silent Gear の解体機に投入できない。取り外し不可の Overload、Override がある装備は解体できない。
- 再構築装備の固有特性は解体を妨げない。Overcasting は再構築魔導書の固有特性で、後付けはできない。旧版の後付け分は効果を発揮せず、解体時に元の触媒を返す。
- 通常の解体機では再構築用の触媒を現在のデータで返却する。通常素材は Silent Gear の耐久値に応じた損失設定に従う。

---

## 6. ユーティリティレシピ（液体変換器）

| ブロック | クラフト構成案 | 備考 |
| :--- | :--- | :--- |
| **`fluid_transmuter`** | 銅インゴット ×4 ＋ ガラス/タンク ×2 ＋ バケツ/ディスペンサー ×1 ＋ **Crimson Iron（or PMW Foundry Brick タグ）** ×2 | TiC の Seared Brick 依存を排除。PMW 導入環境でも単体環境でも作成可能。 |

---

## 7. 細かいレシピ確認ポイント

このレシピ構想の中で、調整したい箇所があれば教えてください：
1. **`reconstruction_core` の中央素材**: `Azure Electrum`（中〜終盤入口）と `Crimson Steel`（中盤）のどちらのタイミングから TiCEX 要素を触れるようにしたいですか？
2. **PMW 未導入時の鍛冶台テンプレート (`reconstruction_template`)**: テンプレートを挟む形と、作業台で直接 `[装備 + reconstruction_core]` を合成する形、どちらが好みですか？
