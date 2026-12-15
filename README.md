# SkyBurst | Fabric 26.2

Minecraft Java Edition **26.2** 向けのクライアント専用 MOD。討伐コンボと登録アイテムの獲得を HUD と効果音で通知します。

[SkyBurst 0.2.1 JAR をダウンロード](https://raw.githubusercontent.com/kurtkensuke-ui/SkyBurst/main/dist/SkyBurst-0.2.1%2Bmc26.2-skyblock.jar) ・ [リリース](https://github.com/kurtkensuke-ui/SkyBurst/releases/tag/v0.2.1-skyblock) ・ [旧 1.8.9 ChatTriggers 版](LEGACY.md)

## Modrinth App での更新

Minecraft を終了し、対象インスタンスのフォルダーを開きます。mods 内の SkyBurst 0.2.0 または旧 0.2.1 を取り出し、上の JAR だけを入れます。既存の Fabric API 0.161.0+26.2 と config/skyburst.json はそのまま使えます。内部バージョンは 0.2.1 のままです。ファイル名の skyblock で識別してください。

## 新規導入

1. [Fabric Loader](https://fabricmc.net/use/installer/) で Minecraft 26.2 用プロファイルを作成します。Loader 0.20.1 推奨、Java 25 を使用します。
2. [Fabric API 0.161.0+26.2](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.161.0+26.2/fabric-api-0.161.0+26.2.jar) と SkyBurst の JAR を解凍せず、そのプロファイルの mods フォルダーに置きます。Forge と ChatTriggers は不要です。
3. シングルプレイで `/skyburst` を実行して Preview を開きます。HUD からドラッグ移動、Drops から手動登録や所持品の選択ができます。J キーで現在の獲得演出をスキップします。キーは操作設定から変更できます。

## マルチプレイでの挙動

- サーバー側の導入は不要です。操作の自動化、独自の通信、パケットの変更、チャット本文の収集、リソースパックの置換は行いません。効果音にはゲームの既存音を使用するため、リソースパックに応じて音色が変わる場合があります。
- 自分が直接攻撃した、遮蔽物のない MOB の死亡アニメーションを 1.3 秒間追跡します。最後の一撃を他の人が与えた場合も数えることがあります。遠距離攻撃、スキル、即時消滅、特殊な表示の敵は検出できない場合があります。
- Drops で所持品から選択するとマルチプレイでは表示名を完全一致で登録します。手動入力した minecraft:diamond などの通常 ID は名前より優先されます。非公開のカスタムタグは参照しません。従来の名前空間なしの固有 ID は登録名で照合するため、ID だけのルールには表示名を追加してください。
- 参加時の約 2 秒と、チャット以外の GUI 操作中は比較を休止します。装備を含む所持総数を 5 tick ごとに比較し、同じルールの再通知を 1.5 秒抑制します。メニュー受取、短時間の入手と消費の相殺、名前の変更では未検出や誤通知があり得ます。
- `/skyburst status` で追跡数と基準値の状態を確認します。`/skyburst debug` で自分の画面だけに診断を表示できます。

[Hypixel Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962) と [Hypixel SkyBlock Rules](https://support.hypixel.net/hc/en-us/articles/4508088842898) を参照しました。Hypixel の公式承認は受けていません。MOD の利用は自己責任です。Modrinth App 経由の起動、mc.hypixel.net への接続、SkyBlock 独自の敵やリソースパックとの組み合わせは未検証です。

## ビルドとテスト

JDK 25 で `./gradlew clean build`（Windows では `gradlew.bat clean build`）を実行します。Gradle 9.8.2、Fabric Loom 1.19.7、Fabric Loader 0.20.1、Fabric API 0.161.0+26.2 を使い、検証タスク verifySkyBurst を実行して build/libs に出力します。Python 版のビルドは補助用です。旧版の Node.js テストは Fabric の検証には使いません。

### 0.2.1 SkyBlock 版の動作確認

Minecraft 26.2 を仮想ディスプレイとオフラインのローカルワールドで起動しました。直接討伐での加算、5 秒後のリセット、コンボと LEGENDARY のプレビュー、所持品からの登録、拾得通知を確認しました。チャットを閉じた直後に通知が抜ける問題を修正し、配布 JAR で再起動してルールの復元とダイヤ入手時の RARE 表示を確認しました。音声出力は仮想デバイスのため実際の聴感は未確認です。
