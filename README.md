# Create: Selective Machinery

Minecraft 1.21.1／NeoForge 21.1.219／Create 6.0.10向けの小型アドオンです．
Createの移動からくりを個体単位で制御する`個別からくり操作盤`と，フィルターに一致するブロックだけを破壊する`フィルタードリル`を追加します．

## 追加されるもの

### 個別からくり操作盤

Createの移動からくりActorを位置単位で最大64個まで登録し，登録した個体だけを停止・再開できます．
メカニカルローラーだけでなく，Mechanical Drill，Deployer，Harvester，Portable Storage Interfaceなど，Createの`MovementBehaviour`を持つActorを選択できます．
1台の操作盤へ異なる種類のActorを混在して登録できます．

実行時にはCreateの`MovementBehaviour#canBeDisabledVia`を確認します．Create自身がContraption Controlsから無効化できないものとして扱うActorは，本Modでも停止しません．Create標準のContraption Controlsそのものは選択対象外です．

- 空手で操作盤を右クリックすると，登録済みActorの稼働状態を切り替えます．
- 静止中はレッドストーン信号でも制御できます．信号ありで停止，信号なしで稼働です．
- Create標準のContraption Controlsと併用できます．どちらか一方でも停止を要求していれば停止します．
- 1台につき最大64個，操作盤から128ブロック以内を登録できます．
- 列車では同一Carriage Contraption内のActorだけが実際の制御対象になります．

### CreateレンチによるActor選択

専用の`からくり選択レンチ`は廃止しました．Create標準のWrenchをそのまま使用します．

1. 列車または移動からくりを組み立てる前に，個別からくり操作盤を設置します．
2. Createのレンチで操作盤を右クリックすると，そのレンチが選択モードになります．
3. 同じレンチで制御したいCreate Actorを右クリックします．もう一度右クリックすると選択解除です．
4. ローラー，ドリル，デプロイヤーなど異なる種類を同じ操作盤へ混在して登録できます．
5. 選択モード中に同じ操作盤をもう一度右クリックすると選択モードを終了します．
6. 操作盤をShift＋右クリックすると，登録をすべて消去してその操作盤へ接続します．
7. 車両を組み立て，移動中の操作盤を右クリックして登録ActorをON／OFFします．

選択モード中でも，MovementBehaviourを持たない通常ブロックへレンチを使った場合はCreate標準のレンチ動作へ処理を渡します．

### フィルタードリル

CreateのMechanical Drillを基にしたフィルター付きドリルです．指定したブロックだけを破壊します．固定設置した回転機械としても，列車・移動からくりのActorとしても動作します．

- ブロックアイテムを直接指定すると，そのブロックだけを破壊します．
- CreateのList Filterで複数種類のホワイトリスト／ブラックリストを使用できます．
- CreateのAttribute Filterも使用できます．
- フィルター未設定時は安全側として何も破壊しません．
- Create標準の破壊不能ブロック判定は維持します．
- 回転負荷はMechanical Drillと同じ`4 SU/RPM`です．
- Create標準のContraption Controlsと本Modの個別からくり操作盤から停止できます．

表示名は`フィルタードリル / Filtered Drill`ですが，既存ワールドとの互換性を保つためレジストリIDは`create_selective_machinery:selective_drill`を維持しています．

## フィルタードリルの使い方

1. フィルタードリルを設置し，後部シャフトへ回転力を接続します．
2. ドリル先端・後部以外の側面へ照準を合わせます．フィルター枠が表示されます．
3. 破壊したいブロックのアイテム，設定済みList Filter，またはAttribute Filterを持って枠を右クリックします．
4. フィルターを外す場合は空手で枠を右クリックします．未設定に戻ると何も破壊しません．
5. 列車や移動からくりで使う場合は，フィルターを設定してから組み立てます．

直接ブロックを指定した場合はBlockStateを対応するブロックアイテムへ変換して判定するため，向き・含水・成長段階などのBlockStateプロパティまでは区別しません．対応するアイテムを持たないブロックは直接指定できません．

不一致ブロックは破壊しません．列車や移動からくりがそのブロックを物理的に通過できることを保証する機能ではないため，進路を塞ぐ不一致の固体ブロックでは通常どおり衝突または停止する可能性があります．

## クリエイティブタブ

`Create: Selective Machinery`専用タブを追加します．現在は次の2項目をまとめています．

- 個別からくり操作盤
- フィルタードリル

Create標準のレンチはCreate側のアイテムなので，本Modの専用タブには重複登録しません．

## レシピ

- 個別からくり操作盤：CreateのContraption Controlsを基礎に作成します．
- フィルタードリル：Mechanical Drill，Brass Sheet，Electron Tubeから作成します．

正確な配置は`src/main/resources/data/create_selective_machinery/recipe/`内のJSONを参照してください．専用選択レンチのレシピは1.2.0で削除されています．

## 対象バージョン

```text
Minecraft: 1.21.1
NeoForge: 21.1.219以降の21.1系
Create: 6.0.10 build 280以上，6.1.0未満
Java: 21
Mod: 1.2.0
```

## ビルド

JDK 21を使用します．Gradle Wrapperを同梱しているため，clone後に次を実行します．

Linux／macOS:

```bash
./gradlew build
```

Windows:

```powershell
.\gradlew.bat build
```

出力JARは次です．

```text
build/libs/create_selective_machinery-1.2.0+mc1.21.1.jar
```

静的整合性検査だけを実行する場合は次です．

```bash
python3 scripts/validate_source.py
```

GitHub Actionsでは静的検査の後に実際のGradleビルドを行います．

## 実装上の互換性

個別操作盤の選択座標は操作盤の向きを基準に保存するため，操作盤とActorを一緒に水平方向へ回転して再配置しても関係を維持します．1.1.0で保存された単一Actor種別情報は1.2.0では無視され，保存し直した時点で旧フィールドを除去します．既存の位置選択はそのまま利用できます．

実行時の個別停止は`AbstractContraptionEntity#tickActors`へ統合し，Create標準の種類別停止状態と位置別停止状態をOR合成します．フィルタードリルの移動時判定は`ContraptionCollider#isCollidingWithWorld`の地形衝突事前判定にも適用します．Createレンチへの選択機能は`WrenchItem#useOn`の先頭で，本Modが処理する場合だけ横取りします．

## ライセンス

本リポジトリのコードはApache License 2.0です．詳細は`LICENSE`を参照してください．Create由来コード・設計の帰属については`NOTICE`を参照してください．Createのアセットファイルは本リポジトリへ再配布せず，インストール済みCreateのリソースIDを参照します．
