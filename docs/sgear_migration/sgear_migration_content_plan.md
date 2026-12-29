# TiCEX → Silent Gear (1.21.1 NeoForge) コンテンツ移行・再設計方針書（確定版）

本ドキュメントは、TiCEX（1.20.1 / Tinkers' Construct アドオン）の中核を **Silent Gear（1.21.1 NeoForge）** へ差し替える際の **コンテンツ対応方針（確定版）** です。

---

## 1. 確定した基本方針

1. **ハイブリッド型（通常素材 ＋ 別種無制限の `Core` 枠）**
   - 金属・結晶などの素材は Silent Gear 標準の **Material（素材）** として組み込み、Grading / Starlight Charging / Synergy / Compound（複合素材）の恩恵を受けられるようにする。
   - 後付けの特殊能力（旧モディファイアのうちコア投入系）は、Silent Gear に **専用の `Core` パーツ枠** を新設して装着する。
   - **全盛りエンドゲーム体験の重視**: `Core` 枠は **別種の Core であれば枠数制限なく同時装着可能** とする（同種 Core の重複装着のみ不可／段階強化系は上位へ上書き）。
2. **Productive Metalworks との任意連携（デュアル導線）**
   - **Productive Metalworks 導入時**: Foundry で `molten_reconstruction_core` や独自合金を溶融・鋳造し、Casting Table でセラムカタリストを生成する（旧 TiCEX の製錬・鋳造体験を継承）。
   - **Productive Metalworks 未導入時**: 鍛冶台（Smithing Table）＋ Silent Gear の **Metal Alloyer / Recrystallizer / Starlight Charger** へシームレスにフォールバックし、Silent Gear 単体環境でも全コンテンツを遊べるようにする。
3. **ユーティリティのスリム化**
   - **RF 炉**: **廃止**（Productive Metalworks 標準の RF Heating Coil と役割重複のため）。
   - **液体変換器 (`fluid_transmuter`)**: **存続**（Productive Metalworks をはじめとする流体 Mod 環境でのタグユニファイ装置として維持）。
   - **SGear 向け新規ユーティリティ装置**: **追加しない**（本 Mod は装備・素材・他 Mod 連携に集中）。
4. **全 15 外部連携 Mod を初期計画に統合（1.21.1 ターゲット確定）**
   - **Re:Avaritia** / **[Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived)** / **SlashBlade: Resharped** / **TaCZ (1.21.1 NeoForge 公式版)** を含む全 15 Mod を初期計画へ組み込む。

---

## 2. 中核システムの翻訳方針

### 2.1 新設パーツ枠 `Core`（コア枠）
Silent Gear 既存のパーツ枠（`Main / Rod / Tip / Coating / Grip / Binding / Lining / Adornment`）に加え、他 Mod の特殊機能やルール改変を付与する **`Core` 枠** を新設します。

- **装着ルール**: 別種の Core であれば制限なく同時装着可能。エンドゲームに向けて複数の外部 Mod 能力を重ね掛けする TiCEX ならではの爽快感を維持する。
- **着脱・回収**: 作業台／鍛冶台で装着し、装備整備台で対象を選んで取り外す。SGEX の強化が残る装備は **Salvager** で解体できない。
- **役割分担**:
  - 基礎ステータス・素材トレイト → `Main / Tip / Coating / Lining / Adornment`（既存枠）
  - 特殊メカニクス・他 Mod 能力統合 → **`Core` 枠**（新設）

### 2.2 セラムカタリスト & 再構築（Rebirth）のフロー

