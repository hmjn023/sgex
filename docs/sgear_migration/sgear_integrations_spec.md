# TiCEX → Silent Gear (1.21.1 NeoForge) 個別Mod連携 詳細仕様書

確定方針（ハイブリッド型・別種無制限 `Core` 枠・Productive Metalworks 任意連携・全 15 Mod 対応）に基づき、各外部 Mod 連携の**ゲームプレイ上の細かい挙動・相乗効果・旧 TiCEX からの改善点**をまとめた詳細仕様書です。

---

## 1. Mekanism（+ MekaWeapons / Mekanism: Generators）

- **Mekanic Core**: MekaSuit を部位ごとにカタリスト化し、同じ部位の既存 SGear 防具に装着する。防具の素材と成長状態を保ち、カタリストからモジュール構成・蓄電量を継承する。SGear 防具が対応部位の MekaSuit モジュールを搭載できるようになる。 [レシピ構想書](./sgear_recipe_design.md)
- **専用再構築装備**: `MekaEdge`（旧 `meka_tool`）
- **耐久とエネルギーの関係**:
  - 装備に FE/Joule が残っている間はエネルギーを消費して動作し、SGear 側の耐久を減らさない。
  - Mekanic Core 装着防具の電力シールドはコンフィグ（`mekaplateUseShield`）で ON/OFF 可能。
  - エネルギー枯渇時は Mekanism モジュール効果のみ停止し、SGear 装備としての基礎防御・基礎攻撃力は維持（通常耐久消費へフォールバック）。
- **SGear との相乗効果**:
  - `MekaEdge` の攻撃・採掘に SGear の Grade / Starcharged / 素材トレイト（`Sassy`, `Deflection` 等）や他 Mod の Core がそのまま乗る。
  - Mekanic Core 装着防具は Mekanism 標準の **Module Tweaker 画面・HUD・3D 防具モジュール描画**に対応する。`Mekanism: Generators` 導入時はソーラーヘルメットも描画する。
- **MekaWeapons ソフト連携**:
  - `Meka-Tana` / `Meka-Bow` 導入時は専用 Catalyst に対応し、攻撃増幅・テレポート・エネルギー矢等のモジュールを SGear 武器へ統合可能。
- **汎用 Core**:
  - `Radiation Shielding Core`: 任意の SGear 防具（4部位）へ装着することで Hazmat スーツ相当の放射線防護を付与。

---

## 2. Draconic Evolution

- **主役体験**: **SGear 装備から DE のモジュールグリッド GUI を開いてアップグレードを積めること**
- **段階構造（`Evolved Core` Lv1〜4 ＋ クリスタル素材 4種）**:
  - `Evolved Core`（Draconium → Wyvern → Draconic → Chaotic）を装着した SGear 装備は DE モジュールホストとして機能し、DE 標準キーでモジュール配置 GUI を開ける。
  - 装着した Core の Tier に応じてグリッドサイズと搭載可能な DE モジュール Tier（Energy / Speed / AOE / Attack / Shield / Undying 等）が段階解放される。
  - 4 段階クリスタル素材（`draconium`〜`chaotic`）は装備の本体/`Adornment` として `Soul Rending`・`Dragon Force`・`Lacerating` の副次トレイトを提供。
- **`Inject Core`（グリッド容量拡張）**:
  - `Core` 枠が別種無制限になったため、`Inject` は **DE モジュールグリッドの行・列（空きマス数）を拡張する** アップグレードとして機能し、DE モジュールをより多く詰め込めるようにする。
- **耐久と OP の関係**:
  - OP 残量がある間は SGear 耐久を消費しない。
  - `Dragon Force` の Lv4（Chaotic ダメージ変換）は旧 TiCEX 同様、コンフィグ（`easierDragonForce`）で解放可否を制御可能。

---

## 3. Re:Avaritia

