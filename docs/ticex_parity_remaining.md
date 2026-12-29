# TiCEX 機能互換の残課題

この文書は、`ticex_sgex_individual_function_audit.md` に記載した修正前の比較に対し、SGEXへの実装後も残る制約と未検証範囲をまとめたもの。互換MODは Minecraft 1.21.1 / NeoForge 版を対象とする。

## 現在の仕様差・未対応

- **旧スロット系**: Nectar／Eternity／Injectが増やす旧TConstructのDefense／Upgrade／AbilityスロットはSilent Gearに存在しない。現在は防御補正・Starcharged上限・DEグリッド拡張として扱っており、旧スロットの完全再現ではない。旧TConstructのツール枠数・Modifier上限の一括上書き設定もない。
- **`disabledModules`**: 現在の設定値は起動時のモジュール登録を無効にできない。既存ワールドの装備やブロックを消さないため、既存登録を突然抑止する変更は加えていない。登録を保ったままレシピ、イベント、Capability、Mixinを無効化できる設計が必要。
- **旧MOD固有の依存**: 旧RF炉はTConstructの流体燃料タンクで、SGEXの炉はPMW Foundryの熱源。旧TConstruct専用燃料レシピの自動読込と、旧Embossment用ジオードは直接再現していない。SGEXのFluid Transmuterは後方互換のFE／内蔵タンク導線も残す。
- **描画**: SGEXのツールシェーダーはSilent Gearの通常／遠距離レンダラー向け。SlashBlade・TaCZなど独自レンダラーは対象外で、防具は現状エンティティへの重ね描画。SlashBlade標準モデルの同一OBJグループ内で刀身と鞘を別色にすることはできない。RF炉の外枠はバニラのレンガで代用する。
- **旧外部派生MOD**: SRelicの1.21.1 NeoForge版およびIDを確認できず専用レシピは未追加。Sakura Tinker専用のCosmic／翼描画も旧版と同じ対応を確認できていない。
- **Telescope**: 攻撃Trait列の開始値を用いるよう修正済み。ただし旧TConstructはクリティカル前、現NeoForgeイベントはクリティカル後の値を基準にするため、クリティカル時に他の能力と組み合わせた計算順には差が残り得る。
- **外部フック**: TConstruct固有の汎用Projectile Hit ModifierフックにはSilent Gearの直接の対応APIがない。SGEX自身の特性は個別処理しているが、他MODが同フックへ追加した動作の同一性は保証できない。
- **設定移行**: RF炉の旧温度・速度表のキーと値形式は利用できるが、TiCEXの別設定ファイルからSGEX設定への自動転記はしない。

## 検証で残る範囲

- 開発用GameTestは実際に導入したMODと、そのテストが実行した範囲に限る。未導入MOD向けテストはスキップされる。描画、入力、GUI、手動のTaCZ射撃／装填、実際の複数ブロック採掘、各Mekanismモジュール、Affix／Gemの全効果、外部搬送機器、共有サーバー権限、ワールドの保存・再起動について、全組み合わせを証明するものではない。
- PMW Foundryの実構造・給電・溶融はGameTestで確認したが、互換Mixinは手元のProductive Metalworks 1.15.1の内部実装を対象としている。他版は別途確認が必要。Silent GearのTrait合算Mixinも4.2.2の実装を対象としている。
- 隔離ワールドのクライアントはMODおよび描画リソース初期化まで進んだが、自動ワールド表示が完了せず、画像・画面操作の確認は未完。
- 範囲攻撃はSilent GearのTrait処理による近似。範囲採掘は元ブロックが破壊後に空気になった場合に行うため、液体などに即置換される場合は実行しない。