| ステップ | Productive Metalworks 導入時 | 未導入時（フォールバック） |
| :--- | :--- | :--- |
| **1. 抽出（カタリスト化）** | Foundry で `Reconstruction Core` を溶融し、Casting Table に他 Mod 装備を置いて注ぎ **Catalyst パーツ** を鋳造。 | 鍛冶台（または専用レシピ）で「他 Mod 装備 ＋ `Reconstruction Core`」を合成して **Catalyst パーツ** を生成。 |
| **2. 設計図（Blueprint）** | 共通：専用装備を組み立てる場合は、対応する **Blueprint** を用意。 | 同左 |
| **3. 組み立て・装着** | 共通：専用装備は「Blueprint ＋ 素材パーツ ＋ Catalyst パーツ」で組み立て、保存されたデータ・属性と `Rebirth` を付与。MekaSuit の Catalyst は **Mekanic Core** として、Gem 防具の Catalyst は対応する **Gem Core** に加工して既存 SGear 防具に後付けする。両 Core は同じ防具に併用できる。 | 同左 |
| **4. 解体・再構築** | 共通：SGear の **Salvager** に対応。解体時に素材パーツだけでなく **Catalyst も NBT 保持のまま返却** し、高 Grade / Starcharged 素材への作り直しを快適にする。 | 同左 |

抜刀剣のカタリスト化では、鍛冶台と鋳造で同じ `shouldConsumeSlashblade` 設定を使います。既定では元の刀を残し、見た目（モデル・テクスチャ）と SA・SE のみを継承します。元の刀を消費する設定では、ProudSoul・Refine・エンチャントも継承します。 [レシピ構想書](./sgear_recipe_design.md)

### 2.3 スロット増加系・エンチャント系・Embossment の翻訳

| 旧要素 | コンテンツ翻訳方針（確定） |
| :--- | :--- |
| **`inject`** (DE) | `Core` 枠が別種無制限となったため、DE 連携の主役である **「DE モジュールグリッドの拡張（グリッド容量を広げてより多くの DE モジュールを積めるようにする）」** Core／アップグレードへ再定義。 |
| **`nectar`** (Botania) | **防具シナジー / 防御補正強化**（防具の Synergy 倍率アップ、または `Lining` / `Adornment` の効果増強）。 |
| **`eternity`** (Avaritia) | **限界突破（Over-Grade / Over-Starcharge）**（Grade `MAX` 超えの `EX` ランク化、または Starcharged 上限解放）。 |
| **`overload`** (Apotheosis) | **存続（Core 化・再定義）**。通常は排他・競合するエンチャント（例: ダメージ増加＋アンデッド特効、幸運＋シルクタッチ）の同時付与を解禁する Core として差別化。 |
| **`override`** (Apotheosis) | **存続（Core 化）**。バニラ／Apotheosis の最大レベル上限を超えたエンチャント合成（最大 Lv255 等）を維持。 |
| **`enchantment_supplier`** | **廃止**（SGear はバニラエンチャント標準対応のため不要）。 |
| **`apoth_supplier`** | **廃止**（SGear 装備の Apotheosis 標準互換へ統合）。 |
| **`embossment`** | **「純粋トレイト抽出 Core」として差別化**。素材の弱いステータスを混ぜずに、任意素材のトレイト 1 種だけを純粋移植できる Core にする。 |

---

## 3. 独自マテリアル（全12種）の SGear 配置方針

Silent Gear 標準素材（Tier 0〜4）の上位、**エンドゲーム帯（Tier 4〜6+）** として配置します。