- **素材 & トレイトの挙動**:
  - `Infinity`: ツールは `Omnipotence`（採掘速度最大・無敵貫通即死・Infinity 防具相手は爆発・使用中無敵）＋`Cosmic Unbreakable`＋`Cosmic Luck`＋`Bedrock Breaker`。防具は `Transcendental`（被ダメ無効・死亡キャンセル・飛行時翼モデル）。Cosmic シェーダー演出も維持。
  - `Crystal Matrix`: `Aftershock`（フルチャージ近接時に追加魔法ダメージ）＋`Bedrock Breaker`。
  - `Neutron`: 防具/`Coating`/`Lining` 特化。被弾時確率（コンフィグ `condensingDropProbability`）でニュートロン塊ドロップ＋超高 KB 耐性。
  - `Blazing`: `Skullfire`（スケルトン系からウィザスケ頭確定ドロップ）＋`Blazing Flame`（常時火属性）。
  - **旧 TiCEX からの改善点**: `Blazing Fortune` は旧実装で「説明はドロップ増加なのに実コードは炎上のみ」という乖離があったため、**炎上＋Looting/Fortune 相当のドロップ増加**として説明と挙動を一致させる。
- **汎用 Core**:
  - `Celestial Core`: ブーツ装着でクリエイティブ飛行。
  - `EndestShot Core`: 弓・クロスボウの着弾地点にブラックホール（`GapingVoid`）召喚。
  - `Eternity Core`: SGear 固有の限界突破 Core。装備の **Grade を `MAX` → `EX` へ引き上げ**、または **Starcharged 上限を III → IV/V へ解放**（段階最大 3）。

---

## 4. Botania Revived

- **古代の遺志 6 種（`ahrim`, `dharok`, `guthan`, `torag`, `verac`, `karil`）**:
  - 頭防具の `Adornment` または `Core` 枠へ装着可能（旧 TiC の防御スロット消費＋サルベージ回収を SGear 流に再現）。
  - 攻撃クリティカル時に各遺志の効果（弱体化 / 減少 HP 比例倍率 / 25% 吸血 / 鈍化 / 防具貫通 / ウィザー）が発動。`Etheric` の `Sassy`（確定クリティカル）とのコンボが強力。
- **`Nectar Core`（最大 Lv4）**:
  - 防具専用。レベルごとに防具の **Synergy 倍率・防御補正** を底上げし、複合素材防具の最終防御性能を極限まで引き上げる。

---

## 5. SlashBlade: Resharped

- **主役装備**: `Reforged SlashBlade`（刀身 `slashblade_blade` + 鞘 `slashblade_saya` + `Rod`）
- **カタリスト化**: 鍛冶台と Casting Table で共通の `shouldConsumeSlashblade` 設定を使う。
  - `false`（既定）では元の刀を残し、見た目（モデル・テクスチャ）と SA・SE のみを保存する。
  - `true` では元の刀を消費し、見た目（モデル・テクスチャ）と SA・SE に加えて、ProudSoul・Refine・エンチャントも保存する。
- **3 種の継承ギミック**:
  - `Koshirae`: `catalyst_slashblade` に保存されたデータを再鍛抜刀剣へ転写する。
  - `Hidden Proud`: `#slashblade:proudsouls` を投入して ProudSoul / Refine を強化し、SA/SE 付与および確率エンチャント継承（25/50/75/100%）。
  - `Konpaku`: 抜刀剣固有エンチャントを本から継承・統合。
- **SGear との相乗効果**:
  - 抜刀剣の通常斬撃・コンボ・幻影剣・SA のダメージ計算に、SGear の素材ステータス（Grading / Starcharged）とトレイト（`Sassy`, `Deflection`, `Aftershock`, `Dragon Force` 等）を統合。

---

## 6. TaCZ（1.21.1 NeoForge 公式版）

- **主役装備**: `Blitz Gun`（Plate + Grip/Rod + `catalyst_kinetic_gun`）
- **銃撃・近接への SGear 統合**:
  - 弾丸命中時・銃床近接攻撃時のダメージを `√(銃の元ダメージ² + SGear攻撃力²)` で合成（旧 TiCEX 踏襲）。
  - SGear のクリティカル判定および攻撃系トレイト（`Sassy`, `Deflection`, `Unravel`, `Dragon Force`, `Aftershock` 等）を銃撃ヒット時にも適用。
  - アタッチメント・弾薬・リロード・ADS 演出は TaCZ 本来の挙動をそのまま維持し、アイテムアイコンに再構築装飾を付与。

---

## 7. Apotheosis

