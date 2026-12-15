# SkyBurst

Minecraft Java 1.8.9 向けの討伐コンボとアイテム獲得演出。Forge と ChatTriggers 2.2 系を使う開発版です。Minecraft 実機と Hypixel での動作、利用規約への適合性は未確認です。

## ダウンロードと起動

[配布 ZIP](https://raw.githubusercontent.com/kurtkensuke-ui/SkyBurst/main/dist/SkyBurst-0.1.1.zip) ・ [開発用ソース ZIP](https://github.com/kurtkensuke-ui/SkyBurst/archive/refs/heads/main.zip)

1. 解凍し、内側の SkyBurst フォルダーを config/ChatTriggers/modules/ にコピーします。SkyBurst/metadata.json が直接入るようにします。
2. シングルプレイで `/ct load` を実行し、`/skyburst` → Preview から演出を確認します。
3. Drops でアイテムを登録し、Apply で保存します。詳細は [導入・検証手順](README.txt) を参照してください。

## ゲーム内のデバッグ

- `/skyburst status` で有効状態、コンボ数、追跡中の MOB 数、登録ルール数、所持数の基準があるか、演出の待機数を確認できます。
- `/skyburst debug` でローカルチャットの診断表示を切り替えます。初期状態は OFF です。
- 直接攻撃で Attack tracked、1.3 秒以内の死亡検出で Kill、時間切れで Combo expired と表示します。共同討伐では誤判定があり得ます。
- アイテムは画面を閉じて baseline=true になってから拾います。Drop が出たら所持数の増加を検出しています。
- 修正後はモジュールの index.js を更新し、`/ct load` で再読み込みします。設定ファイルは上書きしないでください。

## 開発とテスト

Node.js 22 推奨。追加パッケージは不要です。

```sh
git clone https://github.com/kurtkensuke-ui/SkyBurst.git
cd SkyBurst
node --check SkyBurst/index.js
node test.cjs
```

VS Code でリポジトリ直下を開き、SkyBurst/index.js の kill または scan 内にブレークポイントを置いて F5 を押します。test.cjs が Minecraft の一部を模擬します。描画、サウンド、Forge イベントの実際の挙動はゲーム内で確認してください。

不具合報告には利用バージョン、再現手順、期待した動作、実際の動作、該当する診断行だけを添えてください。個人情報やチャット履歴は除いてください。

[GitHub Actions](https://github.com/kurtkensuke-ui/SkyBurst/actions) で push とプルリクエストごとにテストを実行します。各実行の Artifacts からその時点のビルドを取得できます。
