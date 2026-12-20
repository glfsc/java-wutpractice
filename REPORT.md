# 软件工程实训 报告

## 任务一

### 1 代码结构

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

### 2 部件组成

按职责划分为 4 个部件：

| 部件 | 类 | 职责 |
| --- | --- | --- |
| 入口 | `Main` | 创建 `Game`，调用 `play()` |
| 控制 | `Game` | 建图、主循环、命令分派、输出 |
| 解析 | `Parser`、`CommandWords`、`Command` | 输入 → 切词 → 校验 → 命令对象 |
| 模型 | `Room` | 房间描述与出口，房间之间通过 `exits` 相互引用 |

解析部件内部有明确分工：`Parser` 负责读取与切词，`CommandWords` 负责命令词合法性，`Command` 只承载解析结果。

一次命令的处理流程为：`Parser` 读取并切词 → `CommandWords` 校验命令词 → `Parser` 封装 `Command` → `Game` 分派 → `Game` 更新 `currentRoom` 或输出提示。

### 3 UML 类图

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

## 任务二：功能改进

### 1、设计改进：命令注册表与可扩展的命令分派

#### 1.1 问题分析

改进前的 `processCommand()` 用 if/else 链按命令词分派：

```java
if (commandWord.equals("help")) {
    printHelp();
}
else if (commandWord.equals("go")) {
    goRoom(command);
}
else if (commandWord.equals("quit")) {
    wantToQuit = quit(command);
}
```

存在以下问题：

1. **违反开闭原则**：新增命令必须修改 `processCommand()` 这个已有方法，每加一条命令就多一个分支；方法会随命令数量线性膨胀。
2. **职责过重（SRP）**：`Game` 同时负责游戏状态、主循环、命令分派和命令实现；`CommandWords` 同时承担“合法性判断”和“help 输出”两项职责。
3. **命令清单多源**：新增命令要同时改 `processCommand()` 的分支和 `CommandWords.validCommands` 数组，漏改任何一处都会造成“命令能执行但 help 不显示”或相反的不一致。
4. **`switch` 不是本质改进**：它只是把 if/else 换成等价写法，分派仍然集中在同一个方法里，新增命令仍要修改该方法，开闭原则问题没有解决。

#### 1.2 改进思路

采用“**命令处理器 + 注册表**”代替条件分派：

- 定义函数式接口 `CommandHandler`，约定一条命令的执行契约；
- 在 `Game` 中用 `Map<String, CommandHandler>` 保存“命令词 → 处理器”的映射，启动时一次性注册；
- `processCommand()` 只做“查表 + 调用”，不再认识任何具体命令；
- `Parser` 通过构造器接收注册表的 key 集合，合法性判断与 help 输出共用同一数据源；
- 删除 `CommandWords`，消除重复的命令清单。

这样，新增命令从“修改分派方法 + 修改命令词数组 + 增加实现”变为“增加实现 + 注册一行”，分派方法保持稳定。

选择函数式接口 + lambda 而不是“一条命令一个类”，是因为当前命令数量少、实现短，lambda 方案的改动面和代码量更小；同时接口保留了“后续把 lambda 提取成独立类”的演进路径。

#### 1.3 实现内容

##### 1.3.1 新增 `CommandHandler`

```java
@FunctionalInterface
public interface CommandHandler
{
    boolean execute(Command command, Game game);
}
```

返回 `boolean`：`quit` 返回 `true` 结束主循环，其余命令返回 `false`。

##### 1.3.2 `Game` 中的注册表与注册

```java
private final Map<String, CommandHandler> handlers = new LinkedHashMap<>();

private void registerCommands()
{
    handlers.put("go", (command, game) -> {
        goRoom(command);
        return false;
    });
    handlers.put("quit", (command, game) -> quit(command));
    handlers.put("help", (command, game) -> {
        printHelp();
        return false;
    });
}
```

- `LinkedHashMap` 保证迭代顺序与注册顺序一致，`help` 输出保持原来的 `go  quit  help`；
- 注册发生在 `Game` 构造时，只创建处理器对象，不执行命令；
- lambda 直接复用原有的 `goRoom()`、`quit()`、`printHelp()`，命令行为不变。

##### 1.3.3 `processCommand()` 查表分派

```java
private boolean processCommand(Command command)
{
    if(command.isUnknown()) {
        System.out.println("I don't know what you mean...");
        return false;
    }

    CommandHandler handler = handlers.get(command.getCommandWord());
    return handler.execute(command, this);
}
```

原来的 if/else 链被“一次哈希查找 + 一次接口调用”取代，方法长度不再随命令数量增长。

##### 1.3.4 `Parser` 使用注册表的 key 集合

```java
public Parser(Set<String> commandWords)
{
    this.commandWords = commandWords;
    reader = new Scanner(System.in);
}

private boolean isCommand(String word)
{
    return word != null && commandWords.contains(word);
}
```

`Game` 构造 `Parser` 时传入 `handlers.keySet()`。keySet 是 Map 的活视图，因此注册表就是合法命令词的唯一来源；`help` 的 `showCommands()` 也遍历这个集合。

##### 1.3.5 删除 `CommandWords`

`CommandWords` 的 `isCommand()` 和 `showAll()` 分别被 `Parser.isCommand()` 与 `Parser.showCommands()` 取代，删除后工程结构为 5 个类 + 1 个接口：

```text
Main、Game、Parser、Command、Room + CommandHandler（接口）
```

