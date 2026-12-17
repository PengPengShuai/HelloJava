# HelloJava

一个最小的 Java 21 Maven 示例项目，使用 JDK 21 编译和运行。

## 在 IntelliJ IDEA 中运行

1. 在 IDEA 中选择 **文件 → 打开**，选中本项目的 `pom.xml`，然后选择作为项目打开。
2. 等待 Maven 导入和索引完成。
3. 打开 `src/main/java/com/example/Main.java`，点击 `main` 方法左侧的绿色运行按钮，或按 `Shift+F10`。
4. 控制台应输出：

   ```text
   Hello, Java 21!
   Java version: 21
   ```

## 项目结构

```text
HelloJava/
├── pom.xml                              Maven 项目配置
├── src/main/java/com/example/Main.java  程序入口
├── .gitignore                           忽略构建产物和 IDEA 本地配置
└── README.md                            项目说明
```

## 环境

- JDK：Eclipse Temurin 21.0.13.1 LTS
- Maven：3.9.9（IntelliJ IDEA 自带）

## 在线仓库

本项目已托管到 GitHub：[PengPengShuai/HelloJava](https://github.com/PengPengShuai/HelloJava)。

后续修改可以直接提交并推送：

```powershell
git add .
git commit -m "描述本次修改"
git push
```