- **標準互換の活用**: SGear 装備はそのまま Apotheosis の Affix（Mythic 等）・Gem ソケット・Reforging の対象となるため、旧 `apoth_supplier` は廃止して標準連携に任せる。
- **2 本立ての限界突破 Core**:
  - **`Overload Core`**: 通常は排他・競合するエンチャントの同時付与を解禁（例: ダメージ増加＋アンデッド特効＋虫特効、幸運＋シルクタッチ、各種ダメージ軽減の全種同時付与、修繕＋無限）。
  - **`Override Core`**: バニラ／Apotheosis の最大レベル上限を突破して合成可能（上限はコンフィグ `overrideLevelLimit`、既定 255）。

---

## 8. Ars Nouveau

- **`Reactive Core`**:
  - Reactive エンチャントとカスタムスペルを付与したコアを任意 SGear 装備へ装着し、攻撃・使用・被弾時に自動詠唱（内部クールダウン `reactiveCooldown` 既定 10 tick）。
- **`Alterative Core`（最大 Lv3）**:
  - 任意 SGear 防具に **Ars のスレッドスロット（Thread Slot）** と最大マナ（`+30*(Tier+1)`）・マナ再生（`+(Tier+1)`）・マナによる自動修繕を統合。

---

## 9. Iron's Spells 'n Spellbooks

- **主役装備**: `Revival Spellbook`（Plate + Binding + `catalyst_irons_spellbook`、最大スペルスロット 12）
- **固有トレイト `Overcasting`**:
  - 魔法詠唱ダメージを `√(元魔法ダメージ² + SGear攻撃力/魔法攻撃力²)` へ拡張し、攻撃系トレイト（`Sassy`, `Deflection`, `Dragon Force` 等）を魔法ヒットへ統合。
  - Silent Gear 固有の **`magic_damage` ステータス** が活きる最大の受け皿となり、`Astral`（高 `magic_damage` ＋高 `charging_value`）＋ Starlight Charging との組み合わせが最高峰の魔導書ビルドになる。

---

## 10. Curios API

- **主役装備**: `Resonance Gauntlet`（Curios `hands` スロット装備、`Exhausted Glove` から作成）
- **入手バランス**:
  - `Exhausted Glove` は Mob 討伐時に低確率（既定 `1/3001`）ドロップ。ダミー・防具立て等の除外設定（`gloveDropBlacklist` / ホワイトリスト切替）を引き継ぐ。
- **固有トレイト `Incomparable`（Lv6）**:
  - ガントレット内に最大 6 個の **SGear 装備** を格納可能（Shift+右クリックでインベントリ開閉）。
  - 装備中は格納された SGear 装備がプレイヤーの周囲に回転浮遊描画され、専用キー（既定：マウス中ボタン）でホーミング投射物として発射し、着弾時に格納装備の実ステータス＆トレイトで攻撃を行う（残存時間は `gauntletRemainTicks` で設定可）。

---

## 11. Create

- **`Cardboard Core`**:
  - 任意の SGear 防具 4 部位へ装着することで、Create v6 の段ボール防具ステルス（しゃがみ＆非飛行時に敵対 Mob から認識されない）を付与。1.21.1 では Create v6 が前提となるためシンプルに動作。

---

## 12. ProjectE

- **防具への装着**: ProjectE の Gem 防具から各部位のカタリストを作り、対応する Gem Core を通常の Silent Gear 防具に後付けする。同じ防具に Mekanic Core も装着でき、装着順は問わない。専用防具と専用 Blueprint は使わない。
- **部位別 Core 能力（ProjectE キーバインド対応）**:
  - 頭 **`Abyssal`**: 被ダメ軽減、自動 HP 回復、トグル暗視、水上歩行・水中呼吸、落雷攻撃。
  - 胸 **`Infernal`**: 被ダメ軽減、自動満腹回復、溶岩歩行、ノヴァ爆発。
  - 脚 **`Gravity`**: 被ダメ軽減、スニーク時周囲反発、空中スニーク急降下＆衝撃ダメージ。
  - 靴 **`Hurricane`**: 被ダメ軽減、飛行、落下ダメージ無効、トグルステップアシスト＆移動速度 2 倍。
