/**
 * 该类是“World-of-Zuul”应用程序的主类。
 * 《World of Zuul》是一款简单的文本冒险游戏。用户可以在一些房间组成的迷宫中探险。
 * 你们可以通过扩展该游戏的功能使它更有趣!.
 *
 * 如果想开始执行这个游戏，用户需要创建Game类的一个实例并调用“play”方法。
 *
 * Game类的实例将创建并初始化所有其他类:它创建所有房间，并将它们连接成迷宫；它创建解析器
 * 接收用户输入，并将用户输入转换成命令后开始运行游戏。
 *
 * @author  Michael Kölling and David J. Barnes
 * @version 1.0
 */
package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Set;

public class Game
{
    private Parser parser;
    private Room currentRoom;
    /** 游戏输出流；控制台默认使用标准输出，Web 请求期间临时替换为缓冲区. */
    private PrintStream out = System.out;
    /** 是否已经执行过结束命令. */
    private boolean finished;
    /** 随机数源，用于分配初始房间；可由测试注入固定序列. */
    private final Random random;
    /** 全部房间，建图时按固定顺序登记，供随机选择初始房间. */
    private final List<Room> rooms = new ArrayList<>();
    /** 玩家走过的房间历史，栈顶为上一个房间，用于 back 命令逐层回退. */
    private final Deque<Room> roomHistory = new ArrayDeque<>();
    /** 已探索房间集合，按首次进入顺序保存，供 whereami 渲染. */
    private final Set<Room> visited = new LinkedHashSet<>();
    /** 房间网格布局与文本地图渲染器. */
    private final GameMap map = new GameMap();
    /** 命令词到处理器的注册表，按注册顺序保存以保证 help 输出稳定. */
    private final Map<String, CommandHandler> handlers = new LinkedHashMap<>();

    /**
     * 创建游戏，使用系统随机数源分配初始房间.
     */
    public Game()
    {
        this(new Random());
    }

    /**
     * 创建游戏，并使用指定的随机数源分配初始房间.
     *
     * <p>该构造器是测试注入点：传入固定行为的 {@link Random} 即可让开局房间
     * 可预测，从而稳定地回归测试移动类命令。</p>
     *
     * @param random 随机数源
     */
    public Game(Random random)
    {
        this.random = random;
        createRooms();
        registerCommands();
        parser = new Parser(handlers.keySet());
    }

    /**
     * 注册全部合法命令及其处理器.
     * 注册顺序决定 help 命令输出的命令词顺序.
     */
    private void registerCommands()
    {
        handlers.put("go", (command, game) -> {
            goRoom(command);
            return false;
        });
        handlers.put("back", (command, game) -> {
            goBack(command);
            return false;
        });
        handlers.put("whereami", (command, game) -> {
            out.println(map.render(visited, currentRoom));
            return false;
        });
        handlers.put("quit", (command, game) -> quit(command));
        handlers.put("help", (command, game) -> {
            printHelp();
            return false;
        });
    }

    /**
     * 创建所有房间对象并连接其出口用以构建迷宫，然后随机选取初始房间.
     */
    private void createRooms()
    {
        Room outside, theater, pub, lab, office;

        rooms.clear();
        map.clear();

        // create the rooms
        outside = new Room("Outside", "outside the main entrance of the university");
        theater = new Room("Theater", "in a lecture theater");
        pub = new Room("Pub", "in the campus pub");
        lab = new Room("Lab", "in a computing lab");
        office = new Room("Office", "in the computing admin office");

        // initialise room exits
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);

        pub.setExit("east", outside);

        lab.setExit("north", outside);
        lab.setExit("east", office);

        office.setExit("west", lab);

        // 登记全部房间后随机分配开局房间，不再固定从 outside 开始。
        rooms.add(outside);
        rooms.add(theater);
        rooms.add(pub);
        rooms.add(lab);
        rooms.add(office);
        currentRoom = rooms.get(random.nextInt(rooms.size()));

        // 登记地图布局：Pub 在西、Theater 在东、Lab 在南、Office 在 Lab 东侧。
        // 每个相邻关系都落在实际出口方向上，玩家按地图方向点击即可走通。
        map.place(outside, 1, 1);
        map.place(pub, 0, 1);
        map.place(theater, 2, 1);
        map.place(lab, 1, 2);
        map.place(office, 2, 2);

