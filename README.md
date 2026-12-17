# HelloJava · 坦克大战

一款用 **Java 21 + Swing/Java2D** 编写的单机 2D 坦克大战。不需要外部图片、音频素材或游戏引擎，坦克、砖墙、钢墙、基地、炮弹和爆炸全部由程序实时绘制。

![坦克大战开始界面](docs/screenshot.png)

## 游戏内容

- **3 个关卡**：第 1 关“双通道”、第 2 关“十字堡垒”、第 3 关重新使用第 1 关地图但敌军更强。
- **4 种敌军**：红色基础坦克、蓝色快速坦克、紫色火力坦克、绿色重甲坦克（3 点生命）。
- **可破坏地形**：砖墙可以被炮弹击毁，钢墙可以挡住普通炮弹。
- **基地防守**：保护底部金色基地。基地被摧毁或 3 条生命耗尽即失败。
- **生命与无敌时间**：玩家被击中后消耗 1 条生命并重生，重生后短暂无敌；敌军刚出现时也有短暂护盾。
- **计分与通关**：基础/快速/火力/重甲分别值 100/200/300/400 分，过关还有额外奖励分；打通 3 关获得胜利。

## 操作

| 按键 | 作用 |
| --- | --- |
| `↑` `↓` `←` `→` 或 `W` `A` `S` `D` | 移动坦克，朝向决定炮口方向 |
| `空格`（SPACE） | 发射炮弹，按住可连续射击 |
| `Enter` | 开始游戏 / 进入下一关 / 重新开始 |
| `P` | 暂停或继续 |
| `R` | 立即重新开始 |

进入游戏后先按 **Enter** 或 **空格** 开始。屏幕右侧会显示关卡、得分、剩余生命和剩余敌军数量。

## 在 IntelliJ IDEA 中运行

1. 用 IDEA 打开本项目的 `pom.xml`，等待 Maven 导入完成。
2. 打开 `src/main/java/com/example/tank/TankGame.java`。
3. 点击 `main` 方法左侧的绿色运行箭头，或按 `Shift+F10`。
4. 在弹出的“坦克大战”窗口中按 `Enter` 或 `空格` 开始游戏。

原来的最小入门示例 `src/main/java/com/example/Main.java` 仍然保留，可以单独运行。

## 命令行构建与运行

需要 JDK 21 和 Maven 3.9+：

```powershell
mvn clean package
java -jar target/hello-java-1.0-SNAPSHOT.jar
```

运行自动化测试：

```powershell
mvn test
```

## 项目结构

```text
HelloJava/
├── pom.xml                                      Maven 配置与可执行 JAR 入口
├── docs/screenshot.png                         游戏界面截图
├── src/main/java/com/example/Main.java          原 Java 21 入门示例
├── src/main/java/com/example/tank/
│   ├── TankGame.java                            Swing 窗口与程序入口
│   ├── GamePanel.java                           绘制、键盘输入、60 FPS 刷新
│   ├── GameWorld.java                           规则、AI、碰撞、关卡与敌人刷新
│   ├── Tank.java / Bullet.java / Explosion.java 游戏对象
│   ├── EnemyKind.java / Direction.java          敌人类型与方向
│   └── Terrain.java / GameState.java            地形与流程状态
└── src/test/java/com/example/tank/              JUnit 5 规则与渲染测试
```

## 环境

- JDK：Eclipse Temurin 21.0.13.1 LTS
- Maven：3.9.9（IntelliJ IDEA 自带）
- 测试：JUnit Jupiter 5.11.4
- 界面：Swing + Java2D，无第三方游戏库、无外部素材

## 在线仓库

本项目已托管到 GitHub：[PengPengShuai/HelloJava](https://github.com/PengPengShuai/HelloJava)。

后续修改可以直接提交并推送：

```powershell
git add .
git commit -m "描述本次修改"
git push
```