| 素材 ID | ティア帯 | 生成導線（PMW 導入時 / 未導入時） | コンテンツ上の主役割・特色 |
| :--- | :-: | :--- | :--- |
| **`etheric`** | Tier 5 | Foundry 合金 / **Metal Alloyer** | 高 Synergy。`Sassy`（常時クリティカル）＋`Deflection`（無敵貫通）の攻撃特化素材。 |
| **`od`** | Tier 5 | Foundry 合金 / **Metal Alloyer** | `Afloat` / `Dungeon Master` / `Unravel`。探検・対人（防具剥ぎ取り）特化。 |
| **`astral`** | Tier 4〜5 | Foundry 合金 / **Starlight Charger** 加工 | **Starlight 連動素材**。Starcharged レベルが高いほど `Telescope` / `Planetarium` の性能や発動条件が強化される。 |
| **`reconstruction`** | Tier 3 | `molten_reconstruction_core` / `Reconstruction Core` | カタリスト専用素材（ステータス加算なし、`Rebirth` 付与）。 |
| **`draconium` 〜 `chaotic`** (4種) | Tier 4〜6 | DE コア＋再構築コア（Foundry 鋳造 / 鍛冶台・Recrystallizer） | **主軸は DE モジュール GUI 統合**。採用・装着した Tier に応じて **DE のアップグレードグリッド GUI** からエネルギー・採掘範囲・攻撃力・シールド等の DE モジュールを積めることが最大の価値。`Soul Rending` / `Dragon Force` / `Lacerating` は副次トレイトとして位置づけ。 |
| **`blazing` / `crystal_matrix` / `neutron` / `infinity`** (4種) | Tier 4〜6+ | Re:Avaritia 素材をそのまま SGear 素材化（PMW 導入時は溶融・鋳造にも対応） | `neutron` は防具・Lining/Coating 特化、`infinity` は最高位 Tier 6+（無限耐久・全能・超越・Cosmic 演出）。 |

---

## 4. 全57モディファイアの確定分類

### A. 素材トレイト（Material Trait）として維持（21種）
- **TiCEX 独自**: `deflection`, `sassy`, `afloat`, `dungeon_master`, `unravel`, `telescope`, `planetarium`
- **Draconic Evolution**（副次トレイト）: `soul_rending`, `dragon_force`。旧 TiCEX が素材に付与していた Tinkers' Construct 標準の `lacerating` も、出血トレイトとして再現する。21 種は旧 TiCEX の登録 ID を数えたもの。
- **Re:Avaritia**: `omnipotence`, `cosmic_unbreakable`, `cosmic_luck`, `bedrock_breaker`, `transcendental`, `condensing`, `dense`, `aftershock`, `skullfire`, `blazing_flame`, `blazing_fortune`（※説明文と実装の乖離を解消）
- **共通**: `rebirth`（カタリスト由来）

### B. 新設 `Core` パーツ枠で装着（18種・別種無制限）
- **コア**: `embossment`（純粋トレイト移植 Core）
- **Draconic Evolution**: `evolved`（4段階コア：Tier に応じた **DE モジュールグリッド GUI** と OP/FE ストレージを解放）
- **Mekanism**: `mekanic`（MekaSuit の部位別 Catalyst を同じ部位の SGear 防具に後付けする **Mekanic Core**。`MekaEdge` では固有トレイトとしても使用）、`radiation_shielding`（防具用 Core / または Lining 枠）
- **ProjectE**: `abyssal`（頭）, `infernal`（胸）, `gravity`（脚）, `hurricane`（靴）。各 Gem Core を対応する通常防具に後付けし、Mekanic Core と併用する。
- **Apotheosis**: `overload`（競合エンチャント解禁 Core）, `override`（最大Lv上限突破 Core）
- **Ars Nouveau**: `reactive`, `alterative`（防具スレッド統合 Core）
- **Psi**: `psionizing_radiation`, `socket`, `sensor`
- **Create**: `cardboard`（Create v6 段ボールステルス Core / または Lining 枠）
- **CC: Tweaked**: `modem`（胸当て用 Core）
- **Re:Avaritia**: `celestial`（ブーツ用 Core）, `endestshot`（弓用 Core）
- **SlashBlade**: `konpaku`, `koshirae`, `hidden_proud`（抜刀剣専用 Core / 継承要素）

### C. 専用再構築 Gear でのみ使う固有トレイト
- **Iron's Spells**: `overcasting`（`Revival Spellbook` 固有）
- **Curios**: `incomparable`（`Resonance Gauntlet` 固有）

