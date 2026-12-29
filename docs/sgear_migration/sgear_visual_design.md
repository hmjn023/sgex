# TiCEX → Silent Gear (1.21.1 NeoForge) テクスチャ・演出・ビジュアル設計書

機能・レシピ・素材・個別連携まで粗方固まったため、最後のコンテンツ領域である **テクスチャ資産・3D モデル・シェーダー演出・UI 表現** の方針を整理します。

---

## 1. テクスチャ資産の整理（流用 vs 新規）

### 1.1 既存 TiCEX からそのまま流用できる資産
- **素材アイテム・ブロック**: `etheric` / `od` / `astral` のインゴット・塊・ブロック、DE クリスタル 4 種
- **コア類**: `reconstruction_core` および既存の各種外部 Mod コア（`celestial_core`, `*_evolved_core`, `inject_core`, `radiation_shielding_core`, `overload_core`, `override_core`, `cardboard_core`, `psionizing_radiation_core`, `nectar_core`, `reactive_core`, `alterative_core`, `konpaku_core` 等）
- **カタリスト・専用装備・パーツ**: セラムカタリスト 14 種、`exhausted_glove`、`resonance_gauntlet`、抜刀剣パーツ（刀身・鞘）、`fluid_transmuter`
- **流体テクスチャ（PMW 連携時）**: `molten_reconstruction_core`、独自合金 3 種、Re:Avaritia 溶融金属 4 種

### 1.2 Silent Gear 化で新規追加・調整が必要なテクスチャ
- **専用 Blueprint**: Silent Gear 標準の青い設計図ベースに、各再構築装備（`MekaEdge`, `Revival Spellbook`, `Reforged SlashBlade` 系, `Blitz Gun`）のシルエットを載せて統一感を出す。
- **`reconstruction_template`**（鍛冶型・PMW 未導入時用）: バニラ鍛冶型シルエット＋再構築コアの紋様。
- **新規 Core アイテム**: `modem_core`（CC:Tweaked）、`eternity_core`（Re:Avaritia）など。既存のコアベース形状に各 Mod の象徴色・モチーフを載せてシリーズ感を統一。
- **独自装備のパーツレイヤー**: Silent Gear はグレースケールベースに素材色を動的乗算する方式のため、`MekaEdge` / `Revival Spellbook` / `Resonance Gauntlet` の各パーツ（Main / Lining / Catalyst 等）をグレースケールレイヤー化。Gem Core は通常の Silent Gear 防具に装着する。

---

## 2. Silent Gear 動的色掛け（素材カラー）＆ Armor Trim

Silent Gear では **素材ごとの代表カラー（HEX）** を定義するだけで、既存の全ツール・防具・Curios・Tip・Coating・Adornment に自動で色が乗ります（自由配合時は SGear 標準で混色・ブレンドされます）。

| 素材 ID | イメージカラー / 質感 | Armor Trim 対応 |
| :--- | :--- | :---: |
| **`etheric`** | 淡いシアン〜エメラルドグリーン（幻想的・発光感） | ○ |
| **`od`** | 深い赤紫〜クリムゾン（神秘的・暗所映え） | ○ *(追加推奨)* |
| **`astral`** | 深い群青〜星光の淡い青白（星光・夜空感） | ○ *(追加推奨)* |
| **`draconium`** | 鮮やかなパープル（DE 準拠） | ○ |
| **`wyvern`** | 深いマゼンタ〜ダークパープル（DE 準拠） | ○ |
| **`draconic`** | 輝くオレンジ〜ゴールド（DE 準拠） | ○ |
| **`chaotic`** | 漆黒＋深紅の脈動アクセント（DE 準拠） | ○ |
| **`blazing`** | 灼熱のオレンジ〜イエロー（炎上感） | — |
| **`crystal_matrix`** | 透明感のある水色〜アイスブルー（結晶光沢） | — |
| **`neutron`** | 暗いガンメタリック〜重厚な銀灰（重装感） | — |
| **`infinity`** | 虹色＋Cosmic シェーダー（宇宙模様） | ○ |

---

## 3. 特殊シェーダー・3D モデル演出の継承方針