改进后的类关系：

```mermaid
classDiagram
    class Game {
        -Parser parser
        -Room currentRoom
        -Map~String,CommandHandler~ handlers
        +Game()
        +play() void
        -registerCommands() void
        -processCommand(Command) boolean
    }
    class CommandHandler {
        <<interface>>
        +execute(Command, Game) boolean
    }
    class Parser {
        -Set~String~ commandWords
        +Parser(Set~String~)
        +getCommand() Command
        +showCommands() void
    }
    class Command
    class Room

    Game --> Parser : 持有
    Game --> Room : currentRoom
    Game o-- CommandHandler : 注册/查表
    Parser ..> Command : 创建
    Game ..> Command : 处理
    Room --> Room : exits
```

#### 1.4 测试用例

改进只改变命令的分派方式，不改变游戏的外部行为，因此测试重点是确认三件事：注册表中的命令仍能正确执行、非法输入仍得到原有提示、`Parser` 的合法性判断与 `help` 输出确实同源。测试代码位于 `test/cn/edu/whut/sept/zuul/CommandDispatchTest.java`，为保持工程“无第三方依赖”，没有引入 JUnit，而是用一个 `main` 方法执行断言，全部通过时退出码为 0。

运行方式：

```bash
javac -encoding UTF-8 -d out/test \
      src/cn/edu/whut/sept/zuul/*.java \
      test/cn/edu/whut/sept/zuul/CommandDispatchTest.java
java -cp out/test cn.edu.whut.sept.zuul.CommandDispatchTest
```

测试分为三层：

- **解析层（T01–T05）**：直接测试 `Parser` 的命令词校验、切词与空输入处理；其中 T05 先向命令集合加入新词再解析，验证 `Parser` 持有的是注册表的活视图而非副本。
- **模型层（T06）**：测试 `Room` 的出口登记、查询与描述输出，确认重构未影响房间模型。
- **分派回归（T07–T13）**：通过重定向标准输入/输出，用脚本驱动 `Game.play()` 走完整主循环，真实经过 `handlers` 查表和处理器调用，覆盖 `go`、`help`、`quit` 与未知命令。核心驱动代码如下：

```java
private static String runSession(String input)
{
    InputStream originalIn = System.in;
    PrintStream originalOut = System.out;
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    try {
        System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        new Game().play();
    }
    finally {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }
    return buffer.toString(StandardCharsets.UTF_8);
}
```

这样无需把 `Game` 的私有方法暴露给测试，测试仍然只依赖公开入口，属于黑盒回归。

| 编号 | 测试项 | 输入 / 前置条件 | 预期结果 | 结果 |
| --- | --- | --- | --- | --- |
| T01 | `Parser` 接受注册命令词 | 命令集 `{go, quit, help}`，输入 `go east` | `commandWord=go`、`secondWord=east`、`isUnknown=false` | 通过 |
| T02 | `Parser` 拒绝未注册命令词 | 同上，输入 `dance` | `isUnknown=true`、`commandWord=null` | 通过 |
| T03 | `Parser` 只保留前两个单词 | 输入 `go east north` | `secondWord=east`，`north` 被忽略 | 通过 |
| T04 | `Parser` 处理空行 | 输入空行 | `isUnknown=true` | 通过 |
| T05 | `Parser` 共享注册表活视图 | 空集合；输入 `look`，向集合加入 `look` 后再输入 `look` | 第一次未知，第二次 `commandWord=look` | 通过 |
| T06 | `Room` 登记并查询出口 | `outside.setExit("east", theater)` | `getExit("east")==theater`、`getExit("west")==null`，长描述含 `Exits: east` | 通过 |
| T07 | `go` 命中出口 | 会话输入 `go east`、`quit` | 输出 `in a lecture theater` 与 `Exits: west` | 通过 |
| T08 | `go` 缺少方向 | 会话输入 `go`、`quit` | 输出 `Go where?` | 通过 |
| T09 | `go` 指向不存在的出口 | 会话输入 `go north`、`quit` | 输出 `There is no door!` | 通过 |
| T10 | 未知命令分派 | 会话输入 `dance`、`quit` | 输出 `I don't know what you mean...` | 通过 |
| T11 | `help` 输出注册顺序 | 会话输入 `help`、`quit` | 输出 `go  quit  help`（`LinkedHashMap` 注册顺序） | 通过 |
| T12 | `quit` 带多余参数 | 会话输入 `quit now`、`quit` | 先输出 `Quit what?` 且游戏继续，第二次 `quit` 才输出 `Good bye.` | 通过 |
| T13 | `quit` 正常退出 | 会话输入 `quit` | 主循环结束并输出 `Good bye.`，不出现 `Quit what?` | 通过 |

实际运行结果：

```text
[PASS] T01 Parser 接受注册表内的命令词
[PASS] T02 Parser 拒绝未注册的命令词
...
[PASS] T13 quit 无参数时结束主循环

Tests run: 13, passed: 13, failed: 0
```

13 条用例全部通过（13/13，失败 0 条）。测试结论：

1. 重构前后外部行为一致：`go`、`help`、`quit` 的正常与异常路径输出均与改进前相同；
2. `Parser` 的命令词集合确实是 `handlers.keySet()` 的活视图（T05），合法性判断与 `help` 输出不会出现两套清单；
3. `help` 的命令词顺序由 `LinkedHashMap` 保证（T11），仍为 `go  quit  help`；
4. 新增命令时，只要在 `registerCommands()` 中注册，就会同时获得“可解析、可执行、可显示”三项能力，符合 1.2 的改进目标。

