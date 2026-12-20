package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;

/**
 * Web API 的集成测试。
 *
 * <p>在系统分配的空闲端口上启动 {@link WebServer}，用 {@link HttpURLConnection}
 * 依次调用新游戏、移动、地图、回退、未知命令与退出接口，断言 JSON 中的房间、
 * 探索进度和结束状态。使用 {@link FixedRoomRandom} 固定从 outside 开始。
 * 测试不使用 JUnit，全部通过时退出码为 0。</p>
 *
 * <p>运行方式（在工程根目录下执行）：</p>
 * <pre>
 * javac -encoding UTF-8 -d out/test src/cn/edu/whut/sept/zuul/*.java \
 *       test/cn/edu/whut/sept/zuul/*.java
 * java -cp out/test cn.edu.whut.sept.zuul.WebApiTest
 * </pre>
 *
 * @author glfsc
 * @version 1.0
 */
public final class WebApiTest
{
    /** 通过的用例数。 */
    private static int passed;
    /** 失败的用例数。 */
    private static int failed;
    /** 被测服务器。 */
    private static WebServer server;

    private WebApiTest()
    {
    }

    /**
     * 执行全部测试用例。
     *
     * @param args 未使用
     * @throws Exception 服务器启动或 HTTP 调用失败
     */
    public static void main(String[] args) throws Exception
    {
        server = new WebServer(0, new FixedRoomRandom(0), Paths.get("gui/dist"));
        server.start();
        try {
            test("T25 /api/new 返回初始房间与 1 个地图节点", WebApiTest::newGameStartsOutside);
            test("T26 go east 后房间与地图同步更新", WebApiTest::goEastUpdatesState);
            test("T27 whereami 输出探索进度", WebApiTest::whereAmIReportsProgress);
            test("T28 back 返回上一房间", WebApiTest::backReturnsToOutside);
            test("T29 未知命令、quit 与结束后状态", WebApiTest::unknownQuitAndFinishedState);
        }
        finally {
            server.stop();
        }

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    /**
     * 新开一局：房间为 Outside，探索数为 1，游戏未结束。
     */
    private static void newGameStartsOutside() throws Exception
    {
        String response = post("/api/new", "");
        assertContains(response, "\"name\":\"Outside\"", "新游戏应从 outside 开始");
        assertContains(response, "\"explored\":1", "初始地图应只有 1 个节点");
        assertContains(response, "\"done\":false", "新游戏不应处于结束状态");

        String state = get("/api/state");
        assertContains(state, "\"name\":\"Outside\"", "状态接口应返回当前房间");
    }

    /**
     * go east 后房间变为 Theater，地图包含 Outside 与 Theater 两个节点。
     */
    private static void goEastUpdatesState() throws Exception
    {
        String response = post("/api/command", "go east");
        assertContains(response, "\"name\":\"Theater\"", "go east 后房间应为 Theater");
        assertContains(response, "\"explored\":2", "移动后应有 2 个已探索节点");
        assertContains(response, "\"id\":\"Outside\"", "地图应保留 Outside");
        assertContains(response, "\"id\":\"Theater\"", "地图应包含 Theater");
        assertContains(response, "\"current\":true", "地图应标记当前房间");
    }

    /**
     * whereami 的文本输出应包含 2/5 探索进度。
     */
    private static void whereAmIReportsProgress() throws Exception
    {
        String response = post("/api/command", "whereami");
        assertContains(response, "Explored 2/5 rooms", "whereami 应报告 2/5 探索进度");
        assertContains(response, "Outside", "地图文本应包含 Outside");
        assertContains(response, "Theater", "地图文本应包含 Theater");
    }

    /**
     * back 后房间回到 Outside，已探索数仍为 2。
     */
    private static void backReturnsToOutside() throws Exception
    {
        String response = post("/api/command", "back");
        assertContains(response, "\"name\":\"Outside\"", "back 后应回到 Outside");
        assertContains(response, "\"explored\":2", "回退不应减少已探索节点");
    }

    /**
     * 未知命令给出统一提示；quit 后 done=true；结束后的命令被拒绝。
     */
    private static void unknownQuitAndFinishedState() throws Exception
    {
        String unknown = post("/api/command", "dance");
        assertContains(unknown, "I don't know what you mean...", "未知命令应给出统一提示");

        String quit = post("/api/command", "quit");
        assertContains(quit, "\"done\":true", "quit 应将游戏置为结束状态");

        String afterQuit = post("/api/command", "go east");
        assertContains(afterQuit, "The game is over. Start a new game.",
                "结束后的命令应提示重新开始");
    }

    // ---------------------------------------------------------------- HTTP

    private static String post(String path, String body) throws IOException
    {
        HttpURLConnection connection = open(path, "POST");
        connection.setDoOutput(true);
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        connection.setFixedLengthStreamingMode(data.length);
        try (OutputStream output = connection.getOutputStream()) {
            output.write(data);
        }
        return readResponse(connection);
    }

    private static String get(String path) throws IOException
    {
        return readResponse(open(path, "GET"));
    }

    private static HttpURLConnection open(String path, String method) throws IOException
    {
        URL url = URI.create("http://127.0.0.1:" + server.getPort() + path).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        return connection;
    }

    private static String readResponse(HttpURLConnection connection) throws IOException
    {
        int status = connection.getResponseCode();
        InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        String response;
        try (InputStream stream = input;
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (stream == null) {
                response = "";
            }
            else {
                byte[] chunk = new byte[4096];
                int read;
                while ((read = stream.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                }
                response = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            }
        }
        finally {
            connection.disconnect();
        }
        if (status != 200) {
            throw new AssertionError("HTTP " + status + "：" + response);
        }
        return response;
    }

    // ---------------------------------------------------------------- 断言

    /**
     * 测试体，允许抛出受检异常（HTTP 调用可能失败）。
     */
    @FunctionalInterface
    private interface TestBody
    {
        void run() throws Exception;
    }

    private static void test(String name, TestBody body)
    {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        }
        catch (Throwable error) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + error);
        }
    }

    private static void assertContains(String text, String part, String message)
    {
        if (!text.contains(part)) {
            throw new AssertionError(message + "（响应中未找到：" + part + "）");
        }
    }
}