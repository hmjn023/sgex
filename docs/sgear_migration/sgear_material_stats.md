# TiCEX → Silent Gear (1.21.1 NeoForge) 素材ステータス設計書

Silent Gear（SGear）は **素のステータス × Grade（最大 MAX）× Starlight Charging（Starcharged I〜III）× Synergy × パーツ補正** で最終性能が大きく伸びるため、旧 TiCEX の個性を保ちつつ **SGear 標準最高峰（Tyrian Steel / Tier 4）をベンチマークとした適正な数値帯** で全 12 素材を設計しています。

---

## 1. ベンチマーク（Silent Gear 標準の高ティア素材）

比較の基準となるバニラ・SGear 標準素材の目安値です。

| 素材（参考） | Tier | ツール耐久 | 採掘速度 | 近接攻撃 | 魔法攻撃 | 防具耐久係数 | 防御合計 | 防具強度 | KB耐性 | Rarity | Charging適性 |
| :--- | :-: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| **Netherite** | 4 | 2,031 | 9.0 | 4.0 | 1.0 | 37 | 20 | 3.0 | 0.4 | 70 | 1.0 |
| **Crimson Steel** | 3〜4 | 2,400 | 8.0 | 5.0 | 2.0 | 42 | 22 | 2.0 | 0.2 | 80 | 1.1 |
| **Azure Electrum** | 3〜4 | 1,259 | 11.0 | 3.5 | 5.0 | 32 | 18 | 1.0 | 0.0 | 85 | 1.3 |
| **Tyrian Steel** *(標準最高峰)* | 4 | 3,652 | 12.0 | 6.0 | 3.0 | 58 | 26 | 3.5 | 0.4 | 100 | 1.2 |

---

## 2. 全12マテリアル `Main`（本体）ステータス一覧

### 2.1 ツール・武器・魔法・遠距離ステータス

| 素材 ID | Tier | 採掘Lv | 耐久 | 採掘速度 | 近接攻撃 | 魔法攻撃 | 攻撃速度 | 遠距離ダメ | 遠距離速度 | エンチャ適性 | Rarity | Charging適性 |
| :--- | :-: | :---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| **`reconstruction`** | 3 | — | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 50 | 0.0 |
| **`astral`** | 4〜5 | Diamond | 1,400 | 8.5 | 4.5 | **8.0** | +0.1 | +2.5 | +0.25 | 28 | 105 | **2.2** |
| **`od`** | 5 | Netherite | 2,600 | 7.5 | 4.5 | 3.5 | +0.0 | +3.0 | +0.35 | 20 | 110 | 1.2 |
| **`etheric`** | 5 | Netherite | 2,900 | 9.5 | **8.5** | 6.0 | +0.2 | +4.0 | +0.20 | 24 | 120 | 1.4 |
| **`draconium`** *(DE)* | 4 | Netherite | 1,200 | 8.5 | 5.0 | 3.0 | 0.0 | +2.0 | +0.10 | 20 | 95 | 1.2 |
| **`wyvern`** *(DE)* | 5 | Netherite | 2,000 | 10.5 | 6.5 | 4.5 | +0.1 | +3.0 | +0.15 | 25 | 115 | 1.4 |
| **`draconic`** *(DE)* | 5〜6 | Netherite | 3,000 | 12.5 | 8.0 | 6.0 | +0.2 | +4.5 | +0.25 | 30 | 135 | 1.6 |
| **`chaotic`** *(DE)* | 6 | Netherite | 4,500 | 15.0 | 10.0 | 8.0 | +0.3 | +6.0 | +0.35 | 35 | 160 | 1.8 |
| **`blazing`** *(Avaritia)* | 4〜5 | Diamond | 2,800 | 10.5 | 6.5 | 4.0 | +0.1 | +3.0 | +0.10 | 22 | 110 | 1.3 |
| **`crystal_matrix`** *(Avaritia)* | 5 | Netherite | 3,800 | 13.5 | 8.0 | 7.5 | +0.2 | +4.5 | +0.30 | 28 | 130 | 1.6 |
| **`neutron`** *(Avaritia)* | 5 | *(防具専用)* | — | — | — | — | — | — | — | 20 | 135 | 1.2 |
| **`infinity`** *(Avaritia)* | 6+ | **Infinity** | **9,999** | **999.0** | **999.0** | **999.0** | **+2.0** | **+99.0** | **+2.00** | **100** | **250** | **3.0** |

