# SkyBurst | Fabric 26.2

Minecraft Java Edition **26.2** 向けのクライアント専用 MOD。討伐コンボと登録アイテムの獲得を HUD と効果音で通知します。

[SkyBurst 0.2.1 JAR をダウンロード](https://raw.githubusercontent.com/kurtkensuke-ui/SkyBurst/main/dist/SkyBurst-0.2.1%2Bmc26.2-impact.jar) ・ [リリース](https://github.com/kurtkensuke-ui/SkyBurst/releases/tag/v0.2.1-impact) ・ [旧 1.8.9 ChatTriggers 版](LEGACY.md)

## Modrinth App での更新

Minecraft を終了し、対象インスタンスのフォルダーを開きます。mods 内の SkyBurst 0.2.0 または旧 0.2.1 を取り出し、上の JAR だけを入れます。既存の Fabric API 0.161.0+26.2 と config/skyburst.json はそのまま使えます。内部バージョンは 0.2.1 のままです。ファイル名の impact で識別してください。

## 新規導入

1. [Fabric Loader](https://fabricmc.net/use/installer/) で Minecraft 26.2 用プロファイルを作成します。Loader 0.20.1 推奨、Java 25 を使用します。
2. [Fabric API 0.161.0+26.2](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.161.0+26.2/fabric-api-0.161.0+26.2.jar) と SkyBurst の JAR を解凍せず、そのプロファイルの mods フォルダーに置きます。Forge と ChatTriggers は不要です。
3. シングルプレイで `/skyburst` を実行して Preview を開きます。HUD からドラッグ移動、Drops から手動登録や所持品の選択ができます。J キーで現在の獲得演出をスキップします。キーは操作設定から変更できます。

## コンボと音の設定

- `/skyburst` → Audio でコンボ音、獲得音、マスター、爆発、雷鳴を切り替えます。音量・音程・重低音・試聴では初期音量、最大音量、音程上昇率、低音を調整し、任意のコンボと MAX を試聴できます。ゲームのプレイヤー音量にも従います。
- 初期上限 20 では 1 から打撃・低音・金属音、5 から爆発、10 から雷鳴と衝撃、15 から時間差の爆発と低い咆哮を使います。段階は最大値の 25 / 50 / 75 / 100 % です。最大到達時はチャレンジ達成音とレベルアップ音が鳴ります。継続中は MAX を保ち、追加討伐でファンファーレを繰り返しません。
- 高速討伐では加算を維持しながら、約 90 ms 内の打撃をまとめます。コンボ音は最大 10 種類、各種類 1 声まで。長い音は短くフェードさせます。別の MOD やリソースパックの音量によってはマスターを下げてください。
- ローカル BGM は初期 OFF。自分の OGG Vorbis ファイルをインスタンス内の `config/skyburst.ogg` に置き、Audio → ローカル BGM で開始数と音量を指定します。モノラルまたはステレオ、8～96 kHz、128 MiB 以下、0.25 秒以上。ゲームの音楽音量も有効にしてください。Java Sound の既定出力を使います。コンボ終了でフェードアウトします。MP3・URL 非対応です。

## マルチプレイでの挙動

- サーバー側の導入は不要です。操作の自動化、独自の通信、パケットの変更、チャット本文の収集、リソースパックの置換は行いません。効果音にはゲームの既存音を使用するため、リソースパックに応じて音色が変わる場合があります。
- 自分が直接攻撃した、遮蔽物のない MOB の死亡アニメーションを 1.8 秒間追跡します。最後の一撃を他の人が与えた場合も数えることがあります。遠距離攻撃、スキル、即時消滅、特殊な表示の敵は検出できない場合があります。
- `mc.hypixel.net` などの Hypixel ホストでサイドバーに SKYBLOCK がある場合、Combo の「SkyBlock 消失 + Combat XP」が有効になります。直接攻撃した MOB が消えた場合、自分のアクションバーの `+23.5 Combat (…)` 形式の経験値表示と前後 900 ms 以内で照合します。死亡演出の加算と重なる通知や、同じ表示の反復は抑えます。
- 遠距離・スキル向け「XP 単独推定」は初期 OFF です。有効にすると、死亡や消失と照合できない Combat 経験値通知を約 750 ms 後に 1 件として扱います。共有経験値や討伐以外の報酬での誤加算、複数討伐の集約、同じ数値の反復や他 MOD による表示変更での取りこぼしがあり得ます。正確なラストヒット判定ではありません。
- Drops で所持品から選択するとマルチプレイでは表示名を完全一致で登録します。手動入力した minecraft:diamond などの通常 ID は名前より優先されます。非公開のカスタムタグは参照しません。従来の名前空間なしの固有 ID は登録名で照合するため、ID だけのルールには表示名を追加してください。
- 参加時の約 2 秒と、チャット以外の GUI 操作中は比較を休止します。装備を含む所持総数を 5 tick ごとに比較し、同じルールの再通知を 1.5 秒抑制します。メニュー受取、短時間の入手と消費の相殺、名前の変更では未検出や誤通知があり得ます。
- `/skyburst status` で追跡数と基準値の状態を確認します。`/skyburst debug` で自分の画面だけに診断を表示できます。

[Hypixel Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962) と [Hypixel SkyBlock Rules](https://support.hypixel.net/hc/en-us/articles/4508088842898) を参照しました。Hypixel の公式承認は受けていません。MOD の利用は自己責任です。Modrinth App 経由の起動、mc.hypixel.net への接続、SkyBlock 独自の敵やリソースパックとの組み合わせは未検証です。

## ビルドとテスト

JDK 25 で `./gradlew clean build`（Windows では `gradlew.bat clean build`）を実行します。Gradle 9.8.2、Fabric Loom 1.19.7、Fabric Loader 0.20.1、Fabric API 0.161.0+26.2 を使い、検証タスク verifySkyBurst を実行して build/libs に出力します。Python 版のビルドは補助用です。旧版の Node.js テストは Fabric の検証には使いません。

### 0.2.1 SkyBlock 版の動作確認

Minecraft 26.2 を仮想ディスプレイとオフラインのローカルワールドで起動しました。直接討伐での加算、5 秒後のリセット、コンボと LEGENDARY のプレビュー、所持品からの登録、拾得通知を確認しました。チャットを閉じた直後に通知が抜ける問題を修正し、配布 JAR で再起動してルールの復元とダイヤ入手時の RARE 表示を確認しました。音声出力は仮想デバイスのため実際の聴感は未確認です。

### 効果音強化版の検証

Minecraft 26.2 で起動し、ローカルワールドで直接討伐、コンボ加算、時間切れ、試聴画面を確認しました。初期設定の 1 / 5 / 10 / 15 / 20 の試聴を OpenAL の仮想出力で録音し、テスト区間でクリッピングは検出されませんでした。OGG は仮想出力でデコード、ループ、フェード、欠損時の処理を検証しました。実機スピーカーでの聴感や FPS の定量計測は未検証です。SkyBlock 固有の経験値表示と死亡・消失の照合は模擬入力で検証しています。
