# TiCEX → Silent Gear (1.21.1 NeoForge) 移行設計ドキュメント一覧

TiCEX（1.20.1 / Forge / Tinkers' Construct アドオン）の現行仕様網羅リファレンス、および中核を **Silent Gear（1.21.1 NeoForge）** へ差し替えるためのコンテンツ設計資料一式です。

## ドキュメント一覧

1. [現行 TiCEX 全要素リファレンス](./ticex_complete_reference.md)
   - 現行 1.20.1 実装の全 18 モジュール・アイテム・ブロック・流体・マテリアル 12 種・モディファイア 57 種・Mixin 56 クラス・コンフィグ 20 項目をソースコード基準で網羅。
2. [コンテンツ移行・再設計方針書](./sgear_migration_content_plan.md)
   - ハイブリッド型（通常素材＋別種無制限 `Core` 枠）、Productive Metalworks 任意連携、ユーティリティ方針、全 57 モディファイアの振り分け、全 15 外部 Mod の 1.21.1 ターゲット。
3. [レシピ構想書](./sgear_recipe_design.md)
   - 全体プログレッション図、Productive Metalworks 導入時／未導入時の導線、独自合金 3 種・セラムカタリスト 14 種・専用 Blueprint・Mekanic Core の部位別装着・外部 Mod コアのクラフト・Salvager 回収。
4. [素材ステータス・合金システム設計書](./sgear_material_stats.md)
   - Silent Gear 標準素材とのベンチマーク、全 12 マテリアルの本体・防具・サブパーツステータス、Metal Alloyer / Recrystallizer / Super Mixer の自由配合方針。
5. [個別 Mod 連携 詳細仕様書](./sgear_integrations_spec.md)
   - 全 15 外部 Mod ＋ Productive Metalworks の Silent Gear 上での細かい挙動・相乗効果・旧 TiCEX からの改善点。
6. [テクスチャ・演出・ビジュアル設計書](./sgear_visual_design.md)
   - 既存アセット流用・新規テクスチャ・Silent Gear 動的色掛け・Mekanic Core 装着防具の 2 層描画・特殊シェーダー＆3D モデル演出・クライアント設定。