### 2、健壮性改进：标准输入结束时的优雅退出

#### 2.1 问题分析

`Game.play()` 的主循环直接调用 `Parser.getCommand()`，后者通过 `Scanner.nextLine()` 读取标准输入。当标准输入在读取前结束——例如以管道方式运行且输入耗尽，或在终端按 Ctrl+D（Windows 下为 Ctrl+Z）——`nextLine()` 会抛出 `NoSuchElementException`。该异常没有在游戏层处理，会沿 `Parser.getCommand()` → `Game.play()` → `Main.main()` 传播，JVM 打印异常栈并以退出码 1 结束。

复现命令：

```bash
java -cp out cn.edu.whut.sept.zuul.Main < /dev/null
```

改进前的输出：

```text
> Exception in thread "main" java.util.NoSuchElementException: No line found
	at java.base/java.util.Scanner.nextLine(Scanner.java:1677)
	at cn.edu.whut.sept.zuul.Parser.getCommand(Parser.java:48)
	at cn.edu.whut.sept.zuul.Game.play(Game.java:96)
	at cn.edu.whut.sept.zuul.Main.main(Main.java:24)
```

存在以下问题：

1. **把正常终止当成程序错误**：输入流结束是控制台程序和管道输入的正常终止方式，不应以未捕获异常收场。
2. **退出体验不一致**：玩家输入 `quit` 时会看到告别语，而输入结束却只看到异常栈。
3. **退出码错误**：进程以 1 退出，脚本、CI 或批处理会把它误判为执行失败。

#### 2.2 改进思路

把“报告输入结束”和“决定如何退出”分开处理：

- `Parser` 保持原有契约：读不到输入就抛出 `NoSuchElementException`，不把 EOF 解释成某条游戏命令；
- `Game.play()` 作为策略层捕获该异常，输出换行后跳出主循环，复用已有的告别输出；
- 不把 EOF 伪装成 `Command("quit", null)`，否则会绕过 `quit` 的参数校验，也会混淆“玩家主动退出”和“输入结束”两种语义。

这样，底层解析器仍然只负责“读取与报告”，退出策略集中在 `Game`，职责边界清晰。

#### 2.3 实现内容

`Game` 增加 `NoSuchElementException` 导入，并调整 `play()` 的主循环：

```java
boolean finished = false;
while (! finished) {
    Command command;
    try {
        command = parser.getCommand();
    }
    catch (NoSuchElementException e) {
        // 标准输入已结束（如管道输入耗尽），按正常退出处理。
        System.out.println();
        break;
    }
    finished = processCommand(command);
}
System.out.println("Thank you for playing.  Good bye.");
```

- `try` 只包住 `parser.getCommand()`，不会吞掉命令处理器执行期间的异常；
- 捕获后先输出换行，避免告别语接在 `> ` 提示符后面；
- `break` 跳出循环后仍执行原有的告别输出，正常 `quit` 与 EOF 共用同一条退出路径；
- `Parser` 的行为不变，只把 `@throws` 说明改为“调用方（如 `Game.play()`）应捕获该异常并按退出处理”。

`play()` 的 Javadoc 同步补充：标准输入在读取命令前结束时，按正常退出处理并返回，不向调用者抛出异常。

#### 2.4 测试用例

新增 `test/cn/edu/whut/sept/zuul/InputEofTest.java`，分别验证“游戏层优雅退出”和“解析层仍按契约报告 EOF”：

| 编号 | 测试项 | 输入 / 前置条件 | 预期结果 | 结果 |
| --- | --- | --- | --- | --- |
| T14 | 输入结束时游戏正常退出 | 空标准输入，调用 `Game.play()` | 正常返回，输出 `Thank you for playing.  Good bye.`，输出中不含 `Exception` | 通过 |
| T15 | `Parser` 仍按契约报告 EOF | 空标准输入，调用 `Parser.getCommand()` | 抛出 `NoSuchElementException` | 通过 |

运行方式：

```bash
javac -encoding UTF-8 -d out/test \
      src/cn/edu/whut/sept/zuul/*.java \
      test/cn/edu/whut/sept/zuul/InputEofTest.java
java -cp out/test cn.edu.whut.sept.zuul.InputEofTest
```

实际运行结果：

```text
[PASS] T14 输入结束时 Game.play() 正常退出
[PASS] T15 Parser 在输入结束时仍抛出 NoSuchElementException

Tests run: 2, passed: 2, failed: 0
```

端到端验证：

```bash
java -cp out/test cn.edu.whut.sept.zuul.Main < /dev/null
echo $?
```

输出末尾为：

```text
>
Thank you for playing.  Good bye.
```

退出码为 `0`，不再出现异常栈；回归运行 `CommandDispatchTest` 仍为 13/13 通过。

测试结论：

1. 输入结束已从“未捕获异常”变为“正常退出路径”，告别语与退出码均符合预期；
2. `Parser` 的契约没有被削弱，EOF 仍由解析层报告，退出策略集中在 `Game`；
3. 正常 `quit` 路径未受影响，T13 回归通过。

## 任务三：功能扩充

任务二完成命令注册表重构与标准输入结束处理改进后，本任务在功能分支 `feature/task3-expansion` 上继续扩充游戏功能。四项扩充按“实现—测试—验收—提交”的顺序分步完成，每项功能独立提交，并同步更新本报告。