旧 TiCEX のビジュアル面の目玉だった特殊演出は、クライアント設定（`useShader` / `useArmorModel` / `showToolIcon`）で ON/OFF 可能な形で継承します。

| 対象 | 演出内容 | Silent Gear での見せ方・ポイント |
| :--- | :--- | :--- |
| **Re:Avaritia (`infinity`)** | **Cosmic シェーダー**（宇宙・星空アニメ）<br>**Transcendental 翼 3D モデル** | ・`infinity` を含むパーツに Cosmic シェーダーを適用（ツール・防具・3D 抜刀剣）。<br>・`Transcendental` 発動防具の飛行時に背中に発光翼 3D モデルを描画。 |
| **Draconic Evolution** | **DE Trace シェーダー**（エネルギー脈動・発光ライン） | ・DE クリスタル素材または `Evolved Core` 装着装備に、Tier カラー（紫/マゼンタ/橙/赤黒）の脈動発光オーバーレイを描画。 |
| **Mekanism** | **MekaSuit 3D 防具モジュール**＋**放電エフェクト**＋**HUD** | ・**Mekanic Core 装着時の 2 層描画**: 装着先の SGear 防具モデル（素材色・混色・Trim・シェーダー適用）に、搭載中の MekaSuit 3D モジュール（ジェットパック・エリトラ・`Mekanism: Generators` ソーラーヘルメット等）を重ねて描画。<br>・`MekaEdge` の攻撃・採掘時に放電演出。 |
| **SlashBlade: Resharped** | **3D OBJ 抜刀剣モデル**＋**パーツ別素材色/シェーダー反映** | ・刀身・鞘・柄それぞれに SGear の素材カラー（複合素材なら混色）や Cosmic / Trace シェーダーを反映。<br>・`Koshirae` 適用時は元抜刀剣のモデル・テクスチャを転写しつつ、インベントリアイコンに再構築装飾を表示。 |
| **TaCZ (`Blitz Gun`)** | **アイコン再構築装飾** | ・3D 銃モデル・ADS・リロード演出は TaCZ 本来の見た目を維持。<br>・インベントリアイコンに再構築フレーム/バッジを重ねて一目で識別可能に。 |
| **Curios (`Resonance Gauntlet`)** | **背後の回転浮遊ツール 3D 描画**＋**射出エフェクト** | ・格納された最大 6 本の SGear 装備をプレイヤー周囲に回転浮遊描画。<br>・発射時は格納ツールそのものがホーミング飛翔する視覚演出を維持。 |
| **`Core` 装着の視認性** *(SGear 新規)* | **ツールチップ＆アイコン演出** | ・複数装着した `Core` の一覧をツールチップで分かりやすく色分け表示。<br>・装着中 Core に応じたアイコン隅の小さな装飾（またはエンチャント風の微光）で「全部盛り装備」の特別感を演出。 |

---

## 4. クライアント設定（見た目周り）

旧 TiCEX の 3 項目をそのまま引き継ぎ、軽量化や他シェーダー Mod（Iris / Oculus 等）との競合回避に備えます：
- `useShader`（既定 `true`）: Cosmic / DE Trace 等のカスタムシェーダー描画
- `useArmorModel`（既定 `true`）: Mekanic Core 装着防具の 3D モジュールや Transcendental 翼などの追加防具モデル描画
- `showToolIcon`（既定 `true`）: 再構築装備（`Reforged SlashBlade`, `Blitz Gun` 等）へのアイコン装飾表示

---

## 5. 見た目周りで確認しておきたい点

1. **合金に `infinity` を混ぜたときの Cosmic シェーダー**: `infinity` が 1 個でも混ざっていれば Cosmic シェーダーを発動させるか、それとも「メインに純粋な `infinity` を使ったときだけ（または比率が高いときだけ）」にするか？
2. **Armor Trim**: 旧 TiCEX の 6 種に加えて、`od` と `astral` も Armor Trim 対応に含めてよいか？
3. **重めの 3D/シェーダー演出の優先度**: 最初は「SGear 標準の色掛け＋既存テクスチャ流用」で動く状態にし、Cosmic / Trace / 翼 / 浮遊ツールなどの特殊レンダリングを仕上げとして乗せる進め方でよいか？
