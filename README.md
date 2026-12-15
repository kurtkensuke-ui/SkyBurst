# SkyBurst | Fabric 26.2

Minecraft Java Edition **26.2** 向けのクライアント専用 MOD。討伐コンボと登録アイテムの獲得を HUD と効果音で通知します。

[SkyBurst 0.2.1 JAR をダウンロード](https://raw.githubusercontent.com/kurtkensuke-ui/SkyBurst/main/dist/SkyBurst-0.2.1%2Bmc26.2.jar) ・ [リリース](https://github.com/kurtkensuke-ui/SkyBurst/releases/tag/v0.2.1) ・ [旧 1.8.9 ChatTriggers 版](LEGACY.md)

## 導入

1. [Fabric Loader](https://fabricmc.net/use/installer/) で Minecraft 26.2 用プロファイルを作成します。Loader 0.20.1 推奨、Java 25 を使用します。
2. [Fabric API 0.161.0+26.2](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.161.0+26.2/fabric-api-0.161.0+26.2.jar) と SkyBurst の JAR を解凍せず、そのプロファイルの mods フォルダーに置きます。Forge と ChatTriggers は不要です。
3. シングルプレイで `/skyburst` を実行して Preview を開きます。HUD からドラッグ移動、Drops から手動登録や所持品の選択ができます。J キーで現在の獲得演出をスキップします。キーは操作設定から変更できます。

設定は config/skyburst.json に保存します。旧版の設定は自動移行されません。名前は完全一致で、ID 入力時は ID が優先されます。同時に複数の条件を満たす場合は最初のルールを使います。

## 検証

- `/skyburst debug` で診断表示を切り替え、`/skyburst status` で追跡数、コンボ、ルール数、所持数の初期化状態と待機数を確認できます。
- 直接攻撃後 1.3 秒以内の死亡を推定でカウントします。共同討伐、遠距離攻撃、特殊な敵では誤検出や未検出があります。
- GUI を閉じた状態で 5 tick ごとに装備を含む所持総数を照合します。参加直後、GUI 操作中、基準値取得時は通知しません。同一ルールは 1.5 秒抑制します。
- 開発版です。Minecraft 実機と Hypixel での動作、規約適合性は未確認です。利用するサーバーの最新ルールを確認してください。

## ビルドとデバッグ

JDK 25、Python 3.10 以降、curl が必要です。リポジトリ直下で次を実行します。

```sh
python3 fabric/build.py
```

依存ファイルを SHA-256 で検証し、26.2 の公式クライアントと Fabric API に対してコンパイルします。コンボ、ルール、設定のテストとクラス読み込みを確認して fabric/build に JAR を出力します。ゲーム本体は含みません。更新時は Minecraft を終了して古い JAR を置き換えます。

[Actions](https://github.com/kurtkensuke-ui/SkyBurst/actions) の fabric ジョブで毎回ビルドし、Artifacts に保存します。Node.js のテストと既存の VS Code 設定は旧版専用です。