### 1、随机初始房间

#### 1.1 需求分析

改进前，`Game.createRooms()` 的最后一行固定为 `currentRoom = outside;`，无论玩家开局多少次，都从“大学正门外”开始。这样每次游戏的起点完全相同，探索路线固定，降低了重玩价值。

本次扩充要求：玩家开始新游戏时，从全部房间中随机分配一个作为初始房间，而不是固定进入 `outside`。同时，随机行为不能破坏已有测试的可重复性——移动类命令的回归用例仍需要一个确定的起点。

#### 1.2 设计思路

把“随机数来源”从 `Game` 内部的具体实现中抽离出来：

- `Game` 持有一个 `Random` 字段，构造时由调用方提供；
- 无参构造器 `Game()` 使用 `new Random()`，保持原有调用方式不变；
- 新增 `Game(Random random)` 构造器作为测试注入点，测试传入固定行为的随机数源，即可让开局房间可预测；
- `createRooms()` 把五个房间按固定顺序登记到 `List<Room>`，再用 `random.nextInt(rooms.size())` 选取下标；
- 新增 `getCurrentRoom()` 公开当前房间，供测试以及后续图形界面读取状态。

这样，随机策略集中在“选择下标”一处，房间创建与连接逻辑不变；测试也不再依赖真实随机数，避免偶发失败。

#### 1.3 实现内容

`Game` 新增字段与构造器：

```java
/** 随机数源，用于分配初始房间；可由测试注入固定序列. */
private final Random random;
/** 全部房间，建图时按固定顺序登记，供随机选择初始房间. */
private final List<Room> rooms = new ArrayList<>();

public Game()
{
    this(new Random());
}

public Game(Random random)
{
    this.random = random;
    createRooms();
    registerCommands();
    parser = new Parser(handlers.keySet());
}
```

`createRooms()` 在完成房间创建与出口连接后，登记房间并随机选择起点：

```java
rooms.add(outside);
rooms.add(theater);
rooms.add(pub);
rooms.add(lab);
rooms.add(office);
currentRoom = rooms.get(random.nextInt(rooms.size()));
```

`printWelcome()` 原本就输出 `currentRoom.getLongDescription()`，因此欢迎信息会自动显示随机选中的房间，无需额外修改。

测试侧新增 `FixedRoomRandom`，其 `nextInt(int bound)` 始终返回构造时指定的下标。原有 `CommandDispatchTest.runSession()` 改为 `new Game(new FixedRoomRandom(0))`，使 T07–T13 仍从 `outside` 开始，保持回归断言稳定。新增测试文件 `RandomStartTest.java`，覆盖三个用例。

#### 1.4 测试用例

运行方式（在工程根目录下执行）：

```bash
javac -encoding UTF-8 -d out/test \
      src/cn/edu/whut/sept/zuul/*.java \
      test/cn/edu/whut/sept/zuul/*.java
java -cp out/test cn.edu.whut.sept.zuul.RandomStartTest
```

| 编号 | 测试项 | 输入 / 前置条件 | 预期结果 | 结果 |
| --- | --- | --- | --- | --- |
| T16 | 固定索引 0 时从 outside 开始 | `new Game(new FixedRoomRandom(0))` | 当前房间描述为 `outside the main entrance of the university` | 通过 |
| T17 | 固定索引 4 时从 office 开始 | `new Game(new FixedRoomRandom(4))` | 当前房间描述为 `in the computing admin office` | 通过 |
| T18 | 默认随机开局落在已知房间 | `new Game()` | 当前房间描述属于五个已知房间之一 | 通过 |

实际运行结果：

```text
[PASS] T16 固定索引 0 时从 outside 开始
[PASS] T17 固定索引 4 时从 office 开始
[PASS] T18 默认随机开局落在五个已知房间之一

Tests run: 3, passed: 3, failed: 0
```

回归运行 `CommandDispatchTest`（13/13）与 `InputEofTest`（2/2）全部通过。另以默认构造器连续启动游戏 6 次，开局房间分别出现 `in the campus pub`、`in a lecture theater`、`in the computing admin office` 等不同结果，确认随机分配生效。

测试结论：

1. 初始房间已由固定 `outside` 改为从五个房间中随机选择；
2. 通过注入 `FixedRoomRandom`，随机行为在测试中完全可重复，T07–T13 的既有断言无需改变语义；
3. `Game()` 的原有调用方式保持兼容，控制台入口 `Main` 无需修改。

### 2、back 命令

#### 2.1 需求分析

`go` 命令只能向出口方向前进，玩家一旦走错或想重新查看上一个房间，只能绕路返回。任务要求新增 `back` 命令：输入后进入上一个走过的房间。为了支持连续回退，不能只保存一个 `previousRoom`，而应保存一条完整的移动历史。

#### 2.2 设计思路

在 `Game` 中使用双端队列 `Deque<Room>` 作为房间历史栈：

- 每次 `go` 成功进入新房间前，把“离开的房间”压入栈顶；
- `back` 从栈顶弹出一个房间并进入，实现“回到上一个房间”；
- 连续使用 `back` 会按相反顺序逐层回退，直到历史栈为空；
- 历史为空时输出 `You are at the start of your journey.`，不改变当前房间；
- `back` 不接受额外参数，输入 `back xxx` 时输出 `Back what?`，与 `quit now` 的参数校验风格保持一致。

