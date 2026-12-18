# 软件工程实训任务一 报告

> 工程：World of Zuul（`java-wutpractice`）  
> 本部分：样例工程的代码结构、部件组成与 UML 类图

## 1 代码结构

工程为单模块、单包的纯 Java 项目，6 个类全部位于 `cn.edu.whut.sept.zuul` 包，无第三方依赖。

```text
src/cn/edu/whut/sept/zuul/
├── Main.java          程序入口
├── Game.java          游戏控制
├── Parser.java        输入解析
├── CommandWords.java  合法命令词表
├── Command.java       命令数据对象
└── Room.java          房间模型
```

各类的职责与关键成员：

| 类 | 职责 | 关键成员 |
| --- | --- | --- |
| `Main` | 创建 `Game` 并启动游戏 | `main` |
| `Game` | 构建地图、运行主循环、分派命令、维护当前房间 | `parser`、`currentRoom` |
| `Parser` | 读取一行输入，切分为至多两个单词，生成 `Command` | `commands`、`reader` |
| `CommandWords` | 保存合法命令词，判断单词是否为命令词 | `validCommands` |
| `Command` | 保存命令词与参数，不执行命令 | `commandWord`、`secondWord` |
| `Room` | 保存房间描述与出口表 | `description`、`exits` |

调用关系：`Main` 创建 `Game`；`Game` 持有 `Parser` 和当前 `Room`；`Parser` 持有 `CommandWords`，并创建 `Command`；`Room` 通过 `exits` 引用其他 `Room`。

## 2 部件组成

按职责划分为 4 个部件：

| 部件 | 类 | 职责 |
| --- | --- | --- |
| 入口 | `Main` | 创建 `Game`，调用 `play()` |
| 控制 | `Game` | 建图、主循环、命令分派、输出 |
| 解析 | `Parser`、`CommandWords`、`Command` | 输入 → 切词 → 校验 → 命令对象 |
| 模型 | `Room` | 房间描述与出口，房间之间通过 `exits` 相互引用 |

解析部件内部有明确分工：`Parser` 负责读取与切词，`CommandWords` 负责命令词合法性，`Command` 只承载解析结果。

一次命令的处理流程为：`Parser` 读取并切词 → `CommandWords` 校验命令词 → `Parser` 封装 `Command` → `Game` 分派 → `Game` 更新 `currentRoom` 或输出提示。

## 3 UML 类图

```mermaid
classDiagram
    class Main {
        +main(String[] args) void
    }

    class Game {
        -Parser parser
        -Room currentRoom
        +Game()
        +play() void
        -createRooms() void
        -printWelcome() void
        -processCommand(Command command) boolean
        -printHelp() void
        -goRoom(Command command) void
        -quit(Command command) boolean
    }

    class Parser {
        -CommandWords commands
        -Scanner reader
        +Parser()
        +getCommand() Command
        +showCommands() void
    }

    class CommandWords {
        -String[] validCommands
        +CommandWords()
        +isCommand(String aString) boolean
        +showAll() void
    }

    class Command {
        -String commandWord
        -String secondWord
        +Command(String firstWord, String secondWord)
        +getCommandWord() String
        +getSecondWord() String
        +isUnknown() boolean
        +hasSecondWord() boolean
    }

    class Room {
        -String description
        -HashMap~String,Room~ exits
        +Room(String description)
        +setExit(String direction, Room neighbor) void
        +getExit(String direction) Room
        +getShortDescription() String
        +getLongDescription() String
        -getExitString() String
    }

    Main ..> Game : 创建并启动
    Game "1" --> "1" Parser : 持有
    Game "1" --> "1" Room : currentRoom
    Parser "1" --> "1" CommandWords : 持有
    Parser ..> Command : 创建
    Game ..> Command : 处理
    Room --> Room : exits
```

图中 `-->` 表示关联（持有），`..>` 表示依赖（创建或使用）。`Game` 与 `Room` 是关联而非组合：`currentRoom` 只是引用，房间对象同时被 `Room.exits` 引用。