### D. SGear 成長軸・既存枠へ翻訳（9種）
- **成長軸翻訳（3種）**:
  - `inject` (DE): **DE モジュールグリッド拡張**
  - `nectar` (Botania Revived): **防具シナジー / 防御補正強化**
  - `eternity` (Re:Avaritia): **Grade / Starcharge 限界突破**
- **Botania Revived 古代の遺志（6種）**: `ahrim`, `dharok`, `guthan`, `torag`, `verac`, `karil` → 頭防具の **`Adornment`（または `Core`）枠** で装着。

### E. 廃止・統合（3種）
- `enchantment_supplier`（SGear 標準で不要）
- `apoth_supplier`（SGear 標準互換へ統合）
- `cluster`（旧 TiCEX でもレシピ未公開。必要なら ProjectE 素材の採掘速度トレイトとして新規整理）

---

## 5. 全15外部連携 Mod 計画（1.21.1 NeoForge ターゲット確定）

| # | 連携対象 Mod（1.21.1 ターゲット） | 主なコンテンツ・SGear との融合ポイント |
| :-: | :--- | :--- |
| 1 | **Mekanism** (+ MekaWeapons / Generators) | **Mekanic Core**（MekaSuit の部位別 Catalyst から既存防具へ後付け）、`MekaEdge`、`Radiation Shielding`。高 Grade/Starcharged 素材ベース＋Mekanism モジュール全対応。 |
| 2 | **Draconic Evolution** | 4段階クリスタル＋`Evolved` Core による **DE モジュールグリッド GUI 統合**が主軸。`Inject` でグリッド容量拡張。 |
| 3 | **Re:Avaritia** | 4素材（Tier 4〜6+）, Cosmic 演出・翼モデル, `Celestial` / `EndestShot` Core, `Eternity`（Grade/Starcharge 限界突破）。 |
| 4 | **Botania Revived** | 古代の遺志 6種（頭 Adornment/Core）, `Nectar`（防具シナジー/防御強化）。 |
| 5 | **SlashBlade: Resharped** | `Reforged SlashBlade` Blueprint, 刀身/鞘パーツ＋鋳型（PMW導入時）, `Konpaku` / `Koshirae` / `Hidden Proud` 継承。 |
| 6 | **TaCZ (1.21.1 NeoForge 公式版)** | `Blitz Gun` Blueprint。銃撃・近接攻撃へ SGear のステータス・トレイト・クリティカルを統合。 |
| 7 | **Apotheosis** | `Overload` Core（競合エンチャント解禁）＋ `Override` Core（最大Lv上限突破）の 2 本立て。Affix/Gem は SGear 標準互換を活用。 |
| 8 | **Ars Nouveau** | `Reactive` Core, `Alterative` Core（防具スレッド・マナ統合）。 |
| 9 | **Iron's Spells 'n Spellbooks** | `Revival Spellbook` Blueprint, `Overcasting`（魔法火力への近接ステ＆トレイト統合）。 |
| 10 | **Curios API** | `Resonance Gauntlet` Blueprint, `Exhausted Glove`, `Incomparable`。SGear 標準 Curios 装備と同じ導線で運用。 |
| 11 | **Create** | `Cardboard` Core（Create v6 段ボールステルス）。 |
| 12 | **ProjectE** | 通常の SGear 防具に装着する 4 種 Gem Core（`abyssal/infernal/gravity/hurricane`）。Mekanic Core と併用可能。 |
| 13 | **Psi** | `Psionizing Radiation` Core, `Socket`, `Sensor`。任意 SGear 装備の CAD 化・自動詠唱防具化。 |
| 14 | **CC: Tweaked** | `Modem` Core, Lua プロパティ連携（各 Core/Trait の制御・状態取得）。 |
| 15 | **JEI** | 再構築・鋳造（PMW 導入時）・液体変換器のレシピ表示。 |
| + | **Productive Metalworks** *(任意連携)* | Foundry での溶融再構築コア・独自合金生成、Casting Table でのセラムカタリスト鋳造。未導入時は鍛冶台＋SGear 加工機へフォールバック。 |