把历史记录放在 `Game` 而不是 `Room` 中，是因为“走过哪些房间”属于一次游戏会话的状态，而不是房间自身的属性。

#### 2.3 实现内容

`Game` 新增历史栈字段：

```java
/** 玩家走过的房间历史，栈顶为上一个房间，用于 back 命令逐层回退. */
private final Deque<Room> roomHistory = new ArrayDeque<>();
```

注册 `back` 命令，注册位置紧跟 `go`，使 `help` 输出为 `go  back  quit  help`：

```java
handlers.put("back", (command, game) -> {
    goBack(command);
    return false;
});
```

`goRoom()` 在成功移动前压栈：

```java
else {
    // 记录离开的房间，供 back 命令回退。
    roomHistory.push(currentRoom);
    currentRoom = nextRoom;
    System.out.println(currentRoom.getLongDescription());
}
```

`goBack()` 完成回退与边界处理：

```java
private void goBack(Command command)
{
    if (command.hasSecondWord()) {
        System.out.println("Back what?");
        return;
    }

    if (roomHistory.isEmpty()) {
        System.out.println("You are at the start of your journey.");
        return;
    }

    currentRoom = roomHistory.pop();
    System.out.println(currentRoom.getLongDescription());
}
```

新增测试工具 `GameSessionRunner`，统一用脚本化标准输入驱动 `Game.play()` 并捕获输出，默认从 `outside` 开始；`BackCommandTest` 基于它编写三个用例。原有 T11 的 `help` 期望同步改为 `go  back  quit  help`。

#### 2.4 测试用例

运行方式（在工程根目录下执行）：

```bash
javac -encoding UTF-8 -d out/test \
      src/cn/edu/whut/sept/zuul/*.java \
      test/cn/edu/whut/sept/zuul/*.java
java -cp out/test cn.edu.whut.sept.zuul.BackCommandTest
```

| 编号 | 测试项 | 输入 / 前置条件 | 预期结果 | 结果 |
| --- | --- | --- | --- | --- |
| T19 | `go` 之后 `back` 回到上一房间 | 会话输入 `go east`、`back`、`quit` | 先进入剧场，随后重新输出 outside 描述，不出现起点提示 | 通过 |
| T20 | 起点直接 `back` 给出提示 | 会话输入 `back`、`quit` | 输出 `You are at the start of your journey.` | 通过 |
| T21 | 连续 `back` 逐层回退 | 路线 outside → theater → outside → lab，再连续 4 次 `back` | 依次回到 outside、theater、outside，最后输出起点提示 | 通过 |

实际运行结果：

```text
[PASS] T19 go 之后 back 回到上一房间
[PASS] T20 起点直接 back 给出提示
[PASS] T21 连续 back 逐层回退直到起点

Tests run: 3, passed: 3, failed: 0
```

回归运行 `CommandDispatchTest`（13/13，含更新后的 T11）、`RandomStartTest`（3/3）、`InputEofTest`（2/2）全部通过。

控制台演示（随机从 campus pub 开局）：

```text
You are in the campus pub.
Exits: east
> You are outside the main entrance of the university.
Exits: east south west
> You are in the campus pub.
Exits: east
> Thank you for playing.  Good bye.
```

测试结论：

1. `go` 成功移动会把旧房间压栈，`back` 能回到上一房间；
2. 历史栈支持连续回退，且回退顺序与移动顺序相反；
3. 历史为空与带参数两种异常路径都有明确提示，不会破坏当前游戏状态；
4. `back` 已加入命令注册表，`help` 能自动列出，无需维护第二份命令清单。

### 3、whereami 命令

#### 3.1 需求分析

文本冒险游戏只有房间描述和出口方向，玩家走几个房间后很容易失去方位感。任务要求新增 `whereami` 命令：显示已经探索过的房间结构，并标注玩家当前所在的房间。现阶段先给出文本地图效果，后续由 React 图形界面中的可交互地图替代。

#### 3.2 设计思路

把“房间模型”“地图布局”“地图渲染”三件事分开：

- `Room` 增加简短名称（`Outside`、`Theater`、`Pub`、`Lab`、`Office`），完整描述保持不变；地图标签比完整描述短，才能放进固定宽度的房间框。
- 新增 `GameMap`，负责：
  - 登记每个房间在网格中的坐标；
  - 只挑选出已探索房间及其之间的连接；
  - 用字符网格绘制 `+---+` 房间框、`---`/`|` 连接线和当前房间的 `*` 标记；
  - 同时提供 `visibleNodes()` / `visibleEdges()` 结构化数据，供图形界面复用同一套探索与布局规则。
- `Game` 维护 `Set<Room> visited`，在开局、`go` 成功移动、`back` 回退时把房间加入集合。
- 地图布局固定为：Outside 居中，Pub 在西侧，Theater 在东侧，Lab 在南侧，Office 在 Lab 东侧。每个相邻关系都落在实际出口方向上，玩家从地图上看到的相邻方向就是可用方向，避免“按图上的位置点方向却提示没有门”。

这样，文本地图与后续图形地图共享“哪些房间可见、哪些连接可见”的数据，不会出现两套探索逻辑。

#### 3.3 实现内容

`Room` 增加短名与出口只读视图：

