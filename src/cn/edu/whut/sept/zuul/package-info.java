/**
 * “World of Zuul”文本冒险游戏的领域模型与运行支撑代码。
 *
 * <p>本包实现教学示例程序 World of Zuul：玩家在一组由出口相连的房间中移动，
 * 通过命令行输入 {@code go}、{@code back}、{@code whereami}、{@code help}、
 * {@code quit} 等命令与游戏交互。
 * 程序采用“入口—控制—解析—模型”的分层结构，各类职责如下：</p>
 *
 * <ul>
 *   <li>{@link cn.edu.whut.sept.zuul.Main} —— 程序入口，创建并启动游戏；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Game} —— 游戏控制器，负责建图、主循环、命令注册与分派；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Parser} —— 读取并解析用户输入；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.CommandHandler} —— 命令处理器接口；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Command} —— 命令值对象；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Room} —— 房间模型；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.GameMap} —— 已探索房间的网格布局与地图渲染；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.WebServer} —— 图形界面的本地 HTTP API 与静态资源服务。</li>
 * </ul>
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
package cn.edu.whut.sept.zuul;