- **拡張余地**:
  - 旧 TiCEX でレシピ未公開だった `Cluster`（Dark/Red Matter 級採掘速度）は、必要であれば「ProjectE 採掘速度 Core」として正式採用するか、引き続き見送るかを選択可能。

---

## 13. Psi

- **`Psionizing Radiation Core`**:
  - 任意 SGear 装備に Psi CAD 機能（初期 1 ソケット）を付与。ツールは攻撃・採掘時、防具は部位別イベント（頭: センサー / 胸: 被弾 / 脚: Tick / 靴: ジャンプ）で自動詠唱。
- **`Socket`（最大 +5）**: `cad_socket_basic` を追加入力してソケット数を最大 6 まで拡張。
- **`Sensor`**: Psi 化済みヘルメットへ `Exosuit Sensor` を組み込み、自動詠唱トリガーを設定。

---

## 14. CC: Tweaked

- **`Modem Core`（胸当て用）**:
  - プレイヤー行動イベント（`player_attack`, `player_hurt`, `player_jump`, `player_death`, `player_tick`）をインベントリ内の Pocket Computer へ通知。
  - 装着中の主要 Core / トレイト（`Deflection`, `Omnipotence`, `Evolved`, `Mekanic`, `Abyssal`, `Hurricane`, `Psionizing Radiation`, `Reactive`, `Incomparable`, `Overcasting`）の状態取得・ON/OFF・パラメータ操作を Lua API として公開。

---

## 15. JEI & Productive Metalworks（任意連携）

- **JEI**:
  - 液体変換器（`fluid_transmutation`）のレシピカテゴリ＋タンククリック参照。
  - Productive Metalworks 導入時は Foundry 合金・カタリスト鋳造を、未導入時は鍛冶台・Metal Alloyer のフォールバックレシピを自動表示。
- **Productive Metalworks** *(任意連携)*:
  - 導入時のみ `molten_reconstruction_core`・独自溶融合金の Foundry レシピおよび Casting Table でのカタリスト鋳造を有効化。未導入でも全アイテム・装備が SGear 単体導線で入手可能。

---

## 16. Fantasy Ending（Fantasy Construct 要素統合・ローカル 1.21.1 ポート連携）

- **対象 Mod**: ローカル `fantasy_ending`（1.21.1 NeoForge 独自ポート）への完全任意連携。
- **3 段階マテリアル（兼任型・自由配合対応）**:
  - `dream_shadow`（夢影の金属 / Tier 5）：`Dream Shadow` トレイト（Dream Shadow 追加ダメージ＋7 連撃衝撃波＋防具時の衰弱・凍結・落下耐性＆微再生）。
  - `star_particle`（星粒子 / Tier 5〜6）：`Starlight Resonance` トレイト（高 `magic_damage` / `charging_value`＋`fantasy_spell_power` / 回避率ボーナス、`Revival Spellbook` とも好相性）。
  - `fantasy_ending`（夢幻終焉インゴット / Tier 6+）：`FantasyEnding Damage` (Lv2) / `Fade Power` (Lv1) / `Runic Shield` / `Last Stand` / `Fantasy Ending Aegis` を標準搭載。
- **4 種の汎用 Core（任意 SGear 装備へ移植・重ね掛け可能）**:
  - **`FantasyEnding Damage Core`（最大 Lv5、素材合算上限 Lv7）**：攻撃命中時に `EntityActuallyHurt` 経由で `causeDeathFeDamage` の `[fantasy]` 直接ダメージを追撃＋`fantasy_ending_damage` 属性加算。
  - **`Fade Power Core`（最大 Lv5、素材合算上限 Lv7）**：攻撃命中時に `EntityASMUtil.addDelta` で敵の最大体力を直接削減。
  - **`Runic Shield Core`（防具各部位・1〜4 部位段階発動）**：部位数に応じて `FE_SHIELD_EC` の耐性（32→64→96→128）・貫通軽減・CD が強化され、4 部位で `healthDelta` 自動回復と低 HP 時投射物無効化を解放。
  - **`Last Stand Core`（防具各部位・1〜4 部位段階発動）**：経験値消費による死亡キャンセル＋`healthDelta` リセット。1〜3 部位は段階 CD（20s→10s→4s）付きで発動し、4 部位で CD なし＋有害デバフ浄化の完全不屈になる。