```java
private final String name;

public Room(String name, String description)
{
    this.name = name;
    this.description = description;
    exits = new HashMap<>();
}

public String getName()
{
    return name;
}

public Map<String, Room> getExits()
{
    return Collections.unmodifiableMap(exits);
}
```

`Game.createRooms()` 创建带短名的房间，并登记地图布局：

```java
outside = new Room("Outside", "outside the main entrance of the university");
theater = new Room("Theater", "in a lecture theater");
pub = new Room("Pub", "in the campus pub");
lab = new Room("Lab", "in a computing lab");
office = new Room("Office", "in the computing admin office");
...
map.place(outside, 1, 1);
map.place(pub, 0, 1);
map.place(theater, 2, 1);
map.place(lab, 1, 2);
map.place(office, 2, 2);

visited.clear();
visited.add(currentRoom);
```

`goRoom()` 与 `goBack()` 在改变当前房间后更新探索集合：

```java
currentRoom = nextRoom;
visited.add(currentRoom);
```

注册 `whereami` 命令：

```java
handlers.put("whereami", (command, game) -> {
    System.out.println(map.render(visited, currentRoom));
    return false;
});
```

`GameMap.render()` 的核心步骤：

1. 从全部布局节点中筛出 `visited` 中的房间，得到可见节点；
2. 遍历可见房间的出口，只保留目标也已探索的连接，并按无向边去重；
3. 以可见节点的最小/最大行列确定画布范围，逐格绘制房间框与连接线；
4. 当前房间的名称右侧写入 `*`；
5. 去掉行尾空格和画布首尾空行后输出。

输出示例（从 outside 向东进入 theater 后执行 `whereami`）：

```text
Explored 2/5 rooms.  (* = you are here)

+---------------+    +---------------+
|  Outside      |----|  Theater    * |
+---------------+    +---------------+
```

未探索的 Pub、Lab、Office 不会出现在地图中；之后探索到新房间时，框和连接线会逐步补全。Theater 位于 Outside 的东侧，因此玩家在 Outside 点击“东”即可进入；其余相邻关系同样与方向按钮一一对应。早期版本曾把 Theater 画在 Outside 的北侧，而实际出口是 `east`，玩家按地图的视觉方向点击会得到 `There is no door!`；本次布局修正消除了这一“地图位置与实际出口不一致”的问题。

#### 3.4 测试用例

运行方式（在工程根目录下执行）：

```bash
javac -encoding UTF-8 -d out/test \
      src/cn/edu/whut/sept/zuul/*.java \
      test/cn/edu/whut/sept/zuul/*.java
java -cp out/test cn.edu.whut.sept.zuul.WhereAmITest
```

| 编号 | 测试项 | 输入 / 前置条件 | 预期结果 | 结果 |
| --- | --- | --- | --- | --- |
| T22 | 初始地图只显示当前房间 | 会话输入 `whereami`、`quit` | 输出 `Explored 1/5 rooms`，只有带 `*` 的 Outside，其他房间不出现 | 通过 |
| T23 | 移动后地图扩展并绘制连接 | 会话输入 `go east`、`whereami`、`quit` | 输出 `Explored 2/5 rooms`，Theater 带 `*`，Outside 无 `*`，两框之间出现横向连接 | 通过 |
| T24 | `back` 后当前标记更新且结构保留 | 会话输入 `go east`、`back`、`whereami`、`quit` | 仍为 `Explored 2/5 rooms`，Outside 带 `*`，Theater 保留且无 `*` | 通过 |
| T30 | 地图布局与出口方向一致 | 探索全部 5 个房间后遍历每个出口 | north/south/east/west 分别对应目标节点的上/下/右/左位置，另一轴坐标一致 | 通过 |

实际运行结果：

```text
[PASS] T22 初始 whereami 只显示当前房间
[PASS] T23 进入剧场后显示两间已探索房间与连接
[PASS] T24 back 后当前标记更新且结构保留

Tests run: 3, passed: 3, failed: 0
```

回归运行 `CommandDispatchTest`（13/13，含更新后的 T11）、`BackCommandTest`（3/3）、`RandomStartTest`（3/3）、`InputEofTest`（2/2）全部通过。

另新增 `MapLayoutTest`，运行 `java -cp out/test cn.edu.whut.sept.zuul.MapLayoutTest` 输出：

```text
[PASS] T30 每个出口方向与地图相对位置一致

Tests run: 1, passed: 1, failed: 0
```

T30 从 outside 走遍五个房间，遍历每个房间的全部出口，验证目标房间在地图上的相对位置与出口方向一致。它能直接捕获“Theater 实际出口是 east，却被画在 Outside 北侧”这一类问题。

测试结论：

1. `whereami` 能按探索进度显示房间数量和房间框；
2. 只有已探索房间及其连接会出现在地图中，未知房间不会提前泄露；
3. 当前房间标记会随 `go`、`back` 更新，已探索结构不会因回退而丢失；
4. `GameMap` 已同时提供结构化节点与边，后续 React 地图可以直接复用，不必重新实现探索规则；
5. 地图布局与出口方向一一对应，玩家按地图上看到的相邻方向点击即可走通。

### 4、React 图形界面

#### 4.1 需求与架构

文本命令已经支持随机开局、`back` 和 `whereami`，但所有交互仍集中在终端。本项扩充要求基于 React 实现一个基础图形界面，让玩家可以通过按钮和输入框完成同样的操作，并把 `whereami` 的文本地图升级为可交互的图形地图。

