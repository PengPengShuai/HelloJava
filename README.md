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

## 上传到 GitHub

先在 GitHub 上新建一个空的 `HelloJava` 仓库，然后在本目录执行：

```powershell
git config --global user.name "你的名字"
git config --global user.email "你的GitHub邮箱"
git add .
git commit -m "Initial commit"
git remote add origin https://github.com/<你的用户名>/HelloJava.git
git push -u origin main
```
