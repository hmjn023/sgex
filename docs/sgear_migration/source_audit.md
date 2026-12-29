# SGEX の移植コードと素材の出典調査

対象は SGEX の履歴整理前の b1cd68e（画像整理後 e8b4c54、シェーダー整理後 20b7462）とその作業ツリー、[TiCEX 3938ed6f](https://github.com/mofumofumoffy/ticex/tree/3938ed6f197f90c7e7f00c80f7e253abb73f65a2)。
TiCEX は作業中の変更を除き Git のオブジェクトを使用した。
[TiCEX の規定](https://github.com/mofumofumoffy/ticex/blob/3938ed6f197f90c7e7f00c80f7e253abb73f65a2/LICENSE.md)
ではファイルヘッダーが優先され、無指定は原則 MIT。第三者の権利は別途扱う。

## Java

TiCEX の Java パスに tacz、TicEXArsEvent、arsnouveau、GunItem、Reactive、Alterative、
BlitzGun のいずれかを含む20ファイルを大文字小文字を区別せず抽出した。
個別の GPL/LGPL 表示がある13ファイルを含む。SGEX の現行 Java 全体と比較し、
コメント、package、import を除いて単語と記号に分けた。最長の連続一致は21トークンで、
ModifiableGunItem と BlitzGunItem などの damageItem 宣言付近に限られた。
この方法は改名や構造変更を伴う移植を判定できない。以下は対応する処理を読んだ結果。

### TaCZ

| TiCEX | SGEX | 比較結果 |
|---|---|---|
| TicEXTaczModule.init | TaCZModule.initialize / addGearComponents | 銃と触媒を登録。SGEX は既定コンポーネントと発射・弾生成・撃破イベントも登録する。 |
| ModifiableGunItem | BlitzGunItem | 共通の親は ModernKineticGunItem。TiCEX は IModifiableDisplay、ToolStack と Forge capability を使う。SGEX は GearItem を実装し、耐久・修理・バーを GearData / GearHelper に委譲する。 |
| TicEXTaczEvent.onBeforeHit | onBulletJoin / firingGun / onBulletHit / combineDamage | 銃弾と装備の攻撃力を二乗和の平方根で合成する点が共通。TiCEX は命中時の主手と TCon のフックを使う。SGEX は発射時の装備を弾に保存し、銃 ID を検証。Math.hypot、Mob 限定の補正、ヘッドショット化を行う。 |
| onAfterHit | onBulletHitPost / onBulletKill | TiCEX は主手の各 modifier に通知。SGEX は保存した銃でエンチャントを適用し、DE エネルギーは実際の主手から消費する。 |
| onMelee / getAABB | onMelee / onGunDamage / onShoot / onFire | TiCEX は周囲の標的を検索。SGEX は破損時のキャンセル、直接攻撃の補正、発射後の耐久消費を分離する。 |
| TicEXTaczUtils / BlitzGunIconDecorator / TaczRecipeProvider | SGEXItemDecorations / recipe/compat/tacz | TCon の描画ヘルパーやレシピ生成クラスは同梱していない。SGEX 側は独自の装飾処理と JSON を使用。 |

TiCEX の対象モジュールは GPL-3.0-only。TaCZ の依存 JAR（CurseForge 9623169）は GPL3 / CC BY-NC-ND 4.0 と表示。
[TaCZ 上流のライセンス](https://github.com/MCModderAnchor/TACZ/blob/1.20.1/LICENSE)も参照。
[1.21.1 移植元](https://github.com/MUKSC/TACZ-1.21.1) はコード GPLv3、素材 CC BY-NC-ND 4.0 と明記。
親クラスへの直接依存と命中処理の移植を考慮し、連携を含む SGEX 全体に GPL-3.0-only を適用する。
compileOnly は依存 JAR の同梱を避ける設定であり、派生性を判断する根拠にはならない。

### Ars Nouveau

| TiCEX | SGEX | 比較結果 |
|---|---|---|
| TicEXArsModule / ModifierReactive | ArsNouveauModule / ArsNouveauApiBridge.tryReactiveCast | コアの種類は共通。TiCEX は Reactive エンチャントを再現。SGEX は攻撃、右クリック、被弾などからコンポーネントまたは SpellCasterRegistry を介して発動。 |
| TicEXArsEvent / SpellContextMixin | ReactiveCooldown | TiCEX は SpellResolveEvent の前後で元装備を取得し、残り tick を減算。SGEX は装備の CUSTOM_DATA に次回発動時刻を保存。キャスト呼び出し時に設定するため、解決キャンセル時の動作は同一とは限らない。 |
| SpellWriteRecipeMixin.isMatch | SpellWriteRecipeMixin.sgex$matchReactiveCore | 最も近い Mixin。双方が先頭で羊皮紙と呪文を確認。SGEX は入力の CoreHelper 判定と親レシピの matches を併用し、失敗時は通常処理へ戻す。 |
| ReactiveEnchantmentRecipeMixin | recipe/compat/arsnouveau/reactive_core.json | TiCEX は結果の NBT とエンチャントを引き継ぐ。SGEX は装置のデータレシピで keepNbtOfReagent が false。 |
| ModifierAlterative.addAttributes / onInventoryTick | updateManaBonuses / onItemAttributes / tickThreads | マナ係数30、回復量、修理後に tick 可能な Perk を順に呼ぶ点が近い。SGEX は装備中の最大レベルと一時属性、コンポーネントを使う。個別ヘッダーのない ModifierAlterative もモジュール表との関係を要確認。 |
| PerkUtilMixin / ArmorPerkHolderMixin | PerkRegistryMixin / syncThreadSlots | TiCEX は防具部位から固定の魔術師防具を選ぶ。SGEX は素材にした防具のプロバイダーを参照し、Alterative の段階を最大3に制限する。 |
| 対応する同名処理なし | GearArmorItemMixin / ArcanistArmorEventsMixin | 元防具のピグリン中立化、粉雪歩行、他 MOD の装備判定を引き継ぐ。 |

TiCEX の Ars モジュール表は LGPL-3.0。Ars Nouveau 本体とは区別する。
コンパイル対象 5.8.0（6379806）の neoforge.mods.toml は GPL 表示。
META-INF/NOTICE.txt は Apache Lucene を示すため、同梱の Apache ライセンスを
Ars Nouveau 本体の許諾根拠にはしない。JAR のビルド日時直前の
[上流ソース](https://github.com/baileyholl/Ars-Nouveau/blob/446925796a97064e9c71f60b4f603e2ef605fe5b/gradle.properties)
は 5.8.0.4、[許諾文](https://github.com/baileyholl/Ars-Nouveau/blob/446925796a97064e9c71f60b4f603e2ef605fe5b/license.txt)
はコード LGPLv3、素材 ARR。配布 JAR と同一のソースであることまでは未確認。
[後日の条件変更](https://github.com/baileyholl/Ars-Nouveau/commit/838e8ed19c)もあるため版ごとに確認する。
SGEX は両 MOD の本体や素材を再配布しない。TiCEX の Ars 連携を元にした変更部分は
LGPLv3 第2条(b) に従い GPLv3 で提供する。独自部分には別途 MIT も適用する。
[配布条件と変更表示](../../THIRD_PARTY_NOTICES.md) を参照。

## 画像とシェーダー

[画像別の対応表](texture_origins.csv)の commit と author は TiCEX でそのパスを最後に変更した
コミットと Git 著者。原作者や権利者を示すものではない。trims は generated、他は main の resources 配下。
SGEX の変更前の PNG 123件中、80件が TiCEX とバイト一致（同一画像を使う複数のパスを含む）。
残る43件は下記の追加照合を行った。
GUI は [Tinkers’ Construct](https://github.com/SlimeKnights/TinkersConstruct/blob/1.20.1/LICENSE)
3.11.0.148 の assets/tconstruct/textures/gui/alloyer.png とも一致した。

### 残り43件の追加照合

[調査時の全43件と SHA-256](png_audit.csv) は textures/ からの相対パスで記録した。
照合先は TiCEX、Fantasy Ending、Astral Mekanism、mc-setup のローカル Git 履歴、
近隣プロジェクトのソース、手元の Gradle キャッシュ、検証環境の MOD、Minecraft 1.20.1 と 1.21.1。
JAR 870件を含む照合先で、重複を除いて PNG 114,541件をデコードできた。13件は読み込み不可だった。

- 縦長の正方形フレーム列を分割し、RGBA の一致に加えて、透明な余白を除いた輪郭を
  16×16 に正規化して回転・反転も比較した。矩形だけの一致は手掛かりから外した。
- 同じ寸法で輪郭が一致した候補は、色を出現順の番号に置き換えて配色の境界を比較した。
  また、5×5 の多色領域を画素単位で探した。中心が透明な領域や、可視画素が13未満、
  色数が4未満の領域、比較先が65,536画素を超えるフレームは部分照合から外した。
- 円形コア15件は中心からの距離で同心円状に色が分かれ、ハイライトの位置も共通。
  正規化した外形はバニラの海洋の心など371フレームと一致したが、色の境界は異なった。
  Mekanic コアの角丸の外形にも25フレームが一致した。いずれも改変元と判断する根拠は弱い。
- Fantasy Ending 連携コア4件、バケツ8件、Meka 装備2件は各組で SGEX 内の配色境界が一致した。
  設計図4件は Silent Gear の台紙と寸法内の配置が異なり、白い図柄も一致しなかった。
  8×1 の装飾パレット2件は色の順序を含む完全一致のみを調べた。
- 再構築テンプレートは32×32で日時の付随データと半透明の縁がある。余白を除き24×24に
  正規化した色と透明度も比較したが、近い候補でも外形と中央の模様が異なる。
  付随データだけでは作成者や外部由来かどうかは判断できない。

この範囲では外部画像の単純な色替えや部分コピーを裏付ける一致は見つからなかった。
再描画、複雑な合成、照合先にない作品からの改変までは否定できない。
調査時の配布用 JAR 内の全 PNG は CSV の43件とパス・SHA-256 ともに一致した。
その後、出典不明の再構築テンプレートはバニラの「監獄風の装飾」の鍛冶型
（`minecraft:item/ward_armor_trim_smithing_template`）を参照するよう変更した。
元の PNG を含む6コミットから画像を除外し、各モデルも同時に更新した（整理後の main は 22bb6b1）。
再ビルドした JAR の PNG は残る42件とパス・SHA-256 ともに一致した。

### SGEX の標準テクスチャ

上記は履歴整理時の記録。現在のアイテム、合金ブロック、液体変換器、液体の標準画像は
SGEX 用に新規作成した。外部画像と切り替えられるものは `sgex/textures/` に格納し、
`sgex/texture_aliases.txt` の第3列に `sgex` と記載した。液体のアニメーション定義も
同じ画像セットから読み込む。その他の専用アイコンは `assets/sgex/textures/item/` にある。

### 旧シェーダー

以下は履歴から除外した旧実装の調査結果。

| SGEX | 出典候補と具体的な一致 | 相違点と未解決事項 |
|---|---|---|
| sgex_cosmic.fsh | TiCEX avaritia/infinity.fsh と Re:Avaritia 7445855 の cosmic.fsh は、4321・239・347.4・63.4 による乱数列、回転軸、球面座標化が共通。 | SGEX は星を手続き的に描画。比較 JAR は MIT 表示。[上流](https://github.com/Nova-Committee/Re-Avaritia#license)はコードと画像を区別。原版 Avaritia までの権利関係は未確定。 |
| sgex_trace.fsh の main | TiCEX draconicevolution/trace.fsh、Draconic Evolution 8797042 の tools/tool_trace.fsh と座標補正、密度8、二重ループ、時間係数、色のべき乗処理が共通。 | SGEX は4段でマスクを使用。元は5段。[DE の配布条件](https://github.com/Draconic-Inc/Draconic-Evolution)にある Modpack 利用許可だけでは断片の再配布可否は判断できない。 |
| sgex_trace.fsh の snoise | [Ashima webgl-noise](https://github.com/ashima/webgl-noise/blob/master/src/noise3D.glsl) 系の順列、勾配、正規化が一致。 | Brandon's Core 6769922 の math.glsl は2引数で別実装。直接の取得元と版は未確定。[MIT の表示条件](https://github.com/ashima/webgl-noise/blob/master/LICENSE)に注意。 |

## 現行の外部リソース参照

SGEX は外部 MOD のシェーダー本体や設定ファイルを同梱しない。
ExternalGearShader がクライアントのリソース読み込み時に設定を取得し、
プログラム名とベクトル型の表記をメモリ上で調整する。頂点・フラグメントシェーダーと
インクルードは有効なリソースパックから取得する。TiCEX のアーカイブには依存しない。

- Cosmic は avaritia:cosmic を利用し、アトラス更新時に星10枚の UV を再取得する。
- Trace は draconicevolution:tools/tool_trace を利用し、Brandon’s Core の関数も外部参照する。
  本家の Trace はマスク画像を参照しないため、アイテムでは描画済みの深度を利用する。
- 片方が利用できなくても、他方は独立して有効になる。未導入時は装備にバニラの光沢を適用する。
  翼は発光テクスチャで代替する。useShader が false のときは装備への追加描画を行わない。
- 外部リソースを追加する際は、利用中の MOD やバニラの識別子を優先する。
  素材の同梱が必要な場合は、出典、利用条件、必要な表示を個別に確認する。

## 初回公開前の履歴整理

TiCEX と一致した PNG 76パス（旧名 socket_core.png を含む）とアニメーション設定40パスを
main の履歴から除外した。作業ツリーで一致した PNG 80件のうち RF 炉の5件は未コミットだった。
整理後の main を新規クローンして全12コミットを確認し、TiCEX 3938ed6f までの履歴と
同一の Git blob を持つ PNG・mcmeta は0件だった。改変素材の由来はこの検査の対象外。
旧 Cosmic・Trace 各3ファイル（vsh、fsh、json）も全コミットから除外した。

上記 SGEX の短縮ハッシュは調査時のローカル履歴を指す。公開準備でコミットの連絡先と
文書の絶対パスを整理した後の対応する先端は 0382109。
魂魄コアのアニメーション設定は外部アーカイブから読み、0.7.1 で抜けている
最終フレームのみメモリ上で補う。配布用 JAR に画像用の mcmeta は含めない。