界面没有另写一套游戏逻辑，而是保持 Java 为唯一逻辑源：

```mermaid
flowchart LR
    U[浏览器<br/>React 组件] -->|GET /|WS[WebServer]
    U -->|POST /api/new|WS
    U -->|POST /api/command|WS
    WS -->|执行命令|G[Game]
    G -->|解析输入|P[Parser]
    G -->|房间与探索状态|M[GameMap]
    G -->|出口与描述|R[Room]
    WS -->|托管 gui/dist|U
```

- 后端新增 `WebServer`，使用 JDK 自带的 `com.sun.net.httpserver.HttpServer`，不增加第三方 Java 依赖；
- 前端位于 `gui/`，使用 Vite + React 18，开发时通过 Vite 代理访问 8080，生产构建后由 Java 服务器直接托管 `gui/dist`；
- 当前为单机单人会话，服务器保存一局游戏状态；所有 API 处理器串行访问该状态，避免并发请求交错修改房间。

#### 4.2 后端改造

##### 4.2.1 把游戏输出变为可捕获的流

`Game` 原来直接调用 `System.out.println()`，Web 请求无法取得命令输出。改进后增加一个可替换的输出流：

```java
private PrintStream out = System.out;
```

所有游戏文本改写为 `out.println(...)`。新增 `execute(String)`，在命令执行期间把 `out` 临时替换为内存缓冲区，执行结束后恢复：

```java
public synchronized String execute(String inputLine)
{
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    PrintStream original = out;
    out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    try {
        if (finished) {
            out.println("The game is over. Start a new game.");
        }
        else {
            processCommand(parser.parseLine(inputLine));
        }
    }
    finally {
        out = original;
    }
    return buffer.toString(StandardCharsets.UTF_8);
}
```

这样浏览器拿到的 `output` 与控制台版本完全同源，`go`、`back`、`whereami`、`help` 等命令不需要为 Web 再实现一遍。`Parser` 同时抽出 `parseLine(String)`，控制台的 `getCommand()` 与 Web 的 `execute()` 共用切词和命令词校验。

##### 4.2.2 Web API

`WebServer` 提供以下接口：

| 方法 | 路径 | 请求 | 响应 |
| --- | --- | --- | --- |
| `POST` | `/api/new` | 空请求体 | 新开一局，返回欢迎信息与初始状态 |
| `POST` | `/api/command` | 纯文本命令行，如 `go east` | 本次命令输出与最新状态 |
| `GET` | `/api/state` | 无 | 当前房间、出口、已探索地图 |
| `GET` | `/`、`/assets/*` | 无 | `gui/dist` 中的 React 构建产物 |

状态 JSON 包含：

- `output`：本次命令输出，换行等字符已转义；
- `done`：本局是否结束；
- `room`：当前房间名称、描述、排序后的出口及目标房间；
- `map`：`total`、`explored`、已探索节点 `nodes`（`id/name/x/y/current`）与连接 `edges`（`from/to/direction`）。

`map` 直接来自 `GameMap.visibleNodes()` / `visibleEdges()`，因此文本 `whereami` 与图形地图共享同一套“已探索”规则。静态资源处理对路径做 `normalize()` 并校验仍位于 `gui/dist` 下，防止目录穿越；`gui/dist` 未构建时返回明确的构建提示。

#### 4.3 前端实现

React 组件划分：

| 文件 | 职责 |
| --- | --- |
| `gui/src/App.jsx` | 会话状态、开始/命令流程、提示与错误处理 |
| `gui/src/components/MapView.jsx` | 已探索地图主视图、连接线、当前位置、开始按钮 |
| `gui/src/components/RoomCaption.jsx` | 当前房间名称与描述的浮层 |
| `gui/src/components/ControlDock.jsx` | 悬浮操作坞：四方向按钮、命令输入、返回/帮助、提示条 |
| `gui/src/api.js` | `/api/new`、`/api/command` 请求封装 |

界面采用“地图即主界面”的沉浸式布局：

1. **地图主视图**：已探索房间占据页面主体，节点位置与出口方向一致（Pub 在西、Theater 在东、Lab 在南、Office 在 Lab 东侧）；地图按可见节点的最小/最大行列动态铺满区域，SVG 绘制已探索连接，当前房间高亮并显示“你在这里”；
2. **开始节点**：新开一局时，当前节点显示“开始游戏”并带脉冲高亮；点击该节点后变为“你在这里”，操作坞同时启用，形成“进入迷宫”的交互；
3. **方向操作**：操作坞始终提供北、南、东、西四个方向按钮，按钮只显示方向，不显示目标房间名称；点击没有出口的方向时，房间不变并在提示条中显示 `There is no door!`；
4. **命令输入**：保留在操作坞中，支持任意命令，回车或点击“执行”提交；未知命令、缺少参数、`back` 到起点等情况都在提示条中反馈；
5. **提示条替代输出日志**：删除原输出日志面板，短提示与 `help` 文本显示在操作坞上方的可关闭提示条中；`whereami` 不再重复输出 ASCII 地图，而是提示“已在地图上标记当前位置”；
6. **新游戏**：位于右上角，重新调用 `/api/new`，随机分配初始房间并回到“开始游戏”状态；
7. **结束状态**：`done=true` 后禁用方向按钮、输入框和快捷按钮，提示条显示“本局已结束。点击右上角「新游戏」重新开始。”；
8. **响应式**：窄屏下操作坞改为上下布局；手机宽度隐藏房间说明浮层，避免遮挡地图开始节点。

