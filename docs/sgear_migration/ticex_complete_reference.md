# TiCEX (Tinkers' Construct EX) 全要素網羅リファレンス

- **対象リポジトリ**: `https://github.com/mofumofumoffy/ticex`
- **対象バージョン**: Minecraft 1.20.1 / Forge / Tinkers' Construct アドオン（前提: `tconstruct`, `addonapi`）
- **Mod ID**: `ticex`
- **検証方法**: ソースコード・データ生成・Mixin設定・翻訳ファイルと全登録IDのマスターチェックリスト照合済み

---

## 目次

1. [概要・全体統計サマリ](#1-概要全体統計サマリ)
2. [アーキテクチャ・モジュール構成（全18モジュール＋ソフト連携）](#2-アーキテクチャモジュール構成全18モジュールソフト連携)
3. [コアシステム・基本メカニズム](#3-コアシステム基本メカニズム)
4. [全登録要素カタログ（アイテム・ブロック・流体・エンティティ・その他）](#4-全登録要素カタログアイテムブロック流体エンティティその他)
5. [コンフィグ全設定項目（全20項目）](#5-コンフィグ全設定項目全20項目)
6. [独自ツール・アーマー全種（7定義・13アイテム）とレシピ系統](#6-独自ツールアーマー全種7定義13アイテムとレシピ系統)
7. [全マテリアル詳細（全12種）](#7-全マテリアル詳細全12種)
8. [全モディファイア詳細（全57種）](#8-全モディファイア詳細全57種)
9. [全外部Mod連携詳細（15モジュール＋ソフト連携）](#9-全外部mod連携詳細15モジュールソフト連携)
10. [全Mixin一覧（11設定ファイル・全56クラス）](#10-全mixin一覧11設定ファイル全56クラス)
11. [実装とドキュメント（README / Wiki / lang）の差異・注意点](#11-実装とドキュメントreadme--wiki--langの差異注意点)

---

## 1. 概要・全体統計サマリ

**TiCEX** は、多様な外部 Mod のエンドゲーム装備・能力を Tinkers' Construct のツール・防具・モディファイア体系へ統合（「再構築 / セラム化」）するとともに、独自合金・RF 炉・液体変換器などの拡張要素を提供する大規模アドオンです。

| カテゴリ | 正確なカウント | 内訳・備考 |
| --- | ---: | --- |
| **モジュール** (`TicEXModuleProvider`) | **18** | コア 3（`default`, `default_material`, `default_utility`）＋外部 Mod 連携 15 |
| **ソフト連携** (`ModList` / 条件レシピ) | **5** | `mekaweapons`, `mekanismgenerators`, `sakuratinker`, `attributeslib`, `srelic` |
| **アイテム** | **64** / **72** / **80** | 純粋アイテム 64 / `ITEMS`登録計 72（+BlockItem 8） / Forge総登録計 80（+流体バケツ 8）※うち3種は `mekaweapons` 条件付き |
| **ブロック** | **8**（流体含め **15**） | 素材ブロック 3 + 機能ブロック 5 + 流体ブロック 7 |
| **ブロックエンティティ** | **2** | `ticex:rf_furnace_entity`, `ticex:fluid_transmuter` |
| **流体** | **28** | `UnplaceableFluid` 21（再構築コア1 + RF炉燃料20）+ `FlowingFluid` 7 |
| **エンティティ** | **4** | `reforged_slashblade`, `endestshot`, `resonance_tool`, `mekanic`（`mekaweapons`条件付き） |
| **ツール / アーマー** | **5ツール + 2アーマーセット（8部位）** | `ToolDefinition` 7（ツール5 + アーマー2）、アイテム計 13 |
| **マテリアル** | **12** | TiCEX独自 4 + Avaritia 4 + Draconic Evolution 4（うち Armor Trim 対応 6） |
| **モディファイア** | **57** | Static（Javaクラス実装）37 + Dynamic（JSON定義）20（うち除去不可 11、未公開レシピ 1） |
| **Mixin** | **56**（11設定ファイル） | 共通 43 + クライアント 13（`ticex.curios.mixins.json` は 0 件） |
| **レシピ JSON** | **249** | datagen 生成 247 + 手書き 2（`alterative_core.json`, `catalyst_slashblade_srelic.json`） |
| **コンフィグ項目** | **20** | `ticex-common.toml` 10 + `ticex-more-config.toml` 7 + `ticex-client.toml` 3（+モジュール個別トグル） |
| **その他システム要素** | — | Attributes 2 / MenuTypes 2 / RecipeSerializers 5 / ModifierHooks 5 / DamageTypes 4 / CreativeTab 1 / HarvestTier 1 / Advancement 1 / KeyMapping 1 / Network Packets 4 |

---

## 2. アーキテクチャ・モジュール構成（全18モジュール＋ソフト連携）

エントリーポイント `TicEX.java` は `TicEXConfig.registerConfig(context)` と各種 `DeferredRegister`（`TicEXRegistry`）を登録し、`AddonAPI`（`AddonModuleRegistry` / `TicEXModuleProvider`）を通じて前提 Mod の存在と `ticex-common.toml` のトグルに基づき各モジュールをロードします。

### 2.1 登録モジュール一覧（18モジュール）

| # | モジュール ID | 表示名 | 実装クラス | 必須 Mod | 優先度 | 区分 |
| :-: | :--- | :--- | :--- | :--- | :-: | :--- |
| 1 | `default` | Default | `TicEXModule` | `tconstruct` | 10 | コア必須 (`forced=true`) |
| 2 | `default_material` | TiCEX Original Materials and Modifiers | `TicEXMaterialModule` | `tconstruct` | 9 | コア（素材・特性） |
| 3 | `default_utility` | TiCEX Original Utilities | `TicEXUtilityModule` | `tconstruct` | 9 | コア（RF炉・変換器） |
| 4 | `avaritia_compat` | Avaritia Compat | `TicEXAvaritiaModule` | `tconstruct`, `avaritia` | 0 | 外部連携 |
| 5 | `mekanism_compat` | Mekanism Compat | `TicEXMekanismModule` | `tconstruct`, `mekanism` | 0 | 外部連携 |
| 6 | `draconicevolution_compat` | Draconic Evolution Compat | `TicEXDEModule` | `tconstruct`, `draconicevolution` | 0 | 外部連携 |
| 7 | `slashblade_compat` | SlashBlade Compat | `TicEXSlashBladeModule` | `tconstruct`, `slashblade` | 0 | 外部連携 |
| 8 | `apotheosis_compat` | Apotheosis Compat | `TicEXApotheosisModule` | `tconstruct`, `apotheosis` | 0 | 外部連携 |
| 9 | `tacz_compat` | TaCz Compat | `TicEXTaczModule` | `tconstruct`, `tacz` | 0 | 外部連携 |
| 10 | `create_compat` | Create Compat | `TicEXCreateModule` | `tconstruct`, `create` | 0 | 外部連携 |
| 11 | `irons_spellbooks_compat` | Iron's Spells n' Spellbooks Compat | `TicEXIronsModule` | `tconstruct`, `irons_spellbooks` | 0 | 外部連携 |
| 12 | `projecte_compat` | ProjectE Compat | `TicEXPEModule` | `tconstruct`, `projecte` | 0 | 外部連携 |
| 13 | `computercraft_compat` | CC:Tweaked Compat | `TicEXCCModule` | `tconstruct`, `computercraft` | -5 | 外部連携 |
| 14 | `psi_compat` | Psi Compat | `TicEXPsiModule` | `tconstruct`, `psi` | 0 | 外部連携 |
| 15 | `curios_compat` | Curios API Compat | `TicEXCuriosModule` | `tconstruct`, `curios` | 0 | 外部連携 |
| 16 | `botania_compat` | Botania Compat | `TicEXBotaniaModule` | `tconstruct`, `botania` | 0 | 外部連携 |
| 17 | `ars_compat` | Ars Nouveau Compat | `TicEXArsModule` | `tconstruct`, `ars_nouveau` | 0 | 外部連携 |
| 18 | `jei_compat` | JEI Compat | `TicEXJeiModule` | `tconstruct`, `jei` | -10 | 外部連携（クライアント） |

### 2.2 ソフト連携（`ModList.get().isLoaded` / 条件付きレシピ）
- **`mekaweapons`**: `TicEXMekanismModule` 内で `catalyst_meka_tana`, `catalyst_meka_bow`, `mekanic_arrow`, エンティティ `ticex:mekanic` を追加登録し、Meka-Tana / Meka-Bow のモジュール（攻撃増幅・連射・エネルギー矢等）を統合。
- **`mekanismgenerators`**: `TicEXMekanismModule` クライアント側で `solar_helmet`（`SOLAR_RECHARGING_UNIT`）の 3D 防具モジュールモデルを追加登録。
- **`sakuratinker`**: `TicEXAvaritiaModule` クライアント側で `sakuratinker:infinity` に Cosmic シェーダー、`sakuratinker:eternity` に翼アーマーモデルを追加適用。
- **`attributeslib`** (Apothic Attributes): `TicEXApotheosisUtils` で `CREATIVE_FLIGHT` 属性併用による飛行制御に対応。
- **`srelic`** (SlashBlade 派生): 手書きレシピ `catalyst_slashblade_srelic.json` により `srelic:srelic_slashblade` から `catalyst_slashblade` を鋳造可能。

---

## 3. コアシステム・基本メカニズム

### 3.1 RF 炉 (RF Furnace)
乾式製錬炉（Smeltery）/ 鋳造炉（Foundry）の燃料タンクとして使用できる RF 駆動加熱ユニット（`RFFurnaceBlock` / `RFFurnaceBlockEntity`）。
- **タンク仕様**: 容量 1000 mB。外部からの `drain` を拒否し、純粋に燃料ソースとして機能。
- **発熱計算**: 毎 tick 最大 1000 RF 消費。最大入力レート `RF_FURNACE_RATE_CAPACITY`（既定 `100000` RF/t）に対する供給割合 `rate` から指数曲線 `fuelIndex = Math.round(20 * (1 - exp(-π * rate)))`（0〜20）を算出し、`1〜20` のとき `ticex:rf_furnace_fuel_{fuelIndex - 1}` を 1000 mB 充填する。クリエイティブ版は常時 `rf_furnace_fuel_19`。
- **20 段階仮想燃料性能**（各 50 mB / 150 tick、速度レート `5 * i + 5` = `0.5x 〜 10.0x`）:
  - `0` (`Basic` / 基礎): 20℃ / 0.5x 〜 `5` (`Outstanding` / 傑出せし): 902℃ / 3.0x 〜 `10` (`Superior` / 至高の): 3036℃ / 5.5x 〜 `15` (`Unparalleled` / 圧倒的な): 6397℃ / 8.0x 〜 `19` (`Omnipotent` / 全能の): 10000℃ / 10.0x。
  - `ticex-more-config.toml` で各段階の温度・速度を上書き可能（`MeltingFuelMixin`）。

### 3.2 液体変換器 (Fluid Transmuter)
同一の流体タグを共有する複数 Mod の流体同士を循環変換（ユニファイ）する小型マルチブロック装置（`FluidTransmuterBlock` / `FluidTransmuterBlockEntity`）。
- **構造**: 下側に燃料タンク（`#tconstruct:fuel_tanks`、固体燃料対応）、側面・上側に入力タンク（`#ticex:transmuter_tank`、既定で `#tconstruct:alloyer_tanks` を含む）。本体出力タンクは `INGOT_TANK` 容量。
- **変換解決 (`FluidTransmutationResolver`)**: データパック同期時に全流体タグを走査し、`fluid_transmuter_patterns`（既定 `["forge:"]`）に一致かつ `fluid_transmuter_exclude_patterns`（既定 `["forge:water", "forge:lava"]`）に非該当のタグでソース流体が 2 種以上あれば `fluid[0] → fluid[1] → ... → fluid[0]` の循環ペアを生成。4 tick ごとに燃料 1 消費で最大 20 mB を変換。
- **GUI / JEI**: `ticex:fluid_transmuter` メニューからバケツ等でタンク直接操作可。JEI 連携時は専用カテゴリ `ticex:fluid_transmutation` とタンククリック参照に対応。

### 3.3 セラムカタリスト (Seram Catalyst) ＆ 再構築 (Rebirth)
他 Mod の装備を Tinkers' Construct のパーツ・ツールへ変換する中核機構。
1. **カタリスト鋳造 (`ticex:embossment_casting`)**: 鋳造テーブルで他 Mod 装備を型（消費）とし、`molten_reconstruction_core`（再構築のせせらぎ）を注ぐことで、元アイテムの全 NBT を `"embossed"` タグに保存した `CatalystItem`（素材 `ticex:reconstruction`）を生成。
2. **エンボス構築 (`ticex:embossment_building`)**: ティンカーズステーションで組み立て時、`TicEXUtils.applyCatalystEmbossment` により `"embossed"` の NBT・属性（Curios 導入時は Curios 属性含む）を完成ツールへ継承し、`ticex:rebirth` を自動付与。
3. **独自マテリアル統計タイプ (`CatalystMaterialStatsType`)**: 新規 `SlotType` は追加せず、ステータス加算なしの専用 `MaterialStatType`（`ticex:seram` および全 14 種の `ticex:catalyst_*`）を動的登録し、`ticex:reconstruction` 素材へ割り当てる。

### 3.4 Embossment（エンボス）機構
1. **パーツ特性エンボス (`ModifierEmbossment` + `EmbossmentMaterialCapability`)**: 耐久ありツール + 4 種ジオード各 1 + 任意のツールパーツ 1（スロットレス）で、パーツ素材・統計種別の全トレイトをツールへ 1 つだけ移植（再実行時は前の特性と置換）。
2. **汎用エンボスフック (`TicEXModifierHooks.EMBOSSMENT`)**: `embossment_modifier` / `single_embossment_modifier` レシピから呼ばれ、投入アイテムの NBT・エンチャント・能力をツールへ直接転写する汎用拡張点（`konpaku`, `koshirae`, `hidden_proud`, `overload`, `override`, `reactive`, `mekanic`, `sensor` 等が使用）。

### 3.5 エンチャント適用ブリッジ (`ModifierEnchantmentSupplier`)
`TicEXEvent.supplierBouncer`（`LivingEquipmentChangeEvent`）またはエンチャント転写モディファイア適用時に非表示・除去不可の `ticex:enchantment_supplier` を自動付与し、バニラエンチャント NBT を Tinkers の `MELEE_HIT`, `MELEE_DAMAGE`, `ENCHANTMENTS`, `TOOL_DAMAGE`, `PROTECTION` フックへ橋渡しする。

### 3.6 クライアント描画基盤 (`CustomTinkerRenders`)
- `TOOL_SHADERS` / `ARMOR_SHADERS` / `GENERIC_SHADERS`（`TinkerShaderMap`）: 素材・モディファイア単位でのカスタムシェーダー描画（Avaritia Cosmic / DE Trace）。
- `EXTRA_ARMOR_MODELS`（`TinkerModelMap`）: 防具の追加 3D モデル描画（MekaSuit モジュール、Infinity 翼）。
- `CUSTOM_MODELS`: `reforged_slashblade`, `blitz_gun` 向けのカスタムモデル差し替え。
- `mat_override_obj`（`MaterialOverrideModel`）および `ticex:base_texture`（`TicEXSpriteSources`）。

---

## 4. 全登録要素カタログ（アイテム・ブロック・流体・エンティティ・その他）

### 4.1 アイテム一覧（純粋 64 / `ITEMS`登録 72 / Forge 総計 80）

| カテゴリ | 数 | 登録 ID 一覧（登録モジュール） |
| --- | :-: | --- |
| **インゴット・塊** | 6 | `etheric_ingot`, `etheric_nugget`, `od_ingot`, `od_nugget`, `astral_ingot`, `astral_nugget` (`default_material`) |
| **クリスタル** | 4 | `draconium_crystal`, `wyvern_crystal`, `draconic_crystal`, `chaotic_crystal` (`draconicevolution_compat`) |
| **コア類** (`ItemReconstCore` / `ItemFlickeringCore`) | 17 | `reconstruction_core`, `flickering_reconstruction_core` (`default`), `celestial_core` (`avaritia`), `radiation_shielding_core` (`mekanism`), `draconium_evolved_core`, `wyvern_evolved_core`, `draconic_evolved_core`, `chaotic_evolved_core`, `inject_core` (`draconicevolution`), `konpaku_core` (`slashblade`), `overload_core`, `override_core` (`apotheosis`), `cardboard_core` (`create`), `psionizing_radiation_core` (`psi`), `nectar_core` (`botania`), `reactive_core`, `alterative_core` (`ars`) |
| **その他アイテム** | 2 | `exhausted_glove` (`curios`), `mekanic_arrow` (`mekanism` + `mekaweapons`) |
| **ツールパーツ** | 2 | `slashblade_blade`, `slashblade_saya` (`slashblade`) |
| **キャスト（金/砂/赤砂）** | 6 | `slashblade_blade_{cast,sand_cast,red_sand_cast}`, `slashblade_saya_{cast,sand_cast,red_sand_cast}` (`slashblade`) |
| **セラムカタリスト** | 14 | `catalyst_mekasuit_{helmet,chestplate,leggings,boots}`, `catalyst_meka_tool` (`mekanism`), `catalyst_meka_tana`, `catalyst_meka_bow` (`mekanism`+`mekaweapons`), `catalyst_gem_{helmet,chestplate,leggings,boots}` (`projecte`), `catalyst_slashblade` (`slashblade`), `catalyst_kinetic_gun` (`tacz`), `catalyst_irons_spellbook` (`irons`) |
| **ツール & アーマー** | 13 | ツール5: `reforged_slashblade`, `blitz_gun`, `revival_spellbook_irons`, `meka_tool` (表示名 `MekaEdge`), `resonance_gauntlet`<br>アーマー8: `mekaplate_{helmet,chestplate,leggings,boots}`, `singular_gem_{helmet,chestplate,leggings,boots}` |
| **BlockItem** | 8 | `etheric_block`, `od_block`, `astral_block` (`default_material`), `seared_rf_furnace`, `scorched_rf_furnace`, `creative_seared_rf_furnace`, `creative_scorched_rf_furnace`, `fluid_transmuter` (`default_utility`) |
| **流体バケツ** | 8 | `molten_reconstruction_core_bucket` (`default`), `molten_{etheric,od,astral}_bucket` (`default_material`), `molten_{infinity,neutron,crystal_matrix,blazing}_bucket` (`avaritia`) |

### 4.2 ブロック & ブロックエンティティ一覧
- **通常ブロック（8）**:
  - 素材ブロック（3, `default_material`）: `ticex:etheric_block`, `ticex:od_block`, `ticex:astral_block`（いずれもビーコン土台対応・`noOcclusion`）
  - 機能ブロック（5, `default_utility`）: `ticex:seared_rf_furnace`, `ticex:scorched_rf_furnace`, `ticex:creative_seared_rf_furnace`, `ticex:creative_scorched_rf_furnace`, `ticex:fluid_transmuter`
- **流体ブロック（7）**: `molten_etheric`, `molten_od`, `molten_astral`, `molten_infinity`（燃焼）, `molten_neutron`, `molten_crystal_matrix`, `molten_blazing`（燃焼）
- **ブロックエンティティ（2, `default_utility`）**: `ticex:rf_furnace_entity` (`RFFurnaceBlockEntity`), `ticex:fluid_transmuter` (`FluidTransmuterBlockEntity`)
  - ※`TicEXMekanismModule` の `BLOCKS` / `TILE_ENTITY_TYPES` は初期化・バス登録されるが登録エントリは 0 件。

### 4.3 流体一覧（全28種）
- **`UnplaceableFluid`（21）**:
  - `ticex:molten_reconstruction_core`（再構築のせせらぎ、1000℃、密度 -1600、バケツあり、`default`）
  - `ticex:rf_furnace_fuel_0` 〜 `ticex:rf_furnace_fuel_19`（20 段階 RF 炉燃料、バケツなし、`default_utility`）
- **`FlowingFluid`（7、すべてバケツ＆流体ブロックあり）**:
  - `default_material`（3）: `ticex:molten_etheric`（1000℃）, `ticex:molten_od`（1000℃）, `ticex:molten_astral`（1000℃、2500℃燃料対応）
  - `avaritia_compat`（4）: `ticex:molten_infinity`（6360℃・光源15・燃焼20f）, `ticex:molten_neutron`（1000℃）, `ticex:molten_crystal_matrix`（1000℃）, `ticex:molten_blazing`（4800℃・光源15・燃焼10f、3500℃燃料対応）

### 4.4 エンティティ一覧（全4種）
1. `ticex:reforged_slashblade`（`SBToolItemEntity`, `slashblade_compat`）: 再鍛抜刀剣のドロップエンティティ
2. `ticex:endestshot`（`EndestShotProjectile`, `avaritia_compat`, `@Deprecated`）: 着弾時ブラックホール生成用投射物（現行 `ModifierEndestShot` は `ProjectileHitModifierHook` で直接召喚）
3. `ticex:resonance_tool`（`ResonanceToolProjectile`, `curios_compat`）: ガントレットから発射されるホーミング浮遊ツール投射物
4. `ticex:mekanic`（`MekanicProjectile`, `mekanism_compat` + `mekaweapons`）: Meka-Bow 連携用エネルギー矢投射物（※`build()` 引数は `"ticex:mekanic_arrow"`）

### 4.5 その他システム登録要素
- **エンティティ属性 (`TicEXAttributes`, 2)**: 全 `LivingEntity` に付与。
  - `ticex:healing_received`（既定 1.0, 0.0〜1.0, 非同期）: `LivingHealEvent` で回復量に乗算（`0.0001` 未満でキャンセル）
  - `ticex:damage_taken`（既定 1.0, `Float.MIN_NORMAL`〜1.0, 同期あり）: `LivingHurtEvent` で被ダメージに乗算（`0.01` 未満でキャンセル）
- **独自採掘ティア (`InfinityTier`, 1)**: `ticex:infinity`（耐久・採掘速度・攻撃・レベル・エンチャント適性すべて `MAX_VALUE`）
- **独自モディファイアフック (`TicEXModifierHooks`, 5)**:
  - `ticex:embossment` (`EmbossmentModifierHook`)
  - `ticex:provide_property` (`ProvidePropertyModifierHook` — CC:Tweaked 連携用)
  - `ticex:energy` (`EnergyModifierHook`)
  - `ticex:modify_damage_source` (`DamageSourceModifierHook` — `ToolAttackContextMixin` から呼出)
  - `ticex:critical` (`CriticalModifierHook` — `ToolAttackUtilMixin` / `ModifierDeflection` から呼出)
- **独自レシピシリアライザ (`TicEXRecipeSerializers`, 5)**:
  - `ticex:embossment_modifier`, `ticex:single_embossment_modifier`, `ticex:embossment_casting`, `ticex:embossment_building`, `ticex:validatable_incremental_modifier`
- **メニュー (`TicEXMenuTypes`, 2)**: `ticex:unsynced_tool_container`, `ticex:fluid_transmuter`
- **ダメージタイプ (`DamageTypeProvider`, 4)**: `ticex:tool_draconium`, `ticex:tool_wyvern`, `ticex:tool_draconic`, `ticex:tool_chaotic`
- **ネットワークパケット (`ticex:main`, 4)**: `0: SB_STATE_SYNC` (`StateSyncPacket`), `1: MEK_CONFIG_SYNC` (`ConfigSyncToClientPacket`), `2: SHOOT_GAUNTLET` (`TicEXShootGauntletPacket`), `3: SHOT_GAUNTLET` (`TicEXSyncEntityMovements`)
- **クリエイティブタブ (1)**: `ticex:ticex`（表示名 `TiCEX`、アイコン `reconstruction_core`）
- **進捗 (1)**: `ticex:get_reconstruction_core`（「リバース・モード・オン！」）
- **キーバインド (1)**: `key.ticex.shoot_gauntlet`（既定: マウス中ボタン）

---

## 5. コンフィグ全設定項目（全20項目）

`TicEXConfig.java` は以下 3 ファイルを登録します（加えて `ticex-common.toml` に各モジュールの有効/無効トグルが自動生成されます）。

### 5.1 `ticex-common.toml`（10項目）

| セクション | キー名 | 型 | デフォルト値 | 仕様 |
| :--- | :--- | :--- | :--- | :--- |
| `general` | `rateCapacity` | Integer | `100000` | RF 炉の最大入力レート (RF/t) |
| `general` | `fluid_transmuter_patterns` | List\<String\> | `["forge:"]` | 液体変換器で変換対象とする流体タグプレフィックス |
| `general` | `fluid_transmuter_exclude_patterns` | List\<String\> | `["forge:water", "forge:lava"]` | 液体変換器で除外する流体タグプレフィックス |
| `avaritia` | `condensingDropProbability` | Float | `0.003f` | `condensing` 被弾時のニュートロン塊ドロップ確率 |
| `mekanism` | `mekaplateUseShield` | Boolean | `true` | MekaPlate 防具の電力シールド有効化 |
| `apotheosis` | `overrideLevelLimit` | Integer | `255` | `override` のエンチャント最大レベル上限 |
| `ars nouveau` | `reactiveCooldown` | Integer | `10` | `reactive` のスペル発動内部クールダウン (tick) |
| `curios` | `gantletRemainTicks` | Integer | `40` | ガントレット投射物の残存 tick（`-1` で無制限）※原文スペル `gantlet` |
| `curios` | `gloveDropBlacklist` | List\<String\> | `["minecraft:armor_stand", "dummmmmmy:target_dummy"]` | `exhausted_glove` をドロップしないエンティティ一覧 |
| `curios` | `gloveDropBlacklistAsWhitelist` | Boolean | `false` | 上記リストをホワイトリストとして扱うか |

### 5.2 `ticex-more-config.toml`（7項目）
`useMoreConfig = true` の場合のみデータパック値を Mixin で上書きします。

| セクション | キー名 | 型 | デフォルト値 | 適用先 / 仕様 |
| :--- | :--- | :--- | :--- | :--- |
| `general` | `useMoreConfig` | Boolean | `false` | More-Config マスタースイッチ |
| `RF Furnace Fuel Temperature Settings` | `RF Furnace Temps` | List\<String\> | `["19\|2147483647"]` | `MeltingFuelMixin`: `"index\|温度"`（index 0〜19） |
| `RF Furnace Fuel Speed Rate Settings` | `Speed Rate of RF Furnace Fuel` | List\<String\> | `["19\|655350"]` | `MeltingFuelMixin`: `"index\|レート"`（実倍率は `値/10`） |
| `Tool/Armor Slots Override Settings` | `Slots Override Settings` | List\<String\> | `["tconstruct:sword\|upgrades\|5"]` | `ToolDefinitionLoaderMixin`: `"ツールID\|スロット名\|個数"` |
| `Modifier Maximum Level Settings` | `Maximum Level of Modifiers` | List\<String\> | `["tconstruct:tools/modifiers/upgrade/reinforced\|7"]` | `AbstractModifierRecipeMixin`: `"レシピID\|最大レベル"` |
| `Catalyst Settings` | `shouldConsumeSlashblade` | Boolean | `false` | `AbstractCastingRecipeMixin`: `false` で抜刀剣カタリスト鋳造時に元抜刀剣を非消費 |
| `Misc` | `easierDragonForce` | Boolean | `false` | `ModifierDragonForce`: `true` で最大 Lv4（Chaotic）を解放（既定は Lv3 まで） |

### 5.3 `ticex-client.toml`（3項目）

| セクション | キー名 | 型 | デフォルト値 | 仕様 |
| :--- | :--- | :--- | :--- | :--- |
| `client` | `useShader` | Boolean | `true` | Infinity / Draconic 等のカスタムシェーダー描画 |
| `client` | `useArmorModel` | Boolean | `true` | MekaPlate / Transcendental 等の追加 3D 防具モデル描画 |
| `client` | `showToolIcon` | Boolean | `true` | 再構築ツール（`reforged_slashblade`, `blitz_gun`）へのアイコン装飾表示 |

---

## 6. 独自ツール・アーマー全種（7定義・13アイテム）とレシピ系統

### 6.1 独自ツール・アーマー一覧 (`ToolDefinitionProvider`)

| アイテム ID（定義 ID） | 英語名 / 日本語名 | モジュール | 構成パーツ | 初期スロット | 固有トレイト・特徴 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `ticex:mekaplate_{helmet,chestplate,leggings,boots}` (`ticex:mekaplate`) | MekaPlate Armor / Mekaプレート | Mekanism | Plating + Maille + `catalyst_mekasuit_*` | Up 2 / Def 3 | 固有 `mekanic`。胸のみ攻撃×0.4。エネルギーバー・ピグリン中立等 |
| `ticex:singular_gem_{helmet,chestplate,leggings,boots}` (`ticex:singular_gem`) | Singular Gem Armor / シンギュラー ジェム | ProjectE | Plating + Maille + `catalyst_gem_*` | Up 2 / Def 3 | 頭:`abyssal` / 胸:`infernal`(攻撃×0.4) / 脚:`gravity` / 靴:`hurricane`。耐火 |
| `ticex:meka_tool` (`ticex:meka_edge`) | MekaEdge / Mekaエッジ | Mekanism | Broad Blade + Tough Handle + `catalyst_meka_tool` | 小型標準 | 固有 `mekanic`。全ブロック適正・斧タグ有効 |
| `ticex:reforged_slashblade` (`ticex:reforged_slashblade`) | Reforged SlashBlade / 再鍛抜刀剣 | SlashBlade | `slashblade_blade`(0.75) + `slashblade_saya`(0.5) + Tough Handle(0.5) | 小型標準 | 攻速×2.6, 採掘×0.5, 耐久×1.1, `SWORD_DIG` |
| `ticex:blitz_gun` (`ticex:blitz_gun`) | Blitz Gun / ブリッツガン | TaCZ | Large Plate + Tough Handle(0.5) + `catalyst_kinetic_gun` | 小型標準 | 耐久×1.1。銃撃・近接に Tinkers モディファイアを統合 |
| `ticex:revival_spellbook_irons` (`ticex:revival_spellbook`) | Iron's Revival Spellbook / リバイバル スペルブック(Iron's) | Iron's Spells | Large Plate + Tool Binding(0.5) + `catalyst_irons_spellbook` | 小型標準 | 耐久×1.1。固有 `overcasting`。最大スペルスロット 12 固定 |
| `ticex:resonance_gauntlet` (`ticex:resonance_gauntlet`) | Resonance Gauntlet / レゾナンス・ガントレット | Curios | 単一素材（`ticex:seram` 統計） | 小型標準 | 固有 `incomparable` Lv6。`exhausted_glove` 鋳型 + 金属 8 インゴット分で鋳造 |

- **ステーションレイアウト (`TicEXStationSlotLayoutProvider`)**: `reforged_slashblade`, `meka_tool`, `blitz_gun`, `revival_spellbook_irons` の 4 種を生成（`seram_gear` はコメントアウト中）。

### 6.2 各 Mod クラフト機構によるコア生成系統
`ticex:reconstruction_core`（コバルトインゴット×1 + アメジスト×4 + シュルカーの殻×2 + ブレイズパウダー×2）を起点に、各 Mod 独自のクラフト機構でコアを作成します。
- **Avaritia**: Extreme Crafting（`celestial_core`）
- **Draconic Evolution**: Fusion Crafting（`*_evolved_core` 4 段階 16M〜1024M OP、`inject_core` 256M OP）
- **Mekanism**: Pressurized Reaction Chamber（ポロニウム + 水 + 再構築コア → `radiation_shielding_core`）
- **Apotheosis**: Enchanting Table（厳密な Eterna/Quanta/Arcana 条件で `overload_core` → `override_core`）
- **Create**: 5×5 Mechanical Crafter（段ボール×24 + 再構築コア → `cardboard_core`）
- **Psi**: Trick: Greater Infusion（Psimetal CAD で `psionizing_radiation_core`）
- **Botania**: Mana Infusion（焼成レンガ触媒 + 2000 マナ → `nectar_core`）
- **Ars Nouveau**: Enchanting Apparatus（`alterative_core` 手書きレシピ）および `ReactiveEnchantmentRecipe`（`reactive_core`）
- **SlashBlade**: 作業台（ProudSoul Tiny×4 + 再構築コア → `konpaku_core`）
- **モディファイア除去禁止**: `tconstruct` のスポンジ/ヴェノム除去レシピを上書きし、`ticex:removal_blacklist`（11 種）の除去を禁止。

---

## 7. 全マテリアル詳細（全12種）

※`MaterialTagProvider` により `infinity`, `etheric`, `od`, `astral` は `tconstruct:exclude_from_loot` 対象。`etheric`, `infinity`, `draconium`, `wyvern`, `draconic`, `chaotic` の 6 種は Armor Trim 対応。

### 7.1 概要・製錬・トレイト一覧

| ID (`ticex:*`) | 英語名 / 日本語名 | Tier | 作成 | モジュール | Trim | トレイト（デフォルト / 部位別） | 入手・製錬・合金概要 |
| :--- | :--- | :-: | :-: | :--- | :-: | :--- | :--- |
| `etheric` | Etheric / エーテル | 5 | 鋳造 | `default_material` | ○ | `sassy`, `deflection` | 合金 2500℃（スライムスチール90 + ヘパティゾン90 + 金90 + 再構築250 → 270mB） |
| `od` | Od / オド | 5 | 鋳造 | `default_material` | — | `afloat`, `dungeon_master`, `unravel` | 合金 2500℃（ブレイズブラッド250 + スライムスチール90 + アメジスト100 + 再構築250 → 270mB） |
| `astral` | Astral / アストラル | 4 | 鋳造 | `default_material` | — | 既定:`telescope` / 近接・遠距離:`telescope`, `planetarium` | 合金 1500℃（マグマ250 + 鉄90 + コバルト90 + 再構築250 → 270mB）。2500℃燃料可 |
| `reconstruction` | Reconstruction / Reconstruction | 3 | 鋳造 | `default_material` | — | 既定・防具: `rebirth` | 溶融 1000℃（`molten_reconstruction_core` 2000mB）。カタリスト統計全種対応 |
| `infinity` | Infinity / インフィニティ | 6 | 鋳造 | `avaritia_compat` | ○ | 既定:`omnipotence`, `cosmic_luck`, `cosmic_unbreakable`, `bedrock_breaker` / 防具:`transcendental`, `cosmic_unbreakable` | 溶融 3180℃（`molten_infinity`）。独自採掘 Tier `ticex:infinity` |
| `neutron` | Neutronium / ニュートロニウム | 5 | 鋳造 | `avaritia_compat` | — | 防具: `condensing`, `dense` | 溶融 2100℃（`molten_neutron`）。防具・盾専用 |
| `crystal_matrix` | Crystal Matrix / クリスタルマトリックス | 5 | 鋳造 | `avaritia_compat` | — | `aftershock`, `tconstruct:insatiable`, `bedrock_breaker` | 溶融 1880℃（`molten_crystal_matrix`） |
| `blazing` | Blazing / ブレイズラヴァ | 4 | 鋳造 | `avaritia_compat` | — | `skullfire`, `blazing_flame`, `blazing_fortune` | 溶融 1500℃（`molten_blazing`）。3500℃燃料可 |
| `draconium` | Draconium / ドラコニウム | 3 | 可 | `draconicevolution_compat` | ○ | 既定:`lacerating` / 近接採掘:`soul_rending` I, `dragon_force` I, `lacerating` I | `draconium_crystal`（Draconium Core + 再構築 500mB 鋳造） |
| `wyvern` | Wyvern / ワイバーン | 3 | 可 | `draconicevolution_compat` | ○ | 既定:`lacerating` / 近接採掘:`soul_rending` I, `dragon_force` II, `lacerating` I | `wyvern_crystal`（Wyvern Core + 再構築 500mB 鋳造） |
| `draconic` | Draconic / ドラコニック | 4 | 可 | `draconicevolution_compat` | ○ | 既定:`lacerating` / 近接採掘:`soul_rending` II, `dragon_force` III, `lacerating` II | `draconic_crystal`（Awakened Core + 再構築 500mB 鋳造） |
| `chaotic` | Chaotic / カオティック | 4 | 可 | `draconicevolution_compat` | ○ | 既定:`lacerating` / 近接採掘:`soul_rending` III, `dragon_force` IV, `lacerating` III | `chaotic_crystal`（Chaotic Core + 再構築 500mB 鋳造） |

### 7.2 パーツ別ステータス詳細 (`MaterialStatsProvider`)

- **近接・採掘（Head / Handle / Binding）**:
  - `infinity`: Head (9999 / 999.0 / Infinity / 999.1), Handle (×9.99 / ×9.99 / ×9.99 / ×9.99), Binding ○
  - `crystal_matrix`: Head (3200 / 13.0 / Netherite / 4.5), Handle (×1.5 / ×1.5 / ×1.25 / ×1.5), Binding ○
  - `blazing`: Head (2800 / 10.4 / Diamond / 3.6), Handle (×1.5 / ×1.5 / ×1.25 / ×1.5), Binding ○
  - `draconium`: Head (512 / 7.0 / Netherite / 4.0), Handle (×1.1 / ×1.1 / ×1.1 / ×1.1), Binding ○
  - `wyvern`: Head (1024 / 10.0 / Netherite / 4.5), Handle (×1.5 / ×1.5 / ×1.25 / ×1.5), Binding ○
  - `draconic`: Head (1536 / 10.0 / Netherite / 5.0), Handle (×1.75 / ×1.75 / ×1.5 / ×1.75), Binding ○
  - `chaotic`: Head (2048 / 10.0 / Netherite / 5.5), Handle (×2.2 / ×2.2 / ×2.0 / ×2.2), Binding ○
  - `etheric`: Head (2434 / 7.5 / Netherite / 7.5), Handle (×1.25 / ×1.3 / ×0.15 / ×1.0), Binding ○
  - `od`: Head (1992 / 5.5 / Netherite / 2.5), Handle (×1.0 / ×1.6 / ×1.0 / ×1.0), Binding ○
  - `astral`: Head (990 / 7.0 / Diamond / 3.0), Handle (×1.0 / ×1.2 / ×0.1 / ×1.0), Binding ○
- **遠距離（Limb: 耐久/引速/弾速/精度, Grip: 耐久倍率/精度/近接）**:
  - `infinity`: Limb (9999 / +99.9 / +99.9 / +1.0), Grip (×9.99 / +1.0 / 4995.5)
  - `crystal_matrix`: Limb (3200 / -0.4 / +0.45 / -0.1), Grip (×1.25 / +1.0 / 5.5)
  - `etheric`: Limb (2434 / +0.25 / -0.05 / -0.1), Grip (×0.15 / +1.0 / 12.5)
  - `od`: Limb (1992 / +0.4 / -0.1 / -0.15), Grip (×1.0 / +1.0 / 8.5)
  - `astral`: Limb (990 / +0.2 / +0.1 / +0.15), Grip (×0.1 / +1.0 / 8.5)
- **防具・盾（Plating: 耐久係数 / 防御[靴,脚,胴,頭] / 強度 / KB耐性, Maille）**:
  - `infinity`: Plating (9999.0 / [8.14, 17.44, 30.0, 9.3] / 15.0 / 0.25), Maille ○
  - `neutron`: Plating (1111.0 / [3.36, 7.2, 9.0, 3.84] / 15.0 / 100.0), Maille ○
  - `astral`: Plating なし, Maille ○

---

## 8. 全モディファイア詳細（全57種）

全 57 種（Static 37 + Dynamic 20）。うち除去不可ブラックリスト（`ticex:removal_blacklist`）対象は **11 種**（`rebirth`, `embossment`, `mekanic`, `konpaku`, `koshirae`, `hidden_proud`, `overload`, `override`, `reactive`, `apoth_supplier`, `enchantment_supplier`）。

### 8.1 TiCEX 標準・オリジナル素材系（10種: `default` 2 + `default_material` 8）

| ID (`ticex:*`) | 英語名 / 日本語名 | 種別 | 最大Lv | スロット / 取得 | 効果概要 |
| :--- | :--- | :-: | :-: | :--- | :--- |
| `rebirth` | Rebirth / 再誕 | Dynamic | 1 | トレイト/自動 | 再構築装備マーカー（除去不可） |
| `enchantment_supplier` | *(非表示内部)* | Static | 1 | 自動付与 | バニラエンチャントを Tinkers フックへ橋渡し（除去不可） |
| `embossment` | Embossment / エンボス | Static | 1 | スロットレス | 4種ジオード+パーツ1で任意パーツの特性を1種移植（除去不可） |
| `deflection` | Deflection / 偏向 | Static | 1 | `etheric` トレイト | 優先度1000。ダメージ処理をバイパスし `setHealth` 直接減算（無敵貫通・PvP無効時除外）。CCプロパティあり |
| `sassy` | Sassy / キレッキレ | Static | 1 | `etheric` トレイト | 優先度1001。常にクリティカル化（倍率下限 1.5x） |
| `afloat` | Afloat / Afloat | Static | 1 | `od` トレイト | 騎乗中、近接・矢ダメージ +5 |
| `dungeon_master` | Dungeon Master / Dungeon Master | Static | 1 | `od` トレイト | 空が見えない場所で近接・矢ダメージ +5 |
| `unravel` | Unravel / Unravel | Static | 1 | `od` トレイト | クリティカル時、相手の防具各部位を 30% で剥ぎ取りドロップ |
| `telescope` | Telescope / 望遠鏡 | Static | 複数 | `astral` トレイト | 晴天の夜間かつ空が見えるとき、攻・防・採掘・投射物ダメージを `×(1 + 0.1*Lv)` |
| `planetarium` | Planetarium / プラネタリウム | Static | 複数 | `astral` トレイト | 月齢に応じ `0..|4 - moonPhase|` の乱数 `< Lv` でクリティカル化（下限 1.5x）。**新月 (`moonPhase=4`) に近いほど高確率（新月時は確定）** |

### 8.2 Avaritia 連携（14種: Static 6 + Dynamic 8）

| ID (`ticex:*`) | 英語名 / 日本語名 | 種別 | 最大Lv | スロット / 取得 | 効果概要 |
| :--- | :--- | :-: | :-: | :--- | :--- |
| `omnipotence` | Omnipotence / 全能 | Static | 1 | `infinity` トレイト | 優先度999。採掘速度 `MAX_VALUE`、無敵解除+`INFINITY`即死（Infinity防具相手は威力25爆発）、使用中無敵。CC連携あり |
| `cosmic_unbreakable` | Unbreakable / 不可壊 | Dynamic | 1 | `infinity` トレイト | 優先度125。耐久消費 100% 軽減、耐久バー赤色 |
| `cosmic_luck` | Luck X / 幸運 X | Dynamic | 1 | `infinity` トレイト | Looting 10 + Fortune 10 + Lure +10 |
| `bedrock_breaker` | Bedrock Breaker / 岩盤破壊 | Static | 1 | `infinity`, `crystal_matrix` | 岩盤・エンドポータル系を左クリックで偽ブロック置換し速度 100f 以上で破壊可 |
| `transcendental` | Transcendental / 超越 | Dynamic | 1 | `infinity` 防具 | `damage_taken` -0.25/Lv + 死亡キャンセル全回復 + 飛行時翼モデル |
| `celestial` | Celestial / 天翔 | Static | 1 | 防御×2 (`celestial_core`) | ブーツ装備でクリエイティブ飛行（サルベージ可） |
| `eternity` | Eternity / エタニティ | Dynamic | 3 | スロットレス | レベルごとに Up/Ab/Def スロット各 +1 |
| `condensing` | Condensing / 超高密度 | Static | 複数 | `neutron` 防具 | 被弾時に確率（既定 0.3%）で `neutron_pile` ドロップ |
| `dense` | Dense / 重装 | Dynamic | 1 | `neutron` 防具 | ノックバック耐性 +0.25/Lv |
| `aftershock` | Aftershock / アフターショック | Static | 複数 | `crystal_matrix` | フルチャージ近接時に `攻撃力 × Lv × 0.1` の追加魔法ダメージ |
| `endestshot` | EndestShot / エンデストショット | Static | 1 | アビリティ×2 (`endest_pearl`) | 矢着弾地点に `GapingVoidEntity`（ブラックホール）召喚（サルベージ可） |
| `skullfire` | Skullfire / スカルファイア | Dynamic | 1 | `blazing` | スケルトン系討伐時にウィザースケルトンの頭を確定ドロップ |
| `blazing_flame` | Blazing Flame / 煉獄の炎 | Dynamic | 1 | `blazing` | 近接武器に Fire Aspect X 常時付与 |
| `blazing_fortune` | Blazing Fortune / 富者の炎 | Dynamic | 1 | `blazing` | 実装は `FieryAttackModule(flat 800)` による長時間炎上（※lang説明文と実装に差異あり） |

### 8.3 Draconic Evolution / Mekanism / ProjectE / SlashBlade / Apotheosis（17種）

| モジュール | ID (`ticex:*`) | 英語名 / 日本語名 | 種別 | 最大Lv | スロット / 取得 | 効果概要 |
| :--- | :--- | :--- | :-: | :-: | :--- | :--- |
| **DE** (4) | `evolved` | Evolved / エボルト | Static | 4 | アビリティ×1/段 (`*_evolved_core`) | DEモジュールホスト＆OP/FEストレージ付与、耐久0、AOE採掘/攻撃、DE属性ダメージ。Lv1にネザライト+補強V必須。CC連携あり |
| **DE** | `inject` | Inject / インジェクション | Dynamic | 1 | スロットレス (`inject_core`) | アビリティ +1、アップグレード +3 |
| **DE** | `soul_rending` | Soul Rending / 魂狩り | Static | 複数 | DE素材トレイト | DE確率式に従い `MOB_SOUL` ドロップ |
| **DE** | `dragon_force` | DragonForce / ドラゴンフォース | Static | 4 | DE素材トレイト | 攻撃を Tier 別の `ticex:tool_*` ダメージへ変換（既定は最大 Lv3、More-Config で Lv4 解放） |
| **Mekanism** (2) | `mekanic` | Mekanic / Mekanic | Static | 1 | スロットレス (`catalyst_meka*`) | `IMekaGear` 統合、耐久0、全Mekanismモジュール/HUD/Tweaker/MekaWeapons対応、`rebirth`自動付与（除去不可）。CC連携あり |
| **Mekanism** | `radiation_shielding` | Radiation Shielding / 放射線防護 | Dynamic | 1 | 防御×1 (`radiation_shielding_core`) | 防具に Hazmat 相当の放射線遮蔽 Capability 付与 |
| **ProjectE** (5) | `abyssal` | Abyssal / 深淵 | Static | 1 | 防御×1 / 頭固有 | `damage_taken` -0.2、自動回復、トグル暗視、水上歩行/水中呼吸、落雷 `doZap`。CC連携あり |
| **ProjectE** | `infernal` | Infernal / 煉獄 | Static | 1 | 防御×1 / 胸固有 | `damage_taken` -0.2、自動満腹回復、溶岩歩行、ノヴァ爆発 `doExplode` |
| **ProjectE** | `gravity` | Gravity / 重力 | Static | 1 | 防御×1 / 脚固有 | `damage_taken` -0.2、スニーク反発、空中スニーク急降下＆衝突ダメージ（※クラス名 `ModifierGravitiy`） |
| **ProjectE** | `hurricane` | Hurricane / 台風 | Static | 1 | 防御×1 / 靴固有 | `damage_taken` -0.2、飛行、落下無効、トグルステップアシスト(+0.4)&速度2倍。CC連携あり |
| **ProjectE** | `cluster` | *(未ローカライズ)* | Static | 2想定 | *(レシピコメントアウト中)* | Lv1 Dark / Lv2 Red Matter 適正ブロックの採掘速度を `1,200,000` 化 |
| **SlashBlade** (3) | `konpaku` | Konpaku / 魂魄 | Static | 1 | アップグレード×1 (`konpaku_core`+本) | 抜刀剣許可エンチャントを本から転写＋`enchantment_supplier` 付与（除去不可） |
| **SlashBlade** | `koshirae` | Koshirae / 拵 | Static | 1 | スロットレス (`catalyst_slashblade`) | 妖刀化再鍛抜刀剣へ元抜刀剣の `bladeState`/モデルを転写（除去不可） |
| **SlashBlade** | `hidden_proud` | Hidden Proud / 秘伝 | Static | 1 | スロットレス (`#slashblade:proudsouls`) | ProudSoul/Refine増加、SA/SE付与、確率エンチャント転写（25/50/75/100%、除去不可） |
| **Apotheosis** (3) | `apoth_supplier` | *(非表示内部)* | Static | 1 | 自動付与 | Affix/Gem 効果を Tinkers フックへ中継（除去不可） |
| **Apotheosis** | `overload` | Overload / オーバーロード | Static | 1 | スロットレス (`overload_core`+本) | 任意エンチャントを直接付与・合成＋`enchantment_supplier` 付与（除去不可） |
| **Apotheosis** | `override` | Override / オーバーライド | Static | 1 | スロットレス (`override_core`+本) | 通常最大Lv以上のエンチャントを上限突破（最大 `overrideLevelLimit`、除去不可） |

### 8.4 Botania / Psi / Ars Nouveau / Curios / Create / Iron's / CC:Tweaked（16種）

| モジュール | ID (`ticex:*`) | 英語名 / 日本語名 | 種別 | 最大Lv | スロット / 取得 | 効果概要 |
| :--- | :--- | :--- | :-: | :-: | :--- | :--- |
| **Botania** (7) | `ahrim` | Ahrim's Will / アリムの意思 | Dynamic | 1 | 防御×1（頭・サルベージ可） | クリティカル時、対象に弱体化 II (20t) |
| **Botania** | `dharok` | Dharok's Will / ダロクの意思 | Dynamic | 1 | 防御×1（頭・サルベージ可） | クリティカル時、減少 HP 割合に応じ倍率最大 ×1.5 |
| **Botania** | `guthan` | Guthan's Will / グーサンの意思 | Dynamic | 1 | 防御×1（頭・サルベージ可） | クリティカル時、与ダメージの 25% 回復 |
| **Botania** | `torag` | Torag's Will / トラグの意思 | Dynamic | 1 | 防御×1（頭・サルベージ可） | クリティカル時、対象に移動速度低下 II (60t) |
| **Botania** | `verac` | Verac's Will / ベラックの意思 | Dynamic | 1 | 防御×1（頭・サルベージ可） | クリティカル時、防具貫通ダメージ変換（耐久1消費） |
| **Botania** | `karil` | Karil's Will / カリルの意思 | Dynamic | 1 | 防御×1（頭・サルベージ可） | クリティカル時、対象にウィザー II (60t) |
| **Botania** | `nectar` | Nectar / ネクタル | Dynamic | 4 | スロットレス (`nectar_core`) | 防具に防御スロット +1/Lv（最大 +4） |
| **Psi** (3) | `psionizing_radiation` | Psionizing Radiation / サイオン特性 | Static | 1 | アビリティ×1 (`psionizing_radiation_core`) | Psi 4種 Capability 付与（初期1ソケット）、攻撃・採掘・防具イベントで自動詠唱。CC連携あり |
| **Psi** | `socket` | Socket / ソケット | Static | 5 | アップグレード×1/Lv (`cad_socket_basic`) | ソケット数を `1 + Lv`（最大6）へ拡張（`psionizing_radiation` 必須） |
| **Psi** | `sensor` | Sensor / センサー | Static | 1 | スロットレス（頭+`ExosuitSensor`） | ヘルメットの Psi 自動詠唱トリガーイベントを記録 |
| **Ars** (2) | `reactive` | Reactive / リアクティブ | Static | 複数 | スロットレス (`reactive_core`) | Reactive エンチャントとスペルを転写、クールダウン付き自動発動（除去不可）。CC連携あり |
| **Ars** | `alterative` | Alterative / 代替 | Static | 3 | スロットレス/防具 (`alterative_core`) | Ars パーク/スレッドスロットを防具に統合（最大マナ `+30*(Tier+1)`、再生 `+(Tier+1)`、マナ修繕） |
| **Curios** (1) | `incomparable` | Incomparable / 桁違い | Static | 6 | ガントレット固有 | ツール内に Lv 個の `IModifiable` 格納インベントリ付与（Shift+右クリック開閉）。CC連携あり |
| **Create** (1) | `cardboard` | Cardboard / ダンボール | Dynamic | 1 | アップグレード×1 (`cardboard_core`) | 全 4 部位装着＋しゃがみ（非飛行）で Create v6 段ボールステルス発動 |
| **Iron's** (1) | `overcasting` | Over-Casting / オーバー詠唱 | Static | 1 | アップグレード×1 / 魔導書固有 | 魔法ダメージを `√(元ダメ² + 攻撃力²)` へ拡張し全近接モディファイアフックを適用。CC連携あり |
| **CC:Tweaked** (1) | `modem` | Modem / モデム | Dynamic | 1 | アップグレード×1（胸・アビリティ+1付） | 行動イベントを Pocket Computer へ送信＆`PROPERTY_PROVIDER` 経由で Lua API 公開 |

---

## 9. 全外部Mod連携詳細（15モジュール＋ソフト連携）

1. **Apotheosis (`apotheosis_compat`)**: `overload_core` / `override_core`、`apoth_supplier` / `overload` / `override`、`FixedModuleCondition`（サブモジュール条件）、`AffixHelperMixin`（自動付与）、`ToolTipUtilMixin`（実効Lv表示）、`TicEXApotheosisUtils`（`attributeslib` 飛行連携）。
2. **Ars Nouveau (`ars_compat`)**: `reactive_core` / `alterative_core`、`reactive` / `alterative`、クールダウン管理イベント (`TicEXArsEvent`)、5 種 Mixin（`ReactiveEnchantmentRecipeMixin`, `SpellWriteRecipeMixin`, `SpellContextMixin`, `PerkUtilMixin`, `ArmorPerkHolderMixin`）によりエンチャント装置・スペル書き込み・防具スレッド装着を完全統合。
3. **Avaritia (`avaritia_compat`)**: 4 マテリアル・4 溶融流体・14 モディファイア・`celestial_core`・`endestshot` エンティティ。Cosmic シェーダー（`infinity` / `infinity_hell`）および飛行時翼モデル（`TranscendentalArmorModelProvider`）。`sakuratinker` ソフト連携対応。
4. **Botania (`botania_compat`)**: `nectar_core`、`nectar` + 古代の遺志 6 種（`ahrim`, `dharok`, `guthan`, `torag`, `verac`, `karil`）。`TicEXBotaniaEvent` でクリティカル判定と攻撃イベントを連動。
5. **CC:Tweaked (`computercraft_compat`, priority -5)**: `modem` モディファイア + `PocketComputerItemAccessor`。5 種のプレイヤーイベント（`player_attack/death/tick/hurt/jump`）を Pocket Computer へ送信し、`PROPERTY_PROVIDER` フック経由で 9 モディファイア（`deflection`, `omnipotence`, `evolved`, `mekanic`, `abyssal`, `hurricane`, `psionizing_radiation`, `reactive`, `incomparable`, `overcasting` 計 10 種の `*Property` クラス）の Lua API を公開。
6. **Create (`create_compat`)**: `cardboard_core` + `cardboard`。`TicEXCreateMixinPlugin` は Create **v6.0.0 超**でのみ `CardboardArmorHandlerMixin` を適用（v5 でも安全に起動）。
7. **Curios API (`curios_compat`)**: `exhausted_glove`（Mob 死亡時 `1/3001` ドロップ）→ `resonance_gauntlet`（`hands` スロット装備、`incomparable` Lv6）。`CuriosCapProvider` / `GauntletItemHandler`、`LayerResonanceTools`（周囲回転浮遊描画）、キーバインドによるホーミング投射物 `ResonanceToolProjectile` 発射＆格納ツール実攻撃。
8. **Draconic Evolution (`draconicevolution_compat`)**: 4 クリスタル・5 コア・4 マテリアル・4 モディファイア・4 ダメージタイプ。`DEItemCapabilityProvider`（`EvolvedModuleHost`, `EvolvedOPStorage`, `EvolvedEnergyStorage`）、`ModuleEntityMixin`（永続データ同期）、`TicEXDEShader`（Trace シェーダー＆`reinforced` 発光オーバーレイ）。
9. **Iron's Spells 'n Spellbooks (`irons_spellbooks_compat`)**: `catalyst_irons_spellbook`, `revival_spellbook_irons`（最大 12 スロット、`SpellBookAccessor`）, `overcasting`（魔法ダメージへの近接ステ＆モディファイア統合＋CC 連携）。
10. **JEI (`jei_compat`, priority -10)**: `TicEXBootstrap` 経由の遅延登録により重いクラス参照を回避しつつ、`FluidTransmuterCategory`（`ticex:fluid_transmutation`）と `GuiContainerTankHandler` を登録。
11. **Mekanism (`mekanism_compat`)**: `radiation_shielding_core`, `mekaplate` 4 部位, `meka_tool` (`MekaEdge`), カタリスト 5 種（+`mekaweapons` 導入時 2 種 + `mekanic_arrow` + `ticex:mekanic` エンティティ）。`mekanic` / `radiation_shielding`、`MekToolCapabilityProvider`、`RadiationShieldingCapabilityProvider`、10 種 Mixin（`IModifiable` のモジュールコンテナ化、Tweaker 画面、HUD、Elytra/Jetpack/Nutritional 連携）、OBJ モジュール描画（+`mekanismgenerators` ソーラーヘルメット）＆放電エフェクト。
12. **ProjectE (`projecte_compat`)**: `singular_gem` 4 部位・`catalyst_gem` 4 部位・5 モディファイア（`abyssal`, `infernal`, `gravity`, `hurricane`, `cluster`）。`KeyPressPKTMixin` でヘルメット暗視・ブーツステップアシストのトグルキー入力をフック。
13. **Psi (`psi_compat`)**: `psionizing_radiation_core` + 3 モディファイア（`psionizing_radiation`, `socket`, `sensor`）。`ToolCADData` による 4 種 Psi Capability 統合と `TicEXPsiEvent` による部位別自動詠唱（頭: センサー / 胸: 被弾 / 脚: Tick / 靴: ジャンプ）。
14. **SlashBlade: Resharped (`slashblade_compat`)**: `konpaku_core`, `reforged_slashblade`, 専用パーツ 2 種＋キャスト 6 種, `catalyst_slashblade`（`srelic` 追加レシピあり）, `SBToolItemEntity`, 3 モディファイア（`konpaku`, `koshirae`, `hidden_proud`）。`ToolBladeStateCapability`、`StateSyncPacket` 同期、9 種 Mixin（攻撃・幻影剣・バージョン別入力イベント・OBJ 描画ラップ）、パーツ別マテリアル＆シェーダー描画＋`KoshiraeIconDecorator`。
15. **TaCZ (`tacz_compat`)**: `catalyst_kinetic_gun`, `blitz_gun`。`TicEXTaczEvent` で銃撃前後・銃床近接攻撃に `√(元ダメ² + 攻撃力²)`・クリティカル・`MELEE_DAMAGE`・`MELEE_HIT`・`DamageSourceModifierHook` を統合、`BlitzGunIconDecorator` でアイコン装飾。

---

## 10. 全Mixin一覧（11設定ファイル・全56クラス）

| 設定ファイル（プラグイン） | 共通 | クライアント | 計 | クラス一覧（対象クラス） |
| :--- | :-: | :-: | :-: | :--- |
| `ticex.mixins.json`（なし） | 18 | 7 | **25** | **共通 (18)**: `CriticalAccessor` (`ToolAttackContext`), `MaterialCastingLookupMixin` (`MaterialCastingLookup`), `MeleeAttributeModuleMixin` (`MeleeAttributeModule`), `ObjModelAccessor`, `ObjModel$ModelGroupAccessor`, `ObjModel$ModelMeshAccessor`, `ObjModel$ModelObjectAccessor` (`ObjModel`系), `ProjectileAccessor` (`Projectile`), `RomanNumeralHelperMixin` (`RomanNumeralHelper`), `ToolAttackContextMixin` (`ToolAttackContext`), `ToolAttackUtilMixin` (`ToolAttackUtil`), `config.AbstractCastingRecipeAccessor`, `config.AbstractCastingRecipeMixin` (`AbstractCastingRecipe`), `config.AbstractModifierRecipeAccessor`, `config.AbstractModifierRecipeMixin` (`AbstractModifierRecipe`), `config.MeltingFuelAccessor`, `config.MeltingFuelMixin` (`MeltingFuel`), `config.ToolDefinitionLoaderMixin` (`ToolDefinitionLoader`)<br>**クライアント (7)**: `HumanoidArmorLayerMixin` (`HumanoidArmorLayer`), `ItemRendererMixin` (`ItemRenderer`), `MaterialArmorTextureSupplierMixin` (`MaterialArmorTextureSupplier`), `MultilayerArmorModelMixin` (`MultilayerArmorModel`), `NormalModifierModelMixin` (`NormalModifierModel`), `ToolModelMixin` (`ToolModel`), `TrimArmorTextureSupplierMixin` (`TrimArmorTextureSupplier`) |
| `ticex.apotheosis.mixins.json` (`TicEXApotheosisMixinPlugin`) | 2 | 0 | **2** | `AffixHelperMixin` (`AffixHelper`), `ToolTipUtilMixin` (`TooltipUtil`) |
| `ticex.arsnouveau.mixins.json` (`TicEXArsMixinPlugin`) | 5 | 0 | **5** | `ArmorPerkHolderMixin` (`ArmorPerkHolder`), `PerkUtilMixin` (`PerkUtil`), `ReactiveEnchantmentRecipeMixin` (`ReactiveEnchantmentRecipe`), `SpellContextMixin` (`SpellContext`), `SpellWriteRecipeMixin` (`SpellWriteRecipe`) |
| `ticex.computercraft.mixins.json` (`TicEXCCPlugin`) | 1 | 0 | **1** | `PocketComputerItemAccessor` (`PocketComputerItem`) |
| `ticex.create.mixins.json` (`TicEXCreateMixinPlugin`, v6超のみ) | 1 | 0 | **1** | `CardboardArmorHandlerMixin` (`CardboardArmorHandler`) |
| `ticex.curios.mixins.json` (`TicEXCuriosMixinPlugin`) | 0 | 0 | **0** | （登録なし） |
| `ticex.draconicevolution.mixins.json` (`TicEXDEMixinPlugin`) | 1 | 0 | **1** | `ModuleEntityMixin` (`ModuleEntity`) |
| `ticex.irons.mixins.json` (`TicEXIronsMixinPlugin`) | 1 | 0 | **1** | `SpellBookAccessor` (`SpellBook`) |
| `ticex.mekanism.mixins.json` (`TicEXMekanismMixinPlugin`) | 8 | 2 | **10** | **共通 (8)**: `IModifiableMixin` (`IModifiable`), `MekanismHUDMixin` (`MekanismHUD`), `MekaSuitEnergyLevelMixin` (`MekaSuitEnergyLevel`), `ModifiableArmorItemMixin` (`ModifiableArmorItem`), `ModuleHelperMixin` (`ModuleHelper`), `ModuleJetpackUnitMixin` (`ModuleJetpackUnit`), `ModuleNutritionalInjectionUnitMixin` (`ModuleNutritionalInjectionUnit`), `ModuleTweakerContainerMixin` (`ModuleTweakerContainer`)<br>**クライアント (2)**: `GuiModuleTweakerMixin` (`GuiModuleTweaker`), `HUDHandlerMixin` (`HUDRenderer`) |
| `ticex.projecte.mixins.json` (`TicEXPEMixinPlugin`) | 1 | 0 | **1** | `KeyPressPKTMixin` (`KeyPressPKT`) |
| `ticex.slashblade.mixins.json` (`TicEXSlashBladeMixinPlugin`) | 5 | 4 | **9** | **共通 (5)**: `InputCommandEventMixin$Later`, `InputCommandEventMixin$Older` (`InputCommandEvent`), `ItemSlashBladeMixin` (`ItemSlashBlade`), `AttackHelperMixin` (`AttackHelper`), `SummonedSwordMixin` (`EntityAbstractSummonedSword`)<br>**クライアント (4)**: `BladeRenderStateMixin` (`BladeRenderState`), `FaceMixin` (`Face`), `LayerMainBladeMixin` (`LayerMainBlade`), `SlashBladeTEISRMixin` (`SlashBladeTEISR`) |
| **合計** | **43** | **13** | **56** | `src/main/java/moffy/ticex/mixin/` の Java ファイル数 56 と完全一致 |

---

## 11. 実装とドキュメント（README / Wiki / lang）の差異・注意点

1. **README / Wiki との乖離**:
   - `README.md` / `README.jaJP.md` には **Botania**・**Ars Nouveau**・**JEI** が未記載（実装にはモジュールあり）。
   - 逆に **Tinkers' Things** は README / Wiki に記載があるが、現行コードベースに専用モジュール・`ModList` 参照・`多層` / `花吹雪` モディファイアは存在しない。
   - `Wiki/Modifier_Traits_ja.md` には `od` / `astral` / `blazing` / `reconstruction` や Botania・Ars Nouveau のモディファイア、新 TiCEX 特性（`afloat`, `dungeon_master`, `unravel`, `telescope`, `planetarium`）が未記載。
2. **翻訳キー（`en_us.json` / `ja_jp.json`）の未登録・差異**:
   - `item.ticex.molten_blazing_bucket`, `modifier.ticex.cluster`, `modifier.ticex.enchantment_supplier`, `modifier.ticex.apoth_supplier` は未定義。
   - `modifier.ticex.blazing_fortune` の説明文は「ドロップ増加」だが、実コードは `FieryAttackModule(flat 800)` による炎上効果。
3. **ID・クラス名・データ上の軽微な不整合**:
   - `ticex:meka_tool` の表示名は `MekaEdge`、ToolDefinition ID は `ticex:meka_edge`。
   - `ticex:revival_spellbook_irons` の ToolDefinition ID は `ticex:revival_spellbook`。
   - `ticex:mekanic` エンティティの `EntityType.Builder#build()` 引数文字列は `"ticex:mekanic_arrow"`。
   - `DamageTypeProvider.java` で `TOOL_DRACONIC` の `msgId` が `"ticex.tool_draconium"` になっている。
   - フィールド/クラス/キーの軽微なタイポ: `RADIATION_SHELDING_CORE`, `ModifierGravitiy`, コンフィグキー `gantletRemainTicks`。