        visited.clear();
        visited.add(currentRoom);
    }

    /**
     * 返回玩家当前所在的房间.
     *
     * @return 当前房间
     */
    public Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 返回本局已探索的房间集合.
     *
     * @return 按首次进入顺序排列的只读房间集合
     */
    public Set<Room> getVisitedRooms()
    {
        return Collections.unmodifiableSet(visited);
    }

    /**
     * 返回房间网格布局与地图渲染器.
     *
     * @return 游戏地图
     */
    public GameMap getMap()
    {
        return map;
    }

    /**
     * 游戏主控循环，直到用户输入退出命令或标准输入结束.
     *
     * <p>标准输入在读取命令前结束（例如管道输入耗尽）时，按正常退出处理，
     * 输出告别语后返回，不向调用者抛出异常。</p>
     */
    public void play()
    {
        printWelcome();

        // Enter the main command loop.  Here we repeatedly read commands and
        // execute them until the game is over.

        finished = false;
        while (!finished) {
            Command command;
            try {
                command = parser.getCommand();
            }
            catch (NoSuchElementException e) {
                // 标准输入已结束（如管道输入耗尽），按正常退出处理。
                out.println();
                break;
            }
            finished = processCommand(command);
        }
        out.println("Thank you for playing.  Good bye.");
    }

    /**
     * 返回欢迎信息文本.
     *
     * <p>文本包含游戏简介与当前房间描述，控制台和 Web 接口共用同一份内容，
     * 避免两端欢迎语不一致。</p>
     *
     * @return 欢迎信息
     */
    public String getWelcomeText()
    {
        return "\nWelcome to the World of Zuul!\n"
                + "World of Zuul is a new, incredibly boring adventure game.\n"
                + "Type 'help' if you need help.\n\n"
                + currentRoom.getLongDescription();
    }

    /**
     * 向用户输出欢迎信息.
     */
    private void printWelcome()
    {
        out.println(getWelcomeText());
    }

    /**
     * 执行一条用户输入的命令，并返回本次命令产生的输出.
     *
     * <p>该方法供图形界面使用：命令执行期间把 {@link #out} 临时替换为内存
     * 缓冲区，执行结束后恢复原来的输出流，因此不会向服务器控制台打印游戏
     * 文本。命令词校验、处理器调用与退出状态都由 {@link #processCommand(Command)}
     * 统一处理，与控制台版本保持同一套逻辑。</p>
     *
     * @param inputLine 用户输入的一行命令
     * @return 本次命令产生的输出文本；游戏已结束时返回提示
     */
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

    /**
     * 是否已经执行过结束命令.
     *
     * @return 游戏已结束时返回 {@code true}
     */
    public boolean isFinished()
    {
        return finished;
    }

    /**
     * 执行用户输入的游戏指令.
     * 通过命令词在注册表中查找对应的处理器，并交由该处理器执行.
     * @param command 待处理的游戏指令，由解析器从用户输入内容生成.
     * @return 如果执行的是游戏结束指令，则返回true，否则返回false.
     */
    private boolean processCommand(Command command)
    {
        if(command.isUnknown()) {
            out.println("I don't know what you mean...");
            return false;
        }

        CommandHandler handler = handlers.get(command.getCommandWord());
        finished = handler.execute(command, this);
        return finished;
    }

    // implementations of user commands:

    /**
     * 执行help指令，在终端打印游戏帮助信息.
     * 此处会输出游戏中用户可以输入的命令列表
     */
    private void printHelp()
    {
        out.println("You are lost. You are alone. You wander");
        out.println("around at the university.");
        out.println();
        out.println("Your command words are:");
        out.println(parser.getCommandWordsText());
    }

    /**
     * 执行go指令，向房间的指定方向出口移动，如果该出口连接了另一个房间，则会进入该房间，
     * 否则打印输出错误提示信息.
     */
    private void goRoom(Command command)
    {
        if(!command.hasSecondWord()) {
            // if there is no second word, we don't know where to go...
            out.println("Go where?");
            return;
        }

        String direction = command.getSecondWord();

        // Try to leave current room.
        Room nextRoom = currentRoom.getExit(direction);

        if (nextRoom == null) {
            out.println("There is no door!");
        }
        else {
            // 记录离开的房间，供 back 命令回退。
            roomHistory.push(currentRoom);
            currentRoom = nextRoom;
            visited.add(currentRoom);
            out.println(currentRoom.getLongDescription());
        }
    }

    /**
     * 执行back指令，回到上一个走过的房间.
     *
     * <p>房间历史由 {@link #goRoom(Command)} 在每次成功移动前压栈，因此连续
     * 使用 back 可以逐层回退，直到回到本局起点；起点没有更早的房间时给出提示。</p>
     */
    private void goBack(Command command)
    {
        if (command.hasSecondWord()) {
            out.println("Back what?");
            return;
        }

        if (roomHistory.isEmpty()) {
            out.println("You are at the start of your journey.");
            return;
        }

        currentRoom = roomHistory.pop();
        visited.add(currentRoom);
        out.println(currentRoom.getLongDescription());
    }

    /**
     * 执行Quit指令，用户退出游戏。如果用户在命令中输入了其他参数，则进一步询问用户是否真的退出.
     * @return 如果游戏需要退出则返回true，否则返回false.
     */
    private boolean quit(Command command)
    {
        if(command.hasSecondWord()) {
            out.println("Quit what?");
            return false;
        }
        else {
            return true;  // signal that we want to quit
        }
    }
}