开始状态（点击“开始游戏”前，操作坞禁用）：

![开始游戏状态](assets/gui-start.png)

探索状态（已探索 5/5 房间，当前位置 Pub）：

![沉浸式地图界面](assets/gui.png)

#### 4.4 构建与运行

生产模式（Java 服务器托管构建产物）：

```bash
cd gui
npm install
npm run build
cd ..

javac -encoding UTF-8 -d out/web src/cn/edu/whut/sept/zuul/*.java
java -cp out/web cn.edu.whut.sept.zuul.WebServer 8080
```

浏览器打开 `http://localhost:8080/`。

开发模式（Vite 热更新，API 代理到 8080）：

```bash
# 终端 1
java -cp out/web cn.edu.whut.sept.zuul.WebServer 8080

# 终端 2
cd gui
npm run dev
```

浏览器打开 `http://localhost:5173/`。

#### 4.5 测试与验收

新增 `WebApiTest.java`，在系统分配的空闲端口启动服务器，使用 `HttpURLConnection` 调用真实 HTTP 接口：

| 编号 | 测试项 | 请求 / 前置条件 | 预期结果 | 结果 |
| --- | --- | --- | --- | --- |
| T25 | 新游戏接口 | `POST /api/new` | 房间为 Outside，`explored=1`，`done=false` | 通过 |
| T26 | 移动后状态同步 | `POST /api/command`，正文 `go east` | 房间变为 Theater，地图包含 Outside 与 Theater | 通过 |
| T27 | 地图命令输出 | 正文 `whereami` | `output` 含 `Explored 2/5 rooms` | 通过 |
| T28 | 回退接口 | 正文 `back` | 房间回到 Outside，已探索数仍为 2 | 通过 |
| T29 | 未知命令、退出与结束后状态 | `dance`、`quit`、`go east` | 未知命令提示；`done=true`；结束后命令提示重新开始 | 通过 |

实际运行结果：

```text
[PASS] T25 /api/new 返回初始房间与 1 个地图节点
[PASS] T26 go east 后房间与地图同步更新
[PASS] T27 whereami 输出探索进度
[PASS] T28 back 返回上一房间
[PASS] T29 未知命令、quit 与结束后状态

Tests run: 5, passed: 5, failed: 0
```

浏览器手工验收（Java 服务器 + 生产构建）：

1. 打开页面自动新开一局，地图只显示当前起点，节点显示“开始游戏”，方向按钮、输入框和快捷按钮均禁用；点击节点后变为“你在这里”，操作坞启用；
2. 多次“新游戏”观察到 Pub、Lab、Office、Theater 等不同起点，状态均回到“开始游戏”；
3. 方向按钮只显示北/南/东/西，不显示目标房间；点击不存在出口的方向时，房间不变且提示条出现 `There is no door!`；
4. 点击有效方向后，地图新增房间节点与连接线，当前高亮移动到新房间，提示条清空；地图上相邻房间的视觉方向与实际出口一致（例如 Theater 显示在 Outside 东侧，点击“东”即可进入）；
5. 点击“返回上一房间”，当前标记回退，已探索结构保留；
6. 命令框输入 `go north` 后回车或点击“执行”，房间与地图同步更新；输入 `help` 时提示条显示命令列表；输入 `whereami` 时提示已在地图上标记；
7. 输入 `quit` 后状态变为“本局已结束”，所有游戏控件禁用，提示条给出重新开始说明；
8. 点击右上角“新游戏”，地图、提示和探索进度重置，回到“开始游戏”状态；
9. 页面中已不存在输出日志区域，所有反馈集中在可关闭的提示条中；在 390px 手机宽度下检查，方向/输入操作坞正常堆叠，房间说明浮层隐藏，不遮挡地图节点。

完整回归共 30 条用例：`CommandDispatchTest` 13/13、`InputEofTest` 2/2、`RandomStartTest` 3/3、`BackCommandTest` 3/3、`WhereAmITest` 3/3、`WebApiTest` 5/5、`MapLayoutTest` 1/1，全部通过。上述用例在 JDK 13 与 JDK 24 环境下均重新编译运行通过，覆盖课程环境常见的 Java 版本。

### 5、任务三小结

任务三在 `feature/task3-expansion` 分支上按功能分步实现，每项功能独立提交并同步更新本报告：

| 功能 | 主要改动 | 测试 |
| --- | --- | --- |
| 随机初始房间 | `Game` 注入 `Random`，从五个房间中随机选起点 | T16–T18 |
| `back` 命令 | `Deque<Room>` 历史栈，支持逐层回退 | T19–T21 |
| `whereami` 命令 | `GameMap` 网格布局、已探索集合、ASCII 地图与结构化节点/边 | T22–T24、T30 |
| React 图形界面 | 输出流捕获、`parseLine`、`WebServer` JSON API、地图主视图与悬浮操作坞 | T25–T29 |

四项扩充都没有改变原有命令的外部行为：T01–T15 全部回归通过；同时新增了可注入随机数、会话驱动、地图断言和 HTTP 集成测试等测试手段，使新功能可以独立验证。图形界面复用 Java 游戏逻辑与 `GameMap` 探索数据，没有形成第二套规则；后续继续扩展物品、玩家或网络多人模式时，只需在 `Game`/`GameMap` 上增加能力，再通过 `WebServer` 暴露即可。