> [!NOTE]
> - **DE 4種（`draconium`〜`chaotic`）**: 主役は GUI から積む DE モジュール群であるため、素の値は Tyrian Steel を起点に素直な段階成長に抑え、モジュール搭載で真価を発揮するバランスにしています。
> - **`astral`**: 素の耐久・近接は控えめですが、`magic_damage`（8.0）と `charging_value`（**2.2**）を突出させ、Starlight Charger ＆ 魔法武器（`Revival Spellbook` 等）での最強候補にしています。
> - **`od`**: 素の近接（4.5）は控えめですが、`afloat` / `dungeon_master`（条件付き +5）と `unravel`（防具剥ぎ取り）が乗ることで真価を発揮します。

### 2.2 防具ステータス（`Main` として防具に使用時）

| 素材 ID | 対応 | 防具耐久係数 | 防御合計 [頭/胴/脚/靴] | 防具強度 | KB耐性 (全身) | 備考 |
| :--- | :-: | ---: | :--- | ---: | ---: | :--- |
| **`astral`** | ○ *(軽量)* | 30 | 18 [3 / 6 / 5 / 4] | 1.5 | 0.0 | 魔法・Starlight 向け。主に `Lining` / `Adornment` で活躍 |
| **`od`** | ○ | 50 | 24 [4 / 8 / 7 / 5] | 3.0 | 0.2 | 探検・機動力寄り |
| **`etheric`** | ○ | 54 | 26 [4 / 9 / 8 / 5] | 3.5 | 0.2 | 高 Synergy 攻撃防具向け |
| **`draconium`** | ○ | 42 | 22 [3 / 8 / 7 / 4] | 2.5 | 0.2 | DE 防具モジュール GUI 基盤（Tier 1） |
| **`wyvern`** | ○ | 56 | 26 [4 / 9 / 8 / 5] | 3.5 | 0.4 | DE 防具モジュール GUI 基盤（Tier 2） |
| **`draconic`** | ○ | 72 | 30 [5 / 10 / 9 / 6] | 5.0 | 0.6 | DE 防具モジュール GUI 基盤（Tier 3） |
| **`chaotic`** | ○ | 96 | 36 [6 / 12 / 11 / 7] | 7.0 | 0.8 | DE 防具モジュール GUI 基盤（Tier 4） |
| **`blazing`** | ○ | 52 | 24 [4 / 8 / 7 / 5] | 3.0 | 0.2 | 耐火・反撃寄り |
| **`crystal_matrix`** | ○ | 68 | 28 [5 / 9 / 8 / 6] | 4.5 | 0.4 | バランス最上位帯 |
| **`neutron`** | **◎ (特化)** | **120** | **34** [5 / 12 / 10 / 7] | **10.0** | **1.0** | 超高耐久・不動の重装防具素材 |
| **`infinity`** | **◎ (規格外)** | **999** | **64** [10 / 24 / 19 / 11] | **15.0** | **1.0** | `Transcendental`＋無敵・翼モデル |

---

## 3. サブパーツ（`Rod / Tip / Coating / Binding / Adornment / Lining`）対応方針

Silent Gear の「パーツ組み合わせの面白さ」を引き出すため、各素材に明確なサブパーツ適正を設定します。

| 素材 ID | `Rod`（柄） | `Tip`（先端） | `Coating`（表面） | `Adornment`（宝石装飾） | `Lining`（防具裏地） | サブパーツとしての個性 |
| :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| **`etheric`** | ○ | ○ | ○ | — | — | **ハイリスク柄**: `Rod` 時は旧 TiC の個性を継ぎ **耐久 ×0.55** になる代わりに **近接 ×1.35 / 攻速 ×1.25** の攻撃特化柄。 |
| **`od`** | ○ | ○ | — | — | ○ | **技巧柄**: `Rod` 時は **採掘速度 ×1.50 / 耐久 ×1.0**。`Lining` で防具にも探検トレイトを乗せられる。 |
| **`astral`** | ○ | — | ○ | **◎** | ○ | **星光装飾**: `Adornment` / `Coating` に付けると高い `charging_value` と `Telescope` / `Planetarium` を手軽に移植可能。 |
| **`draconium`〜`chaotic`** | ○ | ○ | — | **◎** | — | クリスタル素材のため **`Adornment` に最適**。DE 武器の `Rod` や通常装備の `Adornment` で DE 特性・GUI 連携を付与。 |
| **`blazing`** | ○ | ○ | ○ | — | — | `Coating` / `Tip` で手軽に炎上（`Blazing Flame`）＆ウィザースケルトン頭狩り（`Skullfire`）を付与。 |
| **`crystal_matrix`** | ○ | **◎** | ○ | ○ | — | **`Tip` 最強候補**: `Tip` で **耐久 +600 / 採掘速度 +3.0 / 近接 +2.0 / 岩盤破壊** を付与。 |
| **`neutron`** | — | — | **◎** | — | **◎** | **重装コーティング／裏地**: 任意の防具に `Coating` または `Lining` で貼ることで超耐久＋KB耐性＋`Condensing` を付与。 |
| **`infinity`** | ○ | ○ | ○ | ○ | ○ | 全パーツ対応の最終規格外素材（耐久・速度・攻撃倍率すべて極大）。 |

---

## 4. 素材別トレイト割り当てまとめ

| 素材 ID | ツール / 武器系トレイト | 防具系トレイト |
| :--- | :--- | :--- |
| **`reconstruction`** | `rebirth` | `rebirth` |
| **`astral`** | `telescope`, `planetarium` | `telescope` |
| **`od`** | `afloat`, `dungeon_master`, `unravel` | `afloat`, `dungeon_master` |
| **`etheric`** | `sassy`, `deflection` | `sassy` |
| **`draconium`〜`chaotic`** | `soul_rending` (I〜III), `dragon_force` (I〜IV), `lacerating` (I〜III) *(※主役は DE モジュール GUI)* | `lacerating` *(※主役は DE モジュール GUI)* |
| **`blazing`** | `skullfire`, `blazing_flame`, `blazing_fortune` *(炎上＋幸運)* | `blazing_flame` |
| **`crystal_matrix`** | `aftershock`, `bedrock_breaker` | `aftershock` |
| **`neutron`** | — | `condensing`, `dense` |
| **`infinity`** | `omnipotence`, `cosmic_luck`, `cosmic_unbreakable`, `bedrock_breaker` | `transcendental`, `cosmic_unbreakable` |

---

## 5. Silent Gear 合金・複合素材システム（Compound Material）での扱い

Silent Gear の自由配合システム（**Metal Alloyer** / **Recrystallizer** / **Super Mixer**）に対しては、「全盛りエンドゲーム体験」を一貫させるため以下の通りとします。

| 素材グループ | 対象カテゴリ | 自由配合（Alloyer / Recrystallizer / Super Mixer） | 挙動・備考 |
| :--- | :--- | :---: | :--- |
| **`etheric` / `od` / `astral`** | 金属 (`metal`) | **◎ 対応** | Metal Alloyer で他の金属（Tyrian Steel 等）やお互い同士と自由に複合インゴット化可能。Super Mixer による宝石との異種混合も可。 |
| **`blazing` / `crystal_matrix`** | 金属 (`metal`) | **◎ 対応** | 同上。トレイト合体＋Grading / Starlight による最強複合素材づくりが可能。 |
| **`infinity`** | 金属 (`metal`) | **◎ 対応（制限なし）** | 水増し・全盛り上等の方針とし、`infinity` を混ぜた複合インゴットや Super Mixer 合金でも `Omnipotence` / `Transcendental` 等の最強トレイトを制限なく継承。 |
| **`neutron`** | 金属 (`metal` / 防具特化) | **○ 対応（防具向け）** | Metal Alloyer 等での配合を許可。防具に使えば高耐久・KB耐性・`Condensing` が活きる（ツールに混ぜた場合は防具専用のためツールステータスへの貢献はなし）。 |
| **`draconium`〜`chaotic`** (4種) | 宝石・結晶 (`gem`) | **◎ 対応** | **Recrystallizer** で他宝石や他 Tier クリスタルと Hybrid Gem 化、および **Super Mixer** で金属と異種混合可能（DE モジュール GUI 本体は `Evolved Core` 側が担うため合金化しても 100% 維持）。 |
| **`reconstruction`** | カタリスト専用 | **× 投入不可** | ステータス 0 の再構築マーカー専用素材のため、自由配合からは除外。 |

> [!NOTE]
> 自由配合時のトレイト継承・レベル計算（配合比率による薄まり等）は **一旦 Silent Gear 標準仕様に準拠** する（「純度重視 vs 全部盛り」の駆け引きを活かしつつ、Core 枠の能力は合金化の影響を受けない）。

---

## 6. ステータス設計の位置づけ（確定メモ）

- 本 Mod のエンドゲーム素材は **トレイト・Core・他 Mod ギミック（`omnipotence`, `deflection`, DE モジュール GUI 等）が性能の主役** であり、特に `infinity` 等は素の数値そのものに厳密なバランス上の意味は薄い。
- したがって、上記の数値は「**Silent Gear のティア感と素材ごとの役割（星光/魔法寄り・火力寄り・重装寄り・DE 段階・Avaritia 規格外）が直感的に伝わる初期基準値**」として確定し、実装後の細かい手触りはデータパック JSON 側で調整可能とする。
