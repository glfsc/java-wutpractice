package cn.edu.whut.sept.zuul;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * World of Zuul 的本地 Web 服务：JSON API + React 构建产物托管。
 *
 * <p>服务使用 JDK 自带的 {@link HttpServer}，不引入第三方 Java 依赖。游戏逻辑
 * 仍然完全由 {@link Game} 负责；前端只通过 HTTP 发送命令并渲染返回的状态。
 * 每次请求都在 {@link Game#execute(String)} 内把输出重定向到内存缓冲区，因此
 * API 响应中的 {@code output} 与控制台版本的输出文本一致。</p>
 *
 * <p>默认端口 8080，默认静态目录 {@code gui/dist}。启动方式：</p>
 * <pre>
 * java -cp out/web cn.edu.whut.sept.zuul.WebServer [port] [staticRoot]
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class WebServer
{
    /** 默认监听端口。 */
    private static final int DEFAULT_PORT = 8080;
    /** 默认 React 构建目录。 */
    private static final String DEFAULT_STATIC_ROOT = "gui/dist";

    private final HttpServer server;
    private final Random random;
    private final Path staticRoot;
    /** 单机单人游戏状态；所有 API 处理器串行访问. */
    private Game game;

    /**
     * 使用默认配置创建服务器.
     *
     * @param port 监听端口，0 表示由系统分配空闲端口
     * @throws IOException 端口绑定失败
     */
    public WebServer(int port) throws IOException
    {
        this(port, new Random(), Paths.get(DEFAULT_STATIC_ROOT));
    }

    /**
     * 使用指定随机数源创建服务器，静态目录使用默认值.
     *
     * @param port   监听端口
     * @param random 新游戏的随机数源
     * @throws IOException 端口绑定失败
     */
    public WebServer(int port, Random random) throws IOException
    {
        this(port, random, Paths.get(DEFAULT_STATIC_ROOT));
    }

    /**
     * 创建服务器.
     *
     * @param port       监听端口
     * @param random     新游戏的随机数源
     * @param staticRoot React 构建产物目录
     * @throws IOException 端口绑定失败
     */
    public WebServer(int port, Random random, Path staticRoot) throws IOException
    {
        this.random = random;
        this.staticRoot = staticRoot.toAbsolutePath().normalize();
        this.game = new Game(random);

        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/new", this::handleNewGame);
        server.createContext("/api/command", this::handleCommand);
        server.createContext("/api/state", this::handleState);
        server.createContext("/", this::handleStatic);
    }

    /**
     * 启动 HTTP 服务.
     */
    public void start()
    {
        server.start();
    }

    /**
     * 停止 HTTP 服务.
     */
    public void stop()
    {
        server.stop(0);
    }

    /**
     * 返回实际监听端口，便于端口 0 的测试读取系统分配值.
     *
     * @return 监听端口
     */
    public int getPort()
    {
        return server.getAddress().getPort();
    }

    /**
     * 程序入口.
     *
     * @param args 可选：端口、静态目录
     * @throws IOException 端口绑定失败
     */
    public static void main(String[] args) throws IOException
    {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        Path root = args.length > 1 ? Paths.get(args[1]) : Paths.get(DEFAULT_STATIC_ROOT);

        WebServer webServer = new WebServer(port, new Random(), root);
        webServer.start();
        System.out.println("World of Zuul GUI: http://localhost:" + webServer.getPort() + "/");
        System.out.println("Press Ctrl+C to stop.");
    }

    // ---------------------------------------------------------------- API

    /**
     * 新开一局并返回欢迎信息与初始状态.
     */
    private synchronized void handleNewGame(HttpExchange exchange) throws IOException
    {
        if (handleOptions(exchange)) {
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        game = new Game(random);
        sendJson(exchange, stateJson(game.getWelcomeText()));
    }

    /**
     * 执行请求体中的一行命令，返回输出与最新状态.
     */
    private synchronized void handleCommand(HttpExchange exchange) throws IOException
    {
        if (handleOptions(exchange)) {
            return;
        }
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String input = readBody(exchange).trim();
        String output = game.execute(input);
        sendJson(exchange, stateJson(output));
    }

    /**
     * 返回当前游戏状态，不执行命令.
     */
    private synchronized void handleState(HttpExchange exchange) throws IOException
    {
        if (handleOptions(exchange)) {
            return;
        }
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }
        sendJson(exchange, stateJson(""));
    }

    /**
     * 把游戏状态序列化为 JSON.
     *
     * @param output 本次命令输出，可为空字符串
     * @return JSON 文本
     */
    private String stateJson(String output)
    {
        Room room = game.getCurrentRoom();
        StringBuilder json = new StringBuilder(512);
        json.append("{\"output\":\"").append(escape(output)).append("\",");
        json.append("\"done\":").append(game.isFinished()).append(',');
        json.append("\"room\":{");
        json.append("\"name\":\"").append(escape(room.getName())).append("\",");
        json.append("\"description\":\"").append(escape(room.getShortDescription())).append("\",");
        json.append("\"exits\":[");
        List<String> directions = new ArrayList<>(room.getExits().keySet());
        Collections.sort(directions);
        for (int i = 0; i < directions.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            String direction = directions.get(i);
            Room target = room.getExits().get(direction);
            json.append("{\"direction\":\"").append(escape(direction)).append("\",");
            json.append("\"target\":\"").append(escape(target.getName())).append("\"}");
        }
        json.append("]},");

        List<GameMap.Node> nodes = game.getMap().visibleNodes(game.getVisitedRooms());
        List<GameMap.Edge> edges = game.getMap().visibleEdges(game.getVisitedRooms());
        json.append("\"map\":{");
        json.append("\"total\":").append(game.getMap().size()).append(',');
        json.append("\"explored\":").append(nodes.size()).append(',');
        json.append("\"nodes\":[");
        for (int i = 0; i < nodes.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            GameMap.Node node = nodes.get(i);
            json.append("{\"id\":\"").append(escape(node.getName())).append("\",");
            json.append("\"name\":\"").append(escape(node.getName())).append("\",");
            json.append("\"x\":").append(node.getX()).append(',');
            json.append("\"y\":").append(node.getY()).append(',');
            json.append("\"current\":").append(node.getRoom() == room).append('}');
        }
        json.append("],\"edges\":[");
        for (int i = 0; i < edges.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            GameMap.Edge edge = edges.get(i);
            json.append("{\"from\":\"").append(escape(edge.getFrom().getName())).append("\",");
            json.append("\"to\":\"").append(escape(edge.getTo().getName())).append("\",");
            json.append("\"direction\":\"").append(escape(edge.getDirection())).append("\"}");
        }
        json.append("]}}");
        return json.toString();
    }

    // -------------------------------------------------------------- 静态资源

    /**
     * 托管 React 构建产物；路径不存在时返回构建提示.
     */
    private void handleStatic(HttpExchange exchange) throws IOException
    {
        if (handleOptions(exchange)) {
            return;
        }
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String requestPath = exchange.getRequestURI().getPath();
        String relative = "/".equals(requestPath) || requestPath.isEmpty()
                ? "index.html"
                : requestPath.substring(1);
        Path file = staticRoot.resolve(relative).normalize();

        if (!file.startsWith(staticRoot) || !Files.isRegularFile(file)) {
            sendText(exchange, 404,
                    "GUI 尚未构建。请先在 gui/ 目录执行 npm install && npm run build。");
            return;
        }

        byte[] body = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType(file.getFileName().toString()));
        exchange.getResponseHeaders().set("Cache-Control",
                relative.startsWith("assets/") ? "public, max-age=31536000, immutable" : "no-cache");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    // ---------------------------------------------------------------- 工具

    /**
     * 处理 CORS 预检请求；是 OPTIONS 时返回 true.
     */
    private static boolean handleOptions(HttpExchange exchange) throws IOException
    {
        if (!"OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            return false;
        }
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
        return true;
    }

    /**
     * 发送 JSON 响应.
     */
    private static void sendJson(HttpExchange exchange, String json) throws IOException
    {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    /**
     * 发送纯文本响应.
     */
    private static void sendText(HttpExchange exchange, int status, String text) throws IOException
    {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        }
    }

    /**
     * 读取请求体全文.
     */
    private static String readBody(HttpExchange exchange) throws IOException
    {
        try (InputStream input = exchange.getRequestBody();
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int read;
            while ((read = input.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 转义 JSON 字符串中的特殊字符.
     */
    private static String escape(String text)
    {
        if (text == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    escaped.append("\\\"");
                    break;
                case '\\':
                    escaped.append("\\\\");
                    break;
                case '\n':
                    escaped.append("\\n");
                    break;
                case '\r':
                    escaped.append("\\r");
                    break;
                case '\t':
                    escaped.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) c));
                    }
                    else {
                        escaped.append(c);
                    }
            }
        }
        return escaped.toString();
    }

    /**
     * 根据扩展名返回 Content-Type.
     */
    private static String contentType(String fileName)
    {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (lower.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (lower.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (lower.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".ico")) {
            return "image/x-icon";
        }
        if (lower.endsWith(".woff2")) {
            return "font/woff2";
        }
        return "application/octet-stream";
    